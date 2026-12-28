import { Provider } from '@angular/core';
import Keycloak from 'keycloak-js';

export function createFakeKeycloak(...roles: string[]) {
  return {
    token: 'access-token',
    tokenParsed: {
      given_name: 'Louise',
      family_name: 'Martin',
      preferred_username: 'lmartin',
      realm_access: { roles },
    },
    init: vi.fn().mockResolvedValue(true),
    updateToken: vi.fn().mockResolvedValue(false),
    logout: vi.fn().mockResolvedValue(undefined),
  };
}

export type FakeKeycloak = ReturnType<typeof createFakeKeycloak>;

export function provideFakeKeycloak(keycloak: FakeKeycloak): Provider {
  return { provide: Keycloak, useValue: keycloak };
}
