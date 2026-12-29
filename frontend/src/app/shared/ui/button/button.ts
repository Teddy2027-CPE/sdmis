import { Component, input } from '@angular/core';

@Component({
  selector: 'button[appButton], a[appButton]',
  template: '<ng-content />',
  styleUrl: './button.css',
  host: { '[class]': 'variant()' },
})
export class Button {
  readonly variant = input<'primary' | 'secondary' | 'alert'>('primary');
}
