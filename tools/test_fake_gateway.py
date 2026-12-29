import json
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

    def test_the_sequence_wraps_around(self):
        vehicle = fake_gateway.FakeVehicle(radio_id=1, travelled_m=0, sequence=65_535)
        frame = vehicle.available_frame(timestamp=0)
        self.assertEqual("0000", frame[3:5].hex())


if __name__ == "__main__":
    unittest.main()
