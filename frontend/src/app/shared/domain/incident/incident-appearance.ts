import { IconName, isIconName } from '../../ui/icon/icons';

export type SeverityTone = 'low' | 'medium' | 'high';

export function findIncidentIcon(icon: string): IconName {
  return isIconName(icon) ? icon : 'incident';
}

export function findSeverityTone(severity: number): SeverityTone {
  if (severity >= 3) {
    return 'high';
  }
  return severity === 2 ? 'medium' : 'low';
}
