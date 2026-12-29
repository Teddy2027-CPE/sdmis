import type { Incident, ReportableIncidentType } from '../app/shared/domain/incident/incident.dto';

export const testApiUrl = 'http://localhost:8080/api/v1';

export const houseFire: ReportableIncidentType = {
  code: 'HOUSE_FIRE',
  label: "Incendie d'habitation",
  icon: 'house-fire',
  requiredVehicles: [
    { severity: 1, vehicleTypeCode: 'FPT', quantity: 1 },
    { severity: 2, vehicleTypeCode: 'FPT', quantity: 1 },
    { severity: 2, vehicleTypeCode: 'EPA', quantity: 1 },
  ],
};

export function createIncident(changes: Partial<Incident> = {}): Incident {
  return {
    id: 1,
    type: { code: houseFire.code, label: houseFire.label, icon: houseFire.icon },
    severity: 2,
    status: 'REPORTED',
    position: { lat: 45.76, lon: 4.85 },
    address: null,
    description: null,
    reportedAt: '2026-12-29T13:32:00Z',
    version: 0,
    ...changes,
  };
}
