#!/usr/bin/env python3
import argparse
import base64
import binascii
import json
import logging
import math
import os
import random
import socket
import ssl
import struct
import threading
import time
import urllib.error
import urllib.parse
import urllib.request
from dataclasses import dataclass, field
from datetime import datetime, timezone

POSITION_TYPE = 0x01
TELEMETRY_TYPE = 0x02
STATUS_TYPE = 0x03
MISSION_ORDER_TYPE = 0x10
CANCELLATION_TYPE = 0x11
ACK_TYPE = 0x7F

EN_ROUTE = 1
ON_SITE = 2
WORK_COMPLETED = 3
AVAILABLE_AT_STATION = 4

WATER_LEVEL_SENSOR = 1
FUEL_SENSOR = 2
ENGINE_TEMPERATURE_SENSOR = 3
BATTERY_VOLTAGE_SENSOR = 4

COORDINATE_SCALE = 10_000_000
SEQUENCE_COUNT = 65_536
METERS_PER_DEGREE = 111_320
HEADER_LENGTH = 6
REQUEST_TIMEOUT_SECONDS = 5
TOKEN_MARGIN_SECONDS = 10

EMISSION_COUNT = 4
EMISSION_INTERVAL_SECONDS = 2
MAXIMUM_RECONNECTION_DELAY_SECONDS = 30
SILENCE_LIMIT_SECONDS = 75

TEXT_OPCODE = 0x1
CLOSE_OPCODE = 0x8
PING_OPCODE = 0x9
PONG_OPCODE = 0xA

PATROL_ROUTE = [
    (45.7600, 4.8560),
    (45.7578, 4.8320),
    (45.7676, 4.8344),
    (45.7770, 4.8280),
    (45.7880, 4.7990),
    (45.7485, 4.8260),
    (45.7300, 4.8330),
    (45.7450, 4.8700),
    (45.7660, 4.9000),
    (45.7780, 4.8720),
]


def encode_frame(frame_type, radio_id, sequence, data):
    frame = struct.pack(">BHHB", frame_type, radio_id, sequence, len(data)) + data
    return frame + struct.pack(">H", binascii.crc_hqx(frame, 0xFFFF))


def encode_position(timestamp, lat, lon, speed_kmh, heading_deg):
    return struct.pack(
        ">IiiBB",
        timestamp,
        round(lat * COORDINATE_SCALE),
        round(lon * COORDINATE_SCALE),
        min(speed_kmh, 255),
        int(heading_deg) % 360 // 2,
    )


def encode_telemetry(timestamp, measurements):
    encoded_measurements = [struct.pack(">Bh", sensor_code, raw_value) for sensor_code, raw_value in measurements]
    return struct.pack(">I", timestamp) + b"".join(encoded_measurements)


def encode_status(timestamp, intervention_radio_number, status_code):
    return struct.pack(">IHB", timestamp, intervention_radio_number, status_code)


def encode_acknowledgement(acknowledged_sequence):
    return struct.pack(">H", acknowledged_sequence)


def read_header(frame):
    return struct.unpack(">BHH", frame[:5])


def distance_m(start, end):
    north_m = (end[0] - start[0]) * METERS_PER_DEGREE
    east_m = (end[1] - start[1]) * METERS_PER_DEGREE * math.cos(math.radians(start[0]))
    return math.hypot(north_m, east_m)


def heading_deg(start, end):
    north = end[0] - start[0]
    east = (end[1] - start[1]) * math.cos(math.radians(start[0]))
    return math.degrees(math.atan2(east, north)) % 360


ROUTE_SEGMENTS = list(zip(PATROL_ROUTE, PATROL_ROUTE[1:] + PATROL_ROUTE[:1]))
ROUTE_LENGTH_M = sum(distance_m(start, end) for start, end in ROUTE_SEGMENTS)


