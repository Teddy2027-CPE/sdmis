import { Component, input } from '@angular/core';
import { Icon } from '../icon/icon';
import { IconName } from '../icon/icons';

@Component({
  selector: 'app-value-field',
  imports: [Icon],
  templateUrl: './value-field.html',
  styleUrl: './value-field.css',
})
export class ValueField {
  readonly label = input.required<string>();
  readonly icon = input.required<IconName>();
  readonly value = input<string | null>(null);
  readonly placeholder = input.required<string>();
  readonly error = input<string | null>(null);
}
