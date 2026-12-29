import { Component, inject, input } from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';
import { LanguageService } from '../../../core/language/language.service';
import { formatParisTime } from '../../date/paris-time';
import { ProposalSummary } from '../intervention/proposal-summary';
import { Proposal } from '../intervention/proposal.dto';
import { Station } from '../station/station.dto';
import { IncidentMarker } from './incident-marker';
import type { Incident } from './incident.dto';

@Component({
  selector: 'app-incident-list',
  imports: [IncidentMarker, ProposalSummary, TranslocoPipe],
  templateUrl: './incident-list.html',
  styleUrl: './incident-list.css',
})
export class IncidentList {
  readonly heading = input.required<string>();
  readonly incidents = input.required<readonly Incident[]>();
  readonly proposals = input<readonly Proposal[]>([]);
  readonly stations = input<readonly Station[]>([]);

  private readonly language = inject(LanguageService);

  protected findProposal(incident: Incident): Proposal | undefined {
    return this.proposals().find(({ incidentId }) => incidentId === incident.id);
  }

  protected formatTime(reportedAt: string): string {
    return formatParisTime(new Date(reportedAt), this.language.current());
  }
}