def locate_on_route(travelled_m):
    remaining_m = travelled_m % ROUTE_LENGTH_M
    for start, end in ROUTE_SEGMENTS:
        segment_length_m = distance_m(start, end)
        if remaining_m <= segment_length_m:
            progress = remaining_m / segment_length_m
            lat = start[0] + (end[0] - start[0]) * progress
            lon = start[1] + (end[1] - start[1]) * progress
            return lat, lon, heading_deg(start, end)
        remaining_m -= segment_length_m
    return *PATROL_ROUTE[0], 0


@dataclass
class FakeVehicle:
    radio_id: int
    travelled_m: float
    speed_kmh: int = 50
    fuel_level: float = 90
    is_patrolling: bool = True
    sequence: int = field(default_factory=lambda: random.randrange(SEQUENCE_COUNT))
    sequence_lock: threading.Lock = field(default_factory=threading.Lock, repr=False)

    def move(self, elapsed_seconds):
        self.speed_kmh = random.randint(35, 60)
        self.travelled_m += self.speed_kmh / 3.6 * elapsed_seconds
        self.fuel_level = max(5, self.fuel_level - 0.02 * elapsed_seconds)

    def position_frame(self, timestamp):
        lat, lon, heading = locate_on_route(self.travelled_m)
        return self._next_frame(POSITION_TYPE, encode_position(timestamp, lat, lon, self.speed_kmh, heading))

    def telemetry_frame(self, timestamp):
        measurements = [
            (WATER_LEVEL_SENSOR, 100),
            (FUEL_SENSOR, round(self.fuel_level)),
            (ENGINE_TEMPERATURE_SENSOR, random.randint(86, 92)),
            (BATTERY_VOLTAGE_SENSOR, random.randint(1255, 1265)),
        ]
        return self._next_frame(TELEMETRY_TYPE, encode_telemetry(timestamp, measurements))

    def available_frame(self, timestamp):
        return self.status_frame(timestamp, 0, AVAILABLE_AT_STATION)

    def status_frame(self, timestamp, intervention_radio_number, status_code):
        return self._next_frame(STATUS_TYPE, encode_status(timestamp, intervention_radio_number, status_code))

    def acknowledgement_frame(self, acknowledged_sequence):
        return self._next_frame(ACK_TYPE, encode_acknowledgement(acknowledged_sequence))

    def _next_frame(self, frame_type, data):
        with self.sequence_lock:
            self.sequence = (self.sequence + 1) % SEQUENCE_COUNT
            return encode_frame(frame_type, self.radio_id, self.sequence, data)


class GatewayClient:
    def __init__(self, api_url, token_url, client_id, client_secret):
        self.frames_url = f"{api_url}/gateway/frames"
        self.token_url = token_url
        self.client_id = client_id
        self.client_secret = client_secret
        self.token = None
        self.token_expires_at = 0
        self.token_lock = threading.Lock()

    def send(self, frame):
        body = {
            "frame": base64.b64encode(frame).decode(),
            "receivedAt": datetime.now(timezone.utc).isoformat(timespec="milliseconds").replace("+00:00", "Z"),
        }
        request = urllib.request.Request(
            self.frames_url,
            data=json.dumps(body).encode(),
            headers={"Content-Type": "application/json", "Authorization": f"Bearer {self.valid_token()}"},
        )
        with urllib.request.urlopen(request, timeout=REQUEST_TIMEOUT_SECONDS):
            pass

    def valid_token(self):
        with self.token_lock:
            if time.monotonic() >= self.token_expires_at:
                self._renew_token()
            return self.token

    def _renew_token(self):
        credentials = urllib.parse.urlencode(
            {
                "grant_type": "client_credentials",
                "client_id": self.client_id,
                "client_secret": self.client_secret,
            }
        ).encode()
        with urllib.request.urlopen(self.token_url, data=credentials, timeout=REQUEST_TIMEOUT_SECONDS) as response:
            answer = json.load(response)
        self.token = answer["access_token"]
        self.token_expires_at = time.monotonic() + answer["expires_in"] - TOKEN_MARGIN_SECONDS


