import { Component, computed, inject, input } from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';
import { LanguageService } from '../../../core/language/language.service';
import { formatParisTime } from '../../date/paris-time';
import type { DispatchedIntervention } from '../intervention/dispatched-intervention.dto';
import { VehicleProgress } from '../intervention/vehicle-progress';
import type { Incident } from './incident.dto';

@Component({
  selector: 'app-incident-recap',
  imports: [TranslocoPipe, VehicleProgress],
  templateUrl: './incident-recap.html',
  styleUrl: './incident-recap.css',
})
export class IncidentRecap {
  readonly incident = input.required<Incident>();
  readonly interventions = input.required<readonly DispatchedIntervention[]>();

  private readonly language = inject(LanguageService);

  protected readonly summary = computed(() => ({
    severity: this.incident().severity,
    time: this.formatTime(new Date(this.incident().reportedAt)),
  }));
  protected readonly dispatches = computed(() =>
    this.interventions()
      .filter(({ incidentId }) => incidentId === this.incident().id)
      .map(({ id, validatedAt, vehicles }) => ({
        id,
        time: this.formatTime(validatedAt),
        vehicles,
      })),
  );

  private formatTime(date: Date): string {
    return formatParisTime(date, this.language.current());
  }
}
