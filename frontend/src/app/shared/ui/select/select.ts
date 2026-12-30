import { CdkMenuTrigger } from '@angular/cdk/menu';
import { Component, computed, input, model } from '@angular/core';
import { Icon } from '../icon/icon';
import { Menu, MenuChoice, MenuGroup } from '../menu/menu';

export interface SelectOption {
  readonly value: string;
  readonly label: string;
}

let createdSelects = 0;

/** Remplace la balise `select`, que chaque navigateur affiche à son propre style. */
@Component({
  selector: 'app-select',
  imports: [CdkMenuTrigger, Icon, Menu, MenuChoice, MenuGroup],
  templateUrl: './select.html',
  styleUrl: './select.css',
})
export class Select {
  readonly label = input.required<string>();
  readonly options = input.required<readonly SelectOption[]>();
  readonly placeholder = input('');
  readonly error = input<string | null>(null);
  readonly selected = model<string | null>(null);

  protected readonly selectId = `select-${++createdSelects}`;
  protected readonly selectedLabel = computed(
    () => this.options().find((option) => option.value === this.selected())?.label,
  );
}
