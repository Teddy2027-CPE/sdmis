import { createVehicleResponse } from '../../../../testing/vehicles';
import { applyVehicleMessage } from './vehicle-changes';
import { VehicleMessage, vehicleMessageSchema, vehiclesSchema } from './vehicle.dto';

const vehicles = vehiclesSchema.parse([
  createVehicleResponse({ version: 3 }),
  createVehicleResponse({ id: 11, radioId: 2 }),
]);

function moveAt(recordedAt: string): VehicleMessage {
  return vehicleMessageSchema.parse({
    type: 'VEHICLE_MOVED',
    vehicleId: 10,
    coordinates: { lat: 45.76, lon: 4.85 },
    speedKmh: 30,
    headingDeg: 180,
    recordedAt,
  });
}

function changeStatus(status: string, version: number): VehicleMessage {
  return vehicleMessageSchema.parse({
    type: 'VEHICLE_STATUS_CHANGED',
    vehicleId: 10,
    status,
    version,
  });
}

describe('applyVehicleMessage', () => {
  it('moves the vehicle of the message only', () => {
    const [moved, other] = applyVehicleMessage(vehicles, moveAt('2026-12-09T14:30:10Z'));

    expect(moved?.lastPosition?.coordinates).toEqual({ lat: 45.76, lon: 4.85 });
    expect(other).toBe(vehicles[1]);
  });

  it('ignores an older position', () => {
    const [vehicle] = applyVehicleMessage(vehicles, moveAt('2026-12-09T14:29:50Z'));

    expect(vehicle).toBe(vehicles[0]);
  });

  it('changes the status', () => {
    const [vehicle] = applyVehicleMessage(vehicles, changeStatus('EN_ROUTE', 4));

    expect(vehicle).toMatchObject({ status: 'EN_ROUTE', version: 4 });
  });

  it('ignores an older status', () => {
    const [vehicle] = applyVehicleMessage(vehicles, changeStatus('EN_ROUTE', 3));

    expect(vehicle?.status).toBe('AVAILABLE');
  });

  it('keeps a status it does not know', () => {
    const [vehicle] = applyVehicleMessage(vehicles, changeStatus('TOWED', 4));

    expect(vehicle?.status).toBe('TOWED');
  });
});
