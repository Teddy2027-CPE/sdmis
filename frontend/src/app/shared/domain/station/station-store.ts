import { Injectable, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { retry } from 'rxjs';
import { DtoHttpClient } from '../../../core/api/dto-http-client';
import { RUNTIME_CONFIG } from '../../../core/config/runtime-config';
import { stationsSchema } from './station.dto';

const retryDelayInMilliseconds = 5000;

@Injectable()
export class StationStore {
  readonly stations = toSignal(
    inject(DtoHttpClient)
      .request('GET', `${inject(RUNTIME_CONFIG).apiUrl}/stations`, {
        responseSchema: stationsSchema,
      })
      .pipe(retry({ delay: retryDelayInMilliseconds })),
    { initialValue: [] },
  );
}