class DownlinkSocket:
    def __init__(self, url, token):
        address = urllib.parse.urlsplit(url)
        is_secure = address.scheme == "wss"
        connection = socket.create_connection(
            (address.hostname, address.port or (443 if is_secure else 80)), timeout=REQUEST_TIMEOUT_SECONDS
        )
        if is_secure:
            connection = ssl.create_default_context().wrap_socket(connection, server_hostname=address.hostname)
        self.connection = connection
        self.reader = connection.makefile("rb")
        self.send_lock = threading.Lock()
        self._open(address, token)
        connection.settimeout(SILENCE_LIMIT_SECONDS)

    def _open(self, address, token):
        key = base64.b64encode(os.urandom(16)).decode()
        self.connection.sendall(
            (
                f"GET {address.path} HTTP/1.1\r\nHost: {address.netloc}\r\nUpgrade: websocket\r\n"
                f"Connection: Upgrade\r\nSec-WebSocket-Key: {key}\r\nSec-WebSocket-Version: 13\r\n"
                f"Authorization: Bearer {token}\r\n\r\n"
            ).encode()
        )
        status_line = self.reader.readline().decode().strip()
        while self.reader.readline().strip():
            pass
        if " 101" not in status_line:
            self.close()
            raise ConnectionError(f"WebSocket refused: {status_line}")

    def send_json(self, message):
        self._send(TEXT_OPCODE, json.dumps(message).encode())

    def messages(self):
        while True:
            first_byte, second_byte = self._read(2)
            length = second_byte & 0x7F
            if length == 126:
                (length,) = struct.unpack(">H", self._read(2))
            elif length == 127:
                (length,) = struct.unpack(">Q", self._read(8))
            payload = self._read(length)
            opcode = first_byte & 0x0F
            if opcode == TEXT_OPCODE:
                yield json.loads(payload)
            elif opcode == PING_OPCODE:
                self._send(PONG_OPCODE, payload)
            elif opcode == CLOSE_OPCODE:
                return

    def close(self):
        self.reader.close()
        self.connection.close()

    def _send(self, opcode, payload):
        length = len(payload)
        header = struct.pack(">BB", 0x80 | opcode, 0x80 | length) if length < 126 else struct.pack(
            ">BBH", 0x80 | opcode, 0x80 | 126, length
        )
        mask = os.urandom(4)
        masked_payload = bytes(byte ^ mask[index % 4] for index, byte in enumerate(payload))
        with self.send_lock:
            self.connection.sendall(header + mask + masked_payload)

    def _read(self, length):
        content = self.reader.read(length)
        if len(content) < length:
            raise ConnectionError("WebSocket closed")
        return content


class MissionPlayer:
    def __init__(self, submit_frame, step_seconds):
        self.submit_frame = submit_frame
        self.step_seconds = step_seconds
        self.missions = {}
        self.lock = threading.Lock()

    def start(self, vehicle, intervention_radio_number):
        self._replace(vehicle, intervention_radio_number, [EN_ROUTE, ON_SITE, WORK_COMPLETED, AVAILABLE_AT_STATION])

    def cancel(self, vehicle, intervention_radio_number):
        with self.lock:
            mission = self.missions.get(vehicle.radio_id)
        if mission is None or mission["intervention"] != intervention_radio_number:
            return
        has_left = EN_ROUTE not in mission["steps"]
        self._replace(vehicle, intervention_radio_number, [AVAILABLE_AT_STATION] if has_left else [])

    def _replace(self, vehicle, intervention_radio_number, steps):
        with self.lock:
            current = self.missions.get(vehicle.radio_id)
            is_repeated = current is not None and current["intervention"] == intervention_radio_number
            if is_repeated and len(steps) >= len(current["steps"]):
                return
            mission = {"intervention": intervention_radio_number, "steps": steps}
            self.missions[vehicle.radio_id] = mission
        self._schedule(vehicle, mission)

    def _schedule(self, vehicle, mission):
        if not mission["steps"]:
            return
        timer = threading.Timer(self.step_seconds, self._play, (vehicle, mission))
        timer.daemon = True
        timer.start()

    def _play(self, vehicle, mission):
        with self.lock:
            if self.missions.get(vehicle.radio_id) is not mission:
                return
            status_code = mission["steps"].pop(0)
        logging.info("Vehicle %d sends status %d", vehicle.radio_id, status_code)
        try:
            self.submit_frame(vehicle.status_frame(int(time.time()), mission["intervention"], status_code))
        except OSError as error:
            logging.error("Status not sent: %s", error)
        self._schedule(vehicle, mission)


