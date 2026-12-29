import { Component, computed, input } from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';
import { findVehicleStatusPresentation } from './vehicle-status';
import { formatVehicleName } from './vehicle-name';
import { Vehicle } from './vehicle.dto';

@Component({
  selector: 'app-vehicle-marker',
  imports: [TranslocoPipe],
  templateUrl: './vehicle-marker.html',
  styleUrl: './vehicle-marker.css',
})
export class VehicleMarker {
  readonly vehicle = input.required<Vehicle>();
  readonly isStale = input(false);

  protected readonly name = computed(() => formatVehicleName(this.vehicle()));
  protected readonly status = computed(() => findVehicleStatusPresentation(this.vehicle().status));
  protected readonly appearance = computed(() =>
    this.isStale() ? 'stale' : (this.status()?.appearance ?? 'outlined'),
  );
}
