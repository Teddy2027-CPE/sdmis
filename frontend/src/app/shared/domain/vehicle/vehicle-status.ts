export const knownVehicleStatuses = [
  'AVAILABLE',
  'DISPATCHED',
  'EN_ROUTE',
  'ON_SITE',
  'RETURNING',
  'UNAVAILABLE',
] as const;

export type KnownVehicleStatus = (typeof knownVehicleStatuses)[number];

export type VehicleAppearance =
  'outlined' | 'proposed' | 'dispatched' | 'moving' | 'on-site' | 'returning' | 'broken' | 'stale';

export interface VehicleStatusPresentation {
  readonly labelKey: string;
  readonly appearance: VehicleAppearance;
  readonly isEngaged: boolean;
}

const presentations: Record<KnownVehicleStatus, VehicleStatusPresentation> = {
  AVAILABLE: { labelKey: 'vehicleStatus.available', appearance: 'outlined', isEngaged: false },
  DISPATCHED: { labelKey: 'vehicleStatus.dispatched', appearance: 'dispatched', isEngaged: true },
  EN_ROUTE: { labelKey: 'vehicleStatus.enRoute', appearance: 'moving', isEngaged: true },
  ON_SITE: { labelKey: 'vehicleStatus.onSite', appearance: 'on-site', isEngaged: true },
  RETURNING: { labelKey: 'vehicleStatus.returning', appearance: 'returning', isEngaged: true },
  UNAVAILABLE: { labelKey: 'vehicleStatus.unavailable', appearance: 'broken', isEngaged: false },
};

function isKnownVehicleStatus(status: string): status is KnownVehicleStatus {
  return knownVehicleStatuses.some((knownStatus) => knownStatus === status);
}

export function findVehicleStatusPresentation(status: string): VehicleStatusPresentation | null {
  return isKnownVehicleStatus(status) ? presentations[status] : null;
}