class OrderDesk:
    def __init__(
        self,
        vehicles,
        out_of_range,
        submit_frame,
        send_report,
        emission_interval=EMISSION_INTERVAL_SECONDS,
        mission_player=None,
    ):
        self.vehicles = {vehicle.radio_id: vehicle for vehicle in vehicles}
        self.out_of_range = out_of_range
        self.submit_frame = submit_frame
        self.send_report = send_report
        self.emission_interval = emission_interval
        self.mission_player = mission_player
        self.emission_counts = {}
        self.lock = threading.Lock()

    def handle(self, message):
        if message.get("type") == "STOP":
            self._finish(message["id"], "STOPPED")
        elif message.get("type") == "SEND" and message.get("retry"):
            with self.lock:
                if message["id"] in self.emission_counts:
                    return
                self.emission_counts[message["id"]] = 0
            self._emit(message["id"], base64.b64decode(message["frame"]))

    def _emit(self, order_id, frame):
        with self.lock:
            if order_id not in self.emission_counts:
                return
            is_last_wait = self.emission_counts[order_id] == EMISSION_COUNT
            if not is_last_wait:
                self.emission_counts[order_id] += 1
        if is_last_wait:
            self._finish(order_id, "ABANDONED")
            return
        timer = threading.Timer(self.emission_interval, self._emit, (order_id, frame))
        timer.daemon = True
        timer.start()
        self._receive_in_vehicle(frame)

    def _receive_in_vehicle(self, frame):
        frame_type, radio_id, sequence = read_header(frame)
        vehicle = self.vehicles.get(radio_id)
        if vehicle is None or radio_id in self.out_of_range:
            logging.info("Vehicle %d does not answer frame %s", radio_id, frame.hex().upper())
            return
        order_name = "mission order" if frame_type == MISSION_ORDER_TYPE else "cancellation"
        logging.info("Vehicle %d acknowledges its %s", radio_id, order_name)
        try:
            self.submit_frame(vehicle.acknowledgement_frame(sequence))
        except OSError as error:
            logging.error("Acknowledgement not sent: %s", error)
            return
        if self.mission_player is None:
            return
        intervention_radio_number = int.from_bytes(frame[HEADER_LENGTH : HEADER_LENGTH + 2], "big")
        if frame_type == MISSION_ORDER_TYPE:
            self.mission_player.start(vehicle, intervention_radio_number)
        elif frame_type == CANCELLATION_TYPE:
            self.mission_player.cancel(vehicle, intervention_radio_number)

    def _finish(self, order_id, status):
        with self.lock:
            emission_count = self.emission_counts.pop(order_id, None)
        if emission_count is None:
            return
        try:
            self.send_report({"type": "RESULT", "id": order_id, "status": status, "emissionCount": emission_count})
        except OSError as error:
            logging.error("Result not sent: %s", error)


def listen_to_orders(gateway_client, socket_url, vehicles, out_of_range, mission_player):
    reconnection_delay = 1
    while True:
        try:
            downlink = DownlinkSocket(socket_url, gateway_client.valid_token())
            logging.info("Listening to orders on %s", socket_url)
            reconnection_delay = 1
            order_desk = OrderDesk(
                vehicles, out_of_range, gateway_client.send, downlink.send_json, mission_player=mission_player
            )
            try:
                for message in downlink.messages():
                    order_desk.handle(message)
            finally:
                downlink.close()
        except (OSError, ValueError) as error:
            logging.error("Orders not received: %s", error)
        time.sleep(reconnection_delay)
        reconnection_delay = min(reconnection_delay * 2, MAXIMUM_RECONNECTION_DELAY_SECONDS)


