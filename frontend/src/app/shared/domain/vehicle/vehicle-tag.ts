import { Component, input } from '@angular/core';
import { VehicleAppearance } from './vehicle-status';

@Component({
  selector: 'app-vehicle-tag',
  template: '{{ name() }}',
  styleUrl: './vehicle-tag.css',
  host: { '[class]': 'appearance()' },
})
export class VehicleTag {
  readonly name = input.required<string>();
  readonly appearance = input.required<VehicleAppearance>();
}
