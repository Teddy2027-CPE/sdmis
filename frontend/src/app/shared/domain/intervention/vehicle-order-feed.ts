import { Injectable, inject } from '@angular/core';
import { Observable, retry } from 'rxjs';
import { DtoHttpClient } from '../../../core/api/dto-http-client';
import { RUNTIME_CONFIG } from '../../../core/config/runtime-config';
import { RealtimeService } from '../../../core/realtime/realtime.service';
import { interventionMessageSchema } from './proposal.dto';
import {
  UnansweredOrder,
  unansweredOrdersSchema,
  vehicleOrderFilterSchema,
} from './vehicle-order.dto';

const interventionsTopic = '/topic/interventions';
const retryDelayInMilliseconds = 5000;

@Injectable({ providedIn: 'root' })
export class VehicleOrderFeed {
  private readonly client = inject(DtoHttpClient);
  private readonly realtime = inject(RealtimeService);
  private readonly vehicleOrdersUrl = `${inject(RUNTIME_CONFIG).apiUrl}/vehicle-orders`;

  watchUnansweredOrders(): Observable<readonly UnansweredOrder[]> {
    return this.realtime.reloadOnChange(interventionsTopic, interventionMessageSchema, () =>
      this.client
        .request('GET', this.vehicleOrdersUrl, {
          query: { schema: vehicleOrderFilterSchema, value: { status: 'FAILED' } },
          responseSchema: unansweredOrdersSchema,
        })
        .pipe(retry({ delay: retryDelayInMilliseconds })),
    );
  }
}
