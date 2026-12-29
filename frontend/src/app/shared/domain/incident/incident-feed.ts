import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { RealtimeService } from '../../../core/realtime/realtime.service';
import { IncidentApi } from './incident-api';
import { Incident, incidentMessageSchema } from './incident.dto';

const incidentsTopic = '/topic/incidents';

@Injectable({ providedIn: 'root' })
export class IncidentFeed {
  private readonly incidentApi = inject(IncidentApi);
  private readonly realtime = inject(RealtimeService);

  watchOpenIncidents(): Observable<Incident[]> {
    return this.realtime.reloadOnChange(incidentsTopic, incidentMessageSchema, () =>
      this.incidentApi.listOpenIncidents(),
    );
  }
}
