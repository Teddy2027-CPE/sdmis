import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom } from 'rxjs';
import { createIncident, houseFire, testApiUrl } from '../../../../testing/incidents';
import { RUNTIME_CONFIG } from '../../../core/config/runtime-config';
import { IncidentApi } from './incident-api';

describe('IncidentApi', () => {
  let api: IncidentApi;
  let server: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: RUNTIME_CONFIG, useValue: { apiUrl: testApiUrl } },
      ],
    });
    api = TestBed.inject(IncidentApi);
    server = TestBed.inject(HttpTestingController);
  });

  afterEach(() => server.verify());

  it('asks for the open incidents only', async () => {
    const incidents = firstValueFrom(api.listOpenIncidents());
    server.expectOne(`${testApiUrl}/incidents?status=OPEN`).flush([createIncident()]);

    await expect(incidents).resolves.toEqual([createIncident()]);
  });

  it('accepts an incident whose status is not known yet', async () => {
    const incidents = firstValueFrom(api.listOpenIncidents());
    server
      .expectOne(`${testApiUrl}/incidents?status=OPEN`)
      .flush([createIncident({ status: 'SUSPENDED' })]);

    await expect(incidents).resolves.toHaveLength(1);
  });

  it('reads the types and their required vehicles', async () => {
    const types = firstValueFrom(api.listReportableTypes());
    server.expectOne(`${testApiUrl}/incident-types`).flush([houseFire]);

    await expect(types).resolves.toEqual([houseFire]);
  });

  it('sends the report', async () => {
    const report = { typeCode: 'HOUSE_FIRE', severity: 2, position: { lat: 45.76, lon: 4.85 } };
    const incident = firstValueFrom(api.report(report));
    const request = server.expectOne({ method: 'POST', url: `${testApiUrl}/incidents` });
    request.flush(createIncident());

    expect(request.request.body).toEqual(report);
    await expect(incident).resolves.toEqual(createIncident());
  });
});
