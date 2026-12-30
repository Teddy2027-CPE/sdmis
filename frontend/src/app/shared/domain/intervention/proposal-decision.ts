import { Component, input, output } from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';
import { Button } from '../../ui/button/button';
import type { Proposal } from './proposal.dto';

@Component({
  selector: 'app-proposal-decision',
  imports: [Button, TranslocoPipe],
  templateUrl: './proposal-decision.html',
  styleUrl: './proposal-decision.css',
})
export class ProposalDecision {
  readonly proposal = input<Proposal>();
  readonly disabled = input(false);
  readonly validated = output<Proposal>();
  readonly choiceRequested = output();
}
