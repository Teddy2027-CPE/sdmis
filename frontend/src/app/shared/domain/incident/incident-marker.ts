import { Component, computed, input } from '@angular/core';
import { Icon } from '../../ui/icon/icon';
import { findIncidentIcon, findSeverityTone } from './incident-appearance';

@Component({
  selector: 'app-incident-marker',
  imports: [Icon],
  template: '<app-icon [name]="iconName()" [size]="18" />',
  styleUrl: './incident-marker.css',
  host: { '[class]': 'tone()', 'aria-hidden': 'true' },
})
export class IncidentMarker {
  readonly icon = input.required<string>();
  readonly severity = input.required<number>();

  protected readonly iconName = computed(() => findIncidentIcon(this.icon()));
  protected readonly tone = computed(() => findSeverityTone(this.severity()));
}
