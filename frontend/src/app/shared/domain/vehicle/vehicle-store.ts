import { Injectable, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { Observable, retry, switchMap } from 'rxjs';
import { DtoHttpClient } from '../../../core/api/dto-http-client';
import { RUNTIME_CONFIG } from '../../../core/config/runtime-config';
import { followSnapshot } from '../../../core/realtime/follow-snapshot';
import { RealtimeService } from '../../../core/realtime/realtime.service';
import { applyVehicleMessage } from './vehicle-changes';
import { Vehicle, vehicleMessageSchema, vehiclesSchema } from './vehicle.dto';

const vehiclesTopic = '/topic/vehicles';
const retryDelayInMilliseconds = 5000;

@Injectable()
export class VehicleStore {
  private readonly client = inject(DtoHttpClient);
  private readonly realtime = inject(RealtimeService);
  private readonly vehiclesUrl = `${inject(RUNTIME_CONFIG).apiUrl}/vehicles`;

  readonly vehicles = toSignal(
    this.realtime.connected$.pipe(switchMap(() => this.loadThenFollow())),
    { initialValue: [] },
  );

  private loadThenFollow(): Observable<readonly Vehicle[]> {
    return followSnapshot(
      this.client
        .request('GET', this.vehiclesUrl, { responseSchema: vehiclesSchema })
        .pipe(retry({ delay: retryDelayInMilliseconds })),
      this.realtime.watch(vehiclesTopic, vehicleMessageSchema),
      applyVehicleMessage,
    );
  }
}
