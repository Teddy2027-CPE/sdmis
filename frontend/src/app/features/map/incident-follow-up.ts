import { Component, input, output } from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';
import type { Incident } from '../../shared/domain/incident/incident.dto';
import { IncidentRecap } from '../../shared/domain/incident/incident-recap';
import type { DispatchedIntervention } from '../../shared/domain/intervention/dispatched-intervention.dto';
import { Button } from '../../shared/ui/button/button';
import { IncidentEndingForm } from './incident-ending-form';

@Component({
  selector: 'app-incident-follow-up',
  imports: [Button, IncidentEndingForm, IncidentRecap, TranslocoPipe],
  templateUrl: './incident-follow-up.html',
})
export class IncidentFollowUp {
  readonly incident = input.required<Incident>();
  readonly interventions = input.required<readonly DispatchedIntervention[]>();
  readonly sending = input(false);
  readonly closed = output<string>();
  readonly left = output();
}
