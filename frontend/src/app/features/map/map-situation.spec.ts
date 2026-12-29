import { createVehicleResponse, gerlandStation, partDieuStation } from '../../../testing/vehicles';
import { vehiclesSchema } from '../../shared/domain/vehicle/vehicle.dto';
import { describeStations, describeVehiclesOutsideStations } from './map-situation';

const stations = [partDieuStation, gerlandStation];
const lastPosition = createVehicleResponse().lastPosition;
const now = new Date('2026-12-09T14:30:30Z');
const later = new Date('2026-12-09T14:31:30Z');

function createVehicles(...changes: object[]) {
  return vehiclesSchema.parse(changes.map((change) => createVehicleResponse(change)));
}

describe('describeStations', () => {
  it('counts the available vehicles of each station', () => {
    const vehicles = createVehicles({ id: 1 }, { id: 2 }, { id: 3, status: 'UNAVAILABLE' });

    const counts = describeStations(stations, vehicles).map(
      ({ availableVehicleCount }) => availableVehicleCount,
    );

    expect(counts).toEqual([2, 0]);
  });
});

describe('describeVehiclesOutsideStations', () => {
  it('hides a vehicle without position or available at its station', () => {
    const vehicles = createVehicles(
      { id: 1, lastPosition: null },
      { id: 2, lastPosition: { ...lastPosition, coordinates: partDieuStation.position } },
    );

    expect(describeVehiclesOutsideStations(stations, vehicles, now)).toEqual([]);
  });

  it('marks as stale the old position of an engaged vehicle only', () => {
    const vehicles = createVehicles({ id: 1, status: 'EN_ROUTE' }, { id: 2 });

    const findStaleness = (date: Date) =>
      describeVehiclesOutsideStations(stations, vehicles, date).map(({ isStale }) => isStale);

    expect(findStaleness(now)).toEqual([false, false]);
    expect(findStaleness(later)).toEqual([true, false]);
  });
});
