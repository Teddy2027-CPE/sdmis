import { Component, input } from '@angular/core';
import { Icon } from '../../ui/icon/icon';
import { IconName } from '../../ui/icon/icons';

@Component({
  selector: 'app-position-pin',
  imports: [Icon],
  template: `
    <svg aria-hidden="true" width="44" height="54" viewBox="0 0 44 54">
      <path d="M22 52C22 52 40 34 40 20A18 18 0 0 0 4 20C4 34 22 52 22 52z" />
    </svg>
    <app-icon [name]="icon()" [size]="22" />
  `,
  styleUrl: './position-pin.css',
})
export class PositionPin {
  readonly icon = input.required<IconName>();
}
