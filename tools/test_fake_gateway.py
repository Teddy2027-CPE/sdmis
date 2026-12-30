import base64
import json
import queue
import struct
import unittest
from pathlib import Path

import fake_gateway

CONTRACT_FRAMES = Path(__file__).parent.parent / "contrat" / "frames.json"


def encode_contract_data(frame_type, data):
    if frame_type == "POSITION":
        return fake_gateway.encode_position(
            data["timestamp"], data["lat"], data["lon"], data["speedKmh"], data["headingDeg"]
        )
    if frame_type == "TELEMETRY":
        measurements = [(measurement["sensorCode"], measurement["rawValue"]) for measurement in data["measurements"]]
        return fake_gateway.encode_telemetry(data["timestamp"], measurements)
    return fake_gateway.encode_status(data["timestamp"], data["interventionRadioNumber"], data["statusCode"])


class FakeGatewayTest(unittest.TestCase):
    def test_frames_match_the_contract(self):
        frame_types = {
            "POSITION": fake_gateway.POSITION_TYPE,
            "TELEMETRY": fake_gateway.TELEMETRY_TYPE,
            "STATUS": fake_gateway.STATUS_TYPE,
        }
        checked_types = set()
        for vector in json.loads(CONTRACT_FRAMES.read_text()):
            expected = vector.get("expected")
            if expected is None or expected["type"] not in frame_types:
                continue
            with self.subTest(vector["name"]):
                data = encode_contract_data(expected["type"], expected["data"])
                frame = fake_gateway.encode_frame(
                    frame_types[expected["type"]], expected["radioId"], expected["sequence"], data
                )
                self.assertEqual(vector["hex"], frame.hex().upper())
                checked_types.add(expected["type"])
        self.assertEqual(set(frame_types), checked_types)

    def test_a_vehicle_moves_along_the_route(self):
        vehicle = fake_gateway.FakeVehicle(radio_id=1, travelled_m=0)
        start = fake_gateway.locate_on_route(vehicle.travelled_m)[:2]
        vehicle.move(elapsed_seconds=10)
        end = fake_gateway.locate_on_route(vehicle.travelled_m)[:2]
        self.assertAlmostEqual(vehicle.speed_kmh / 3.6 * 10, fake_gateway.distance_m(start, end), delta=1)

    def test_the_route_is_a_loop(self):
        lat, lon, _ = fake_gateway.locate_on_route(fake_gateway.ROUTE_LENGTH_M * 2)
        self.assertAlmostEqual(fake_gateway.PATROL_ROUTE[0][0], lat, places=5)
        self.assertAlmostEqual(fake_gateway.PATROL_ROUTE[0][1], lon, places=5)

    def test_only_the_first_vehicles_patrol(self):
        vehicles = fake_gateway.create_vehicles(vehicle_count=4, patrolling_count=2)
        self.assertEqual([vehicle.radio_id for vehicle in vehicles], [1, 2, 3, 4])
        self.assertEqual([vehicle.is_patrolling for vehicle in vehicles], [True, True, False, False])
        self.assertEqual(vehicles[1].travelled_m, fake_gateway.ROUTE_LENGTH_M / 2)

    def test_the_sequence_wraps_around(self):
        vehicle = fake_gateway.FakeVehicle(radio_id=1, travelled_m=0, sequence=65_535)
        frame = vehicle.available_frame(timestamp=0)
        self.assertEqual("0000", frame[3:5].hex())


class OrderDeskTest(unittest.TestCase):
    ORDER = bytes.fromhex("10002A00070C04D201021B46169902E14E72C664")

    def setUp(self):
        self.submitted_frames = []
        self.reports = queue.Queue()

    def open_desk(self, out_of_range=()):
        vehicle = fake_gateway.FakeVehicle(42, travelled_m=0, sequence=1020)
        return fake_gateway.OrderDesk(
            [vehicle], out_of_range, self.submitted_frames.append, self.reports.put, emission_interval=0.02
        )

    def order(self):
        return {"type": "SEND", "id": 512, "frame": base64.b64encode(self.ORDER).decode(), "retry": True}

    def test_a_vehicle_acknowledges_its_order(self):
        desk = self.open_desk()

        desk.handle(self.order())
        desk.handle(self.order())
        desk.handle({"type": "STOP", "id": 512})

        self.assertEqual([bytes.fromhex("7F002A03FD020007BD64")], self.submitted_frames)
        self.assertEqual(
            {"type": "RESULT", "id": 512, "status": "STOPPED", "emissionCount": 1}, self.reports.get(timeout=2)
        )

    def test_an_order_without_answer_is_abandoned_after_four_emissions(self):
        self.open_desk(out_of_range={42}).handle(self.order())

        self.assertEqual(
            {"type": "RESULT", "id": 512, "status": "ABANDONED", "emissionCount": 4}, self.reports.get(timeout=2)
        )
        self.assertEqual([], self.submitted_frames)

    def test_ignores_acknowledgements_and_unknown_messages(self):
        desk = self.open_desk()

        desk.handle({"type": "SEND", "id": None, "frame": "fwAqAAkCA/ldiA==", "retry": False})
        desk.handle({"type": "UNKNOWN"})

        self.assertTrue(self.reports.empty())
        self.assertEqual([], self.submitted_frames)

    def play(self, actions):
        frames = queue.Queue()
        vehicle = fake_gateway.FakeVehicle(42, travelled_m=0, sequence=1020)
        player = fake_gateway.MissionPlayer(frames.put, step_seconds=0.02)
        for action in actions:
            getattr(player, action)(vehicle, 1234)
        return self.read_statuses(frames)

    def read_statuses(self, frames):
        statuses = []
        while True:
            try:
                frame = frames.get(timeout=0.3)
            except queue.Empty:
                return statuses
            if frame[0] == fake_gateway.STATUS_TYPE:
                _, intervention_radio_number, status_code = struct.unpack(">IHB", frame[6:13])
                statuses.append((intervention_radio_number, status_code))

    def test_an_order_starts_the_mission_of_its_intervention(self):
        frames = queue.Queue()
        vehicle = fake_gateway.FakeVehicle(42, travelled_m=0, sequence=1020)
        player = fake_gateway.MissionPlayer(frames.put, step_seconds=0.02)
        desk = fake_gateway.OrderDesk([vehicle], (), frames.put, self.reports.put, mission_player=player)

        desk.handle(self.order())

        self.assertEqual([(1234, 1), (1234, 2), (1234, 3), (1234, 4)], self.read_statuses(frames))

    def test_a_vehicle_plays_its_mission_once(self):
        self.assertEqual([(1234, 1), (1234, 2), (1234, 3), (1234, 4)], self.play(["start", "start"]))

    def test_a_vehicle_cancelled_before_leaving_stays_at_the_station(self):
        self.assertEqual([], self.play(["start", "cancel"]))

    def test_finds_the_socket_next_to_the_api(self):
        self.assertEqual("wss://api.example.org/ws/gateway", fake_gateway.to_socket_url("https://api.example.org/api/v1"))
        self.assertEqual("ws://127.0.0.1:8080/ws/gateway", fake_gateway.to_socket_url("http://127.0.0.1:8080/api/v1"))


if __name__ == "__main__":
    unittest.main()
