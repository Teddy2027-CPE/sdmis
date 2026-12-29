import { InjectionToken } from '@angular/core';
import * as zod from 'zod';
import { parseDto } from '../api/dto';

const runtimeConfigSchema = zod
  .object({
    apiUrl: zod.url(),
    keycloak: zod
      .object({
        url: zod.url(),
        realm: zod.string().min(1),
        clientId: zod.string().min(1),
      })
      .readonly(),
  })
  .readonly();

export type RuntimeConfig = zod.infer<typeof runtimeConfigSchema>;

export const RUNTIME_CONFIG = new InjectionToken<RuntimeConfig>('runtime configuration');

export async function loadRuntimeConfig(): Promise<RuntimeConfig> {
  const response = await fetch('config.json', { cache: 'no-cache' });
  if (!response.ok) {
    throw new Error(`Unable to load config.json (HTTP ${response.status})`);
  }
  return parseDto(runtimeConfigSchema, await response.json(), 'config.json');
}
