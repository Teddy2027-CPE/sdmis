import { Component, input, model } from '@angular/core';
import { Icon } from '../icon/icon';
import { IconName } from '../icon/icons';

export interface Choice {
  readonly value: string;
  readonly label: string;
  readonly icon?: IconName;
  readonly hint?: string;
  readonly tone?: 'low' | 'medium' | 'high';
}

let createdGroups = 0;

@Component({
  selector: 'app-choice-group',
  imports: [Icon],
  templateUrl: './choice-group.html',
  styleUrl: './choice-group.css',
})
export class ChoiceGroup {
  readonly legend = input.required<string>();
  readonly choices = input.required<readonly Choice[]>();
  readonly columns = input<2 | 3>(2);
  readonly error = input<string | null>(null);
  readonly selected = model<string | null>(null);

  protected readonly groupId = `choice-group-${++createdGroups}`;
}
