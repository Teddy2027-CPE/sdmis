import { InjectionToken } from '@angular/core';

export interface RuntimeConfig {
  readonly apiUrl: string;
  readonly keycloak: {
    readonly url: string;
    readonly realm: string;
    readonly clientId: string;
  };
}

export const RUNTIME_CONFIG = new InjectionToken<RuntimeConfig>('runtime configuration');

export async function loadRuntimeConfig(): Promise<RuntimeConfig> {
  const response = await fetch('config.json', { cache: 'no-cache' });
  if (!response.ok) {
    throw new Error(`Unable to load config.json (HTTP ${response.status})`);
  }
  return (await response.json()) as RuntimeConfig;
}
