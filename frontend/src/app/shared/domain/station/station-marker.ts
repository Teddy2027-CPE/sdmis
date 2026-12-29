import { Component, input } from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';

@Component({
  selector: 'app-station-marker',
  imports: [TranslocoPipe],
  templateUrl: './station-marker.html',
  styleUrl: './station-marker.css',
})
export class StationMarker {
  readonly name = input.required<string>();
  readonly availableVehicleCount = input.required<number>();
}
