import { Component, inject, input, output } from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';
import { LanguageService } from '../../../core/language/language.service';
import { formatParisTime } from '../../date/paris-time';
import { ProposalDecision } from '../intervention/proposal-decision';
import { ProposalSummary } from '../intervention/proposal-summary';
import { Proposal } from '../intervention/proposal.dto';
import { UnansweredOrders } from '../intervention/unanswered-orders';
import type { VehicleCrew } from '../intervention/vehicle-crew.dto';
import { VehicleCrews } from '../intervention/vehicle-crews';
import type { UnansweredOrder } from '../intervention/vehicle-order.dto';
import { Station } from '../station/station.dto';
import { isAwaitingDispatch } from './incident-status';
import { IncidentMarker } from './incident-marker';
import type { Incident } from './incident.dto';

@Component({
  selector: 'app-incident-list',
  imports: [
    IncidentMarker,
    ProposalDecision,
    ProposalSummary,
    TranslocoPipe,
    UnansweredOrders,
    VehicleCrews,
  ],
  templateUrl: './incident-list.html',
  styleUrl: './incident-list.css',
})
export class IncidentList {
  readonly heading = input.required<string>();
  readonly incidents = input.required<readonly Incident[]>();
  readonly proposals = input<readonly Proposal[]>([]);
  readonly stations = input<readonly Station[]>([]);
  readonly unansweredOrders = input<readonly UnansweredOrder[]>([]);
  readonly crews = input<readonly VehicleCrew[]>([]);
  readonly sending = input(false);
  readonly validated = output<Proposal>();
  readonly choiceRequested = output<Incident>();
  readonly alertsResent = output<VehicleCrew>();
  readonly reducedCrewAccepted = output<VehicleCrew>();

  private readonly language = inject(LanguageService);

  protected readonly isAwaitingDispatch = isAwaitingDispatch;

  protected findProposal(incident: Incident): Proposal | undefined {
    return this.proposals().find(({ incidentId }) => incidentId === incident.id);
  }

  protected findUnansweredOrders(incident: Incident): readonly UnansweredOrder[] {
    return this.unansweredOrders().filter(({ incidentId }) => incidentId === incident.id);
  }

  protected findCrews(incident: Incident): readonly VehicleCrew[] {
    return this.crews().filter(({ incidentId }) => incidentId === incident.id);
  }

  protected formatTime(reportedAt: string): string {
    return formatParisTime(new Date(reportedAt), this.language.current());
  }
}
