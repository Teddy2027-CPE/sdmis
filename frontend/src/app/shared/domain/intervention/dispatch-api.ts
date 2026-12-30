import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { emptySchema } from '../../../core/api/dto';
import { DtoHttpClient } from '../../../core/api/dto-http-client';
import { RUNTIME_CONFIG } from '../../../core/config/runtime-config';
import type { Incident } from '../incident/incident.dto';
import {
  AvailableVehicle,
  availableVehiclesSchema,
  createdInterventionSchema,
  manualDispatchSchema,
  proposalRejectionSchema,
  proposalValidationSchema,
} from './dispatch.dto';
import type { Proposal } from './proposal.dto';

@Injectable({ providedIn: 'root' })
export class DispatchApi {
  private readonly client = inject(DtoHttpClient);
  private readonly apiUrl = inject(RUNTIME_CONFIG).apiUrl;

  listAvailableVehicles(incidentId: number): Observable<readonly AvailableVehicle[]> {
    return this.client.request('GET', `${this.apiUrl}/incidents/${incidentId}/available-vehicles`, {
      responseSchema: availableVehiclesSchema,
    });
  }

  validate({ id, version }: Proposal, vehicleIds: number[]): Observable<null> {
    return this.client.request('POST', `${this.apiUrl}/interventions/${id}/validation`, {
      body: { schema: proposalValidationSchema, value: { version, vehicleIds } },
      responseSchema: emptySchema,
    });
  }

  reject({ id, version }: Proposal): Observable<null> {
    return this.client.request('POST', `${this.apiUrl}/interventions/${id}/rejection`, {
      body: { schema: proposalRejectionSchema, value: { version } },
      responseSchema: emptySchema,
    });
  }

  dispatchManually({ id, version }: Incident, vehicleIds: number[]): Observable<null> {
    return this.client
      .request('POST', `${this.apiUrl}/interventions`, {
        body: {
          schema: manualDispatchSchema,
          value: { incidentId: id, incidentVersion: version, vehicleIds },
        },
        responseSchema: createdInterventionSchema,
      })
      .pipe(map(() => null));
  }
}
