import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { emptySchema } from '../../../core/api/dto';
import { DtoHttpClient } from '../../../core/api/dto-http-client';
import { RUNTIME_CONFIG } from '../../../core/config/runtime-config';
import {
  Incident,
  IncidentReport,
  ReportableIncidentType,
  incidentCancellationSchema,
  incidentClosureSchema,
  incidentFilterSchema,
  incidentReportSchema,
  incidentSchema,
  incidentsSchema,
  reportableIncidentTypesSchema,
} from './incident.dto';

@Injectable({ providedIn: 'root' })
export class IncidentApi {
  private readonly client = inject(DtoHttpClient);
  private readonly apiUrl = inject(RUNTIME_CONFIG).apiUrl;

  listReportableTypes(): Observable<ReportableIncidentType[]> {
    return this.client.request('GET', `${this.apiUrl}/incident-types`, {
      responseSchema: reportableIncidentTypesSchema,
    });
  }

  listOpenIncidents(): Observable<Incident[]> {
    return this.client.request('GET', `${this.apiUrl}/incidents`, {
      query: { schema: incidentFilterSchema, value: { status: 'OPEN' } },
      responseSchema: incidentsSchema,
    });
  }

  close({ id, version }: Incident, note: string): Observable<null> {
    return this.client.request('POST', `${this.apiUrl}/incidents/${id}/closure`, {
      body: { schema: incidentClosureSchema, value: { version, ...(note && { note }) } },
      responseSchema: emptySchema,
    });
  }

  cancel({ id, version }: Incident, reason: string): Observable<null> {
    return this.client.request('POST', `${this.apiUrl}/incidents/${id}/cancellation`, {
      body: { schema: incidentCancellationSchema, value: { version, reason } },
      responseSchema: emptySchema,
    });
  }

  report(report: IncidentReport): Observable<Incident> {
    return this.client.request('POST', `${this.apiUrl}/incidents`, {
      body: { schema: incidentReportSchema, value: report },
      responseSchema: incidentSchema,
    });
  }
}
