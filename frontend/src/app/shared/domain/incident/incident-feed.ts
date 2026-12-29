import { Injectable, inject } from '@angular/core';
import { Observable, merge, of, switchMap } from 'rxjs';
import { RealtimeService } from '../../../core/realtime/realtime.service';
import { IncidentApi } from './incident-api';
import { Incident, incidentMessageSchema } from './incident.dto';

const incidentsTopic = '/topic/incidents';

@Injectable({ providedIn: 'root' })
export class IncidentFeed {
  private readonly incidentApi = inject(IncidentApi);
  private readonly realtime = inject(RealtimeService);

  watchOpenIncidents(): Observable<Incident[]> {
    return merge(
      of('start'),
      this.realtime.connected$,
      this.realtime.watch(incidentsTopic, incidentMessageSchema),
    ).pipe(switchMap(() => this.incidentApi.listOpenIncidents()));
  }
}
