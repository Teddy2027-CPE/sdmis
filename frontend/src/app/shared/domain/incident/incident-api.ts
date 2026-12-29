import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { DtoHttpClient } from '../../../core/api/dto-http-client';
import { RUNTIME_CONFIG } from '../../../core/config/runtime-config';
import {
  Incident,
  IncidentReport,
  ReportableIncidentType,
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

  report(report: IncidentReport): Observable<Incident> {
    return this.client.request('POST', `${this.apiUrl}/incidents`, {
      body: { schema: incidentReportSchema, value: report },
      responseSchema: incidentSchema,
    });
  }
}
