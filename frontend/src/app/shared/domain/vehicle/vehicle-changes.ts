import { Vehicle, VehicleMessage } from './vehicle.dto';

export function applyVehicleMessage(
  vehicles: readonly Vehicle[],
  message: VehicleMessage,
): readonly Vehicle[] {
  return vehicles.map((vehicle) =>
    vehicle.id === message.vehicleId ? applyChange(vehicle, message) : vehicle,
  );
}

function applyChange(vehicle: Vehicle, message: VehicleMessage): Vehicle {
  switch (message.type) {
    case 'VEHICLE_MOVED': {
      const { coordinates, speedKmh, headingDeg, recordedAt } = message;
      return vehicle.lastPosition && vehicle.lastPosition.recordedAt >= recordedAt
        ? vehicle
        : { ...vehicle, lastPosition: { coordinates, speedKmh, headingDeg, recordedAt } };
    }
    case 'VEHICLE_STATUS_CHANGED': {
      return vehicle.version >= message.version
        ? vehicle
        : { ...vehicle, status: message.status, version: message.version };
    }
  }
}
