import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom } from 'rxjs';
import * as zod from 'zod';
import { InvalidDtoError, emptySchema } from './dto';
import { DtoHttpClient } from './dto-http-client';

const url = '/api/v1/stations';
const stationSchema = zod.object({ id: zod.number(), name: zod.string() });
const newStationSchema = zod.object({ name: zod.string().min(1) });
const stationFilterSchema = zod.object({ active: zod.boolean() });

describe('DtoHttpClient', () => {
  let client: DtoHttpClient;
  let server: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    client = TestBed.inject(DtoHttpClient);
    server = TestBed.inject(HttpTestingController);
  });

  afterEach(() => server.verify());

  it('returns the fields of the DTO only', async () => {
    const station = firstValueFrom(client.request('GET', url, { responseSchema: stationSchema }));
    server.expectOne(url).flush({ id: 1, name: 'Gerland', unknownField: true });

    await expect(station).resolves.toEqual({ id: 1, name: 'Gerland' });
  });

  it('refuses a response that does not match the DTO', async () => {
    const station = firstValueFrom(client.request('GET', url, { responseSchema: stationSchema }));
    server.expectOne(url).flush({ id: '1', name: 'Gerland' });

    await expect(station).rejects.toThrow(InvalidDtoError);
    await expect(station).rejects.toThrow(/the response of GET .*stations[\s\S]*id/);
  });

  it('sends the fields of the DTO only', async () => {
    const value = { name: 'Gerland', internalNote: 'not for the API' };
    const answer = firstValueFrom(
      client.request('POST', url, {
        body: { schema: newStationSchema, value },
        responseSchema: emptySchema,
      }),
    );
    const sentRequest = server.expectOne(url);
    sentRequest.flush(null);

    await expect(answer).resolves.toBeNull();
    expect(sentRequest.request.body).toEqual({ name: 'Gerland' });
  });

  it('sends nothing when the body does not match the DTO', async () => {
    const answer = firstValueFrom(
      client.request('POST', url, {
        body: { schema: newStationSchema, value: { name: '' } },
        responseSchema: emptySchema,
      }),
    );

    await expect(answer).rejects.toThrow(/the body of POST/);
    server.expectNone(url);
  });

  it('checks the query as well', () => {
    client
      .request('GET', url, {
        query: { schema: stationFilterSchema, value: { active: true } },
        responseSchema: zod.array(stationSchema),
      })
      .subscribe();

    expect(server.expectOne(`${url}?active=true`).request.method).toBe('GET');
  });
});