def to_socket_url(api_url):
    address = urllib.parse.urlsplit(api_url)
    return f"{'wss' if address.scheme == 'https' else 'ws'}://{address.netloc}/ws/gateway"


def send_all(gateway_client, frames):
    accepted_count = 0
    for frame in frames:
        try:
            gateway_client.send(frame)
            accepted_count += 1
        except urllib.error.HTTPError as error:
            logging.error("Frame %s refused: %s %s", frame.hex().upper(), error.code, error.read().decode())
        except OSError as error:
            logging.error("Frame %s not sent: %s", frame.hex().upper(), error)
    logging.info("%d of %d frames accepted", accepted_count, len(frames))


def create_vehicles(vehicle_count, patrolling_count):
    patrolling_count = min(patrolling_count, vehicle_count)
    return [
        FakeVehicle(
            radio_id,
            travelled_m=index * ROUTE_LENGTH_M / max(patrolling_count, 1),
            is_patrolling=index < patrolling_count,
        )
        for index, radio_id in enumerate(range(1, vehicle_count + 1))
    ]


def run(gateway_client, vehicles, interval_seconds, duration_seconds):
    started_at = time.monotonic()
    send_all(gateway_client, [vehicle.available_frame(int(time.time())) for vehicle in vehicles])
    patrolling_vehicles = [vehicle for vehicle in vehicles if vehicle.is_patrolling]
    while True:
        timestamp = int(time.time())
        frames = []
        for vehicle in patrolling_vehicles:
            frames += [vehicle.position_frame(timestamp), vehicle.telemetry_frame(timestamp)]
        send_all(gateway_client, frames)
        if duration_seconds is not None and time.monotonic() - started_at + interval_seconds > duration_seconds:
            return
        time.sleep(interval_seconds)
        for vehicle in patrolling_vehicles:
            vehicle.move(interval_seconds)


def parse_arguments():
    parser = argparse.ArgumentParser(description="Send the frames of several vehicles to the backend, without radio.")
    parser.add_argument("--vehicles", type=int, default=70, help="number of vehicles, with radio IDs 1 to N")
    parser.add_argument(
        "--patrolling", type=int, default=14, help="number of vehicles on the move, the others wait in their station"
    )
    parser.add_argument("--interval", type=float, default=10, help="seconds between two positions")
    parser.add_argument("--duration", type=float, help="stop after this number of seconds")
    parser.add_argument(
        "--out-of-range", type=int, nargs="+", default=[], metavar="RADIO_ID", help="vehicles that never answer an order"
    )
    parser.add_argument(
        "--mission-step",
        type=float,
        metavar="SECONDS",
        help="play the missions: seconds between two statuses (departure, on site, work completed, available)",
    )
    parser.add_argument("--api-url", default="http://127.0.0.1:8080/api/v1")
    parser.add_argument(
        "--token-url", default="http://127.0.0.1:8081/realms/sdmis/protocol/openid-connect/token"
    )
    return parser.parse_args()


def main():
    logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(message)s")
    arguments = parse_arguments()
    client_secret = os.environ.get("KEYCLOAK_GATEWAY_SECRET")
    if not client_secret:
        raise SystemExit("KEYCLOAK_GATEWAY_SECRET is missing: see tools/README.md")
    gateway_client = GatewayClient(arguments.api_url, arguments.token_url, "gateway", client_secret)
    vehicles = create_vehicles(arguments.vehicles, arguments.patrolling)
    mission_player = (
        None if arguments.mission_step is None else MissionPlayer(gateway_client.send, arguments.mission_step)
    )
    threading.Thread(
        target=listen_to_orders,
        args=(gateway_client, to_socket_url(arguments.api_url), vehicles, set(arguments.out_of_range), mission_player),
        daemon=True,
    ).start()
    try:
        run(gateway_client, vehicles, arguments.interval, arguments.duration)
    except KeyboardInterrupt:
        logging.info("Stopped")


if __name__ == "__main__":
    main()
