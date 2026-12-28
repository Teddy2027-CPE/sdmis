#!/usr/bin/env python3
import argparse
import base64
import binascii
import json
import logging
import math
import os
import random
import struct
import time
import urllib.error
import urllib.parse
import urllib.request
from dataclasses import dataclass, field
from datetime import datetime, timezone

POSITION_TYPE = 0x01
TELEMETRY_TYPE = 0x02
STATUS_TYPE = 0x03

AVAILABLE_AT_STATION = 4

WATER_LEVEL_SENSOR = 1
FUEL_SENSOR = 2
ENGINE_TEMPERATURE_SENSOR = 3
BATTERY_VOLTAGE_SENSOR = 4

COORDINATE_SCALE = 10_000_000
SEQUENCE_COUNT = 65_536
METERS_PER_DEGREE = 111_320
REQUEST_TIMEOUT_SECONDS = 5
TOKEN_MARGIN_SECONDS = 10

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
    sequence: int = field(default_factory=lambda: random.randrange(SEQUENCE_COUNT))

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
        return self._next_frame(STATUS_TYPE, encode_status(timestamp, 0, AVAILABLE_AT_STATION))

    def _next_frame(self, frame_type, data):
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

    def send(self, frame):
        body = {
            "frame": base64.b64encode(frame).decode(),
            "receivedAt": datetime.now(timezone.utc).isoformat(timespec="milliseconds").replace("+00:00", "Z"),
        }
        request = urllib.request.Request(
            self.frames_url,
            data=json.dumps(body).encode(),
            headers={"Content-Type": "application/json", "Authorization": f"Bearer {self._valid_token()}"},
        )
        with urllib.request.urlopen(request, timeout=REQUEST_TIMEOUT_SECONDS):
            pass

    def _valid_token(self):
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


def run(gateway_client, vehicles, interval_seconds, duration_seconds):
    started_at = time.monotonic()
    send_all(gateway_client, [vehicle.available_frame(int(time.time())) for vehicle in vehicles])
    while True:
        timestamp = int(time.time())
        frames = []
        for vehicle in vehicles:
            frames += [vehicle.position_frame(timestamp), vehicle.telemetry_frame(timestamp)]
        send_all(gateway_client, frames)
        if duration_seconds is not None and time.monotonic() - started_at + interval_seconds > duration_seconds:
            return
        time.sleep(interval_seconds)
        for vehicle in vehicles:
            vehicle.move(interval_seconds)


def parse_arguments():
    parser = argparse.ArgumentParser(description="Send the frames of several vehicles to the backend, without radio.")
    parser.add_argument("--vehicles", type=int, default=14, help="number of vehicles, with radio IDs 1 to N")
    parser.add_argument("--interval", type=float, default=10, help="seconds between two positions")
    parser.add_argument("--duration", type=float, help="stop after this number of seconds")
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
    vehicles = [
        FakeVehicle(radio_id, travelled_m=index * ROUTE_LENGTH_M / arguments.vehicles)
        for index, radio_id in enumerate(range(1, arguments.vehicles + 1))
    ]
    try:
        run(gateway_client, vehicles, arguments.interval, arguments.duration)
    except KeyboardInterrupt:
        logging.info("Stopped")


if __name__ == "__main__":
    main()
