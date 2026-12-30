import type { Incident } from './incident.dto';

const statusesBeforeDispatch = new Set<string>(['REPORTED', 'AWAITING_VALIDATION']);

export function isAwaitingDispatch({ status }: Pick<Incident, 'status'>): boolean {
  return statusesBeforeDispatch.has(status);
}
