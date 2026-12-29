export const partDieuStation = {
  id: 1,
  name: 'Lyon Part-Dieu',
  address: 'Lyon 3e',
  position: { lat: 45.76, lon: 4.856 },
};

export const gerlandStation = {
  id: 2,
  name: 'Lyon Gerland',
  address: 'Lyon 7e',
  position: { lat: 45.73, lon: 4.833 },
};

export function createVehicleResponse(changes: object = {}) {
  return {
    id: 10,
    radioId: 1,
    typeCode: 'FPT',
    stationId: partDieuStation.id,
    status: 'AVAILABLE',
    version: 0,
    lastPosition: {
      coordinates: { lat: 45.7578, lon: 4.832 },
      speedKmh: 50,
      headingDeg: 90,
      recordedAt: '2026-12-09T14:30:00Z',
    },
    ...changes,
  };
}
