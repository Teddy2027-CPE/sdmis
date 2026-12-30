import type { IconName } from '../../shared/ui/icon/icons';
import type { Role } from '../auth/role';

export interface NavigationEntry {
  readonly path: string;
  readonly labelKey: string;
  readonly icon: IconName;
  readonly roles: readonly Role[];
}

export const navigation = {
  map: { path: 'map', labelKey: 'navigation.map', icon: 'map', roles: ['operator'] },
  missions: {
    path: 'missions',
    labelKey: 'navigation.missions',
    icon: 'missions',
    roles: ['operator'],
  },
  history: {
    path: 'history',
    labelKey: 'navigation.history',
    icon: 'history',
    roles: ['operator', 'administrator'],
  },
  referenceData: {
    path: 'reference-data',
    labelKey: 'navigation.referenceData',
    icon: 'reference-data',
    roles: ['administrator'],
  },
  accounts: {
    path: 'accounts',
    labelKey: 'navigation.accounts',
    icon: 'accounts',
    roles: ['administrator'],
  },
} as const satisfies Record<string, NavigationEntry>;

export const navigationEntries: readonly NavigationEntry[] = Object.values(navigation);

/** Hors du menu principal : ouverte depuis le menu du compte, pour tous les rôles. */
export const legalNoticePath = 'legal-notice';
