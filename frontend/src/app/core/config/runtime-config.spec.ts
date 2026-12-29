import publicConfig from '../../../../public/config.json';
import { loadRuntimeConfig } from './runtime-config';

function serveConfig(config: unknown): void {
  vi.spyOn(globalThis, 'fetch').mockResolvedValue(Response.json(config));
}

describe('loadRuntimeConfig', () => {
  afterEach(() => vi.restoreAllMocks());

  it('accepts the configuration of the repository', async () => {
    serveConfig(publicConfig);

    await expect(loadRuntimeConfig()).resolves.toEqual(publicConfig);
  });

  it('names the missing field', async () => {
    serveConfig({ apiUrl: publicConfig.apiUrl });

    await expect(loadRuntimeConfig()).rejects.toThrow(/config\.json[\s\S]*keycloak/);
  });
});
