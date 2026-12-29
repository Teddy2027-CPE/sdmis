import { Coordinates } from '../../shared/domain/geography/coordinates.dto';
import { Station } from '../../shared/domain/station/station.dto';
import { findVehicleStatusPresentation } from '../../shared/domain/vehicle/vehicle-status';
import { Vehicle } from '../../shared/domain/vehicle/vehicle.dto';

const stationRadiusInMeters = 150;
const stalePositionAgeInMilliseconds = 60_000;
const metersPerDegree = 111_320;

export interface StationSituation {
  readonly station: Station;
  readonly availableVehicleCount: number;
}

export interface VehicleSituation {
  readonly vehicle: Vehicle;
  readonly coordinates: Coordinates;
  readonly isStale: boolean;
}

export function describeStations(
  stations: readonly Station[],
  vehicles: readonly Vehicle[],
): StationSituation[] {
  return stations.map((station) => ({
    station,
    availableVehicleCount: vehicles.filter(
      (vehicle) => vehicle.stationId === station.id && vehicle.status === 'AVAILABLE',
    ).length,
  }));
}

export function describeVehiclesOutsideStations(
  stations: readonly Station[],
  vehicles: readonly Vehicle[],
  now: Date,
): VehicleSituation[] {
  return vehicles.flatMap((vehicle) => {
    if (!vehicle.lastPosition || isWaitingAtStation(vehicle, stations)) {
      return [];
    }
    const { coordinates, recordedAt } = vehicle.lastPosition;
    const isEngaged = findVehicleStatusPresentation(vehicle.status)?.isEngaged ?? false;
    const age = now.getTime() - recordedAt.getTime();
    return [{ vehicle, coordinates, isStale: isEngaged && age > stalePositionAgeInMilliseconds }];
  });
}

function isWaitingAtStation(vehicle: Vehicle, stations: readonly Station[]): boolean {
  const station = stations.find(({ id }) => id === vehicle.stationId);
  return (
    vehicle.status === 'AVAILABLE' &&
    vehicle.lastPosition !== null &&
    station !== undefined &&
    measureDistance(vehicle.lastPosition.coordinates, station.position) <= stationRadiusInMeters
  );
}

function measureDistance(start: Coordinates, end: Coordinates): number {
  const northMeters = (end.lat - start.lat) * metersPerDegree;
  const eastMeters =
    (end.lon - start.lon) * metersPerDegree * Math.cos((start.lat * Math.PI) / 180);
  return Math.hypot(northMeters, eastMeters);
}
