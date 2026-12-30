import { Injectable, inject } from '@angular/core';
import { Observable, retry } from 'rxjs';
import { DtoHttpClient } from '../../../core/api/dto-http-client';
import { RUNTIME_CONFIG } from '../../../core/config/runtime-config';
import { RealtimeService } from '../../../core/realtime/realtime.service';
import {
  DispatchedIntervention,
  dispatchedInterventionsSchema,
} from './dispatched-intervention.dto';
import { interventionMessageSchema } from './proposal.dto';

const interventionsTopic = '/topic/interventions';
const retryDelayInMilliseconds = 5000;

@Injectable({ providedIn: 'root' })
export class DispatchedInterventionFeed {
  private readonly client = inject(DtoHttpClient);
  private readonly realtime = inject(RealtimeService);
  private readonly interventionsUrl = `${inject(RUNTIME_CONFIG).apiUrl}/dispatched-interventions`;

  watchDispatchedInterventions(): Observable<readonly DispatchedIntervention[]> {
    return this.realtime.reloadOnChange(interventionsTopic, interventionMessageSchema, () =>
      this.client
        .request('GET', this.interventionsUrl, { responseSchema: dispatchedInterventionsSchema })
        .pipe(retry({ delay: retryDelayInMilliseconds })),
    );
  }
}
