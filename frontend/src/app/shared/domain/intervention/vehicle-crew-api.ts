import { Injectable, inject } from '@angular/core';
import { Observable, retry } from 'rxjs';
import { emptySchema } from '../../../core/api/dto';
import { DtoHttpClient } from '../../../core/api/dto-http-client';
import { RUNTIME_CONFIG } from '../../../core/config/runtime-config';
import { RealtimeService } from '../../../core/realtime/realtime.service';
import { interventionMessageSchema } from './proposal.dto';
import {
  VehicleCrew,
  alertRoundSchema,
  vehicleCrewFilterSchema,
  vehicleCrewsSchema,
} from './vehicle-crew.dto';

const interventionsTopic = '/topic/interventions';
const retryDelayInMilliseconds = 5000;

@Injectable({ providedIn: 'root' })
export class VehicleCrewApi {
  private readonly client = inject(DtoHttpClient);
  private readonly realtime = inject(RealtimeService);
  private readonly vehicleCrewsUrl = `${inject(RUNTIME_CONFIG).apiUrl}/vehicle-crews`;

  watchCrews(): Observable<readonly VehicleCrew[]> {
    return this.realtime.reloadOnChange(interventionsTopic, interventionMessageSchema, () =>
      this.client
        .request('GET', this.vehicleCrewsUrl, {
          query: { schema: vehicleCrewFilterSchema, value: { status: 'ACTIVE' } },
          responseSchema: vehicleCrewsSchema,
        })
        .pipe(retry({ delay: retryDelayInMilliseconds })),
    );
  }

  resendAlerts({ assignmentId, alertRound }: VehicleCrew): Observable<null> {
    return this.client.request('POST', `${this.vehicleCrewsUrl}/${assignmentId}/alert-rounds`, {
      body: { schema: alertRoundSchema, value: { alertRound } },
      responseSchema: emptySchema,
    });
  }

  acceptReducedCrew({ assignmentId }: VehicleCrew): Observable<null> {
    return this.client.request('POST', `${this.vehicleCrewsUrl}/${assignmentId}/reduced-crew`, {
      responseSchema: emptySchema,
    });
  }
}
