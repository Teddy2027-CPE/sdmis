import type { VehicleAppearance } from '../vehicle/vehicle-status';

export const knownAssignmentStatuses = [
  'DISPATCHED',
  'EN_ROUTE',
  'ON_SITE',
  'RETURNING',
  'COMPLETED',
  'CANCELLED',
  'INTERRUPTED',
] as const;

type KnownAssignmentStatus = (typeof knownAssignmentStatuses)[number];

export interface AssignmentStatusPresentation {
  readonly labelKey: string;
  readonly appearance: VehicleAppearance;
}

const presentations: Record<KnownAssignmentStatus, AssignmentStatusPresentation> = {
  DISPATCHED: { labelKey: 'vehicleStatus.dispatched', appearance: 'dispatched' },
  EN_ROUTE: { labelKey: 'vehicleStatus.enRoute', appearance: 'moving' },
  ON_SITE: { labelKey: 'vehicleStatus.onSite', appearance: 'on-site' },
  RETURNING: { labelKey: 'vehicleStatus.returning', appearance: 'returning' },
  COMPLETED: { labelKey: 'assignmentStatus.completed', appearance: 'outlined' },
  CANCELLED: { labelKey: 'assignmentStatus.cancelled', appearance: 'stale' },
  INTERRUPTED: { labelKey: 'assignmentStatus.interrupted', appearance: 'broken' },
};

function isKnownAssignmentStatus(status: string): status is KnownAssignmentStatus {
  return knownAssignmentStatuses.some((knownStatus) => knownStatus === status);
}

export function describeAssignmentStatus(status: string): AssignmentStatusPresentation {
  return isKnownAssignmentStatus(status)
    ? presentations[status]
    : { labelKey: status, appearance: 'outlined' };
}
