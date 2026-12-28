import { Component, computed, input } from '@angular/core';
import { IconName, IconShape, icons } from './icons';

@Component({
  selector: 'app-icon',
  templateUrl: './icon.html',
  styleUrl: './icon.css',
})
export class Icon {
  readonly name = input.required<IconName>();
  readonly size = input(24);

  protected readonly shape = computed<IconShape>(() => icons[this.name()]);
}
