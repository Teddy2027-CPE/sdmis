import { Component, computed, input } from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';
import { VehicleAppearance, findVehicleStatusPresentation } from './vehicle-status';
import { formatVehicleName } from './vehicle-name';
import { VehicleTag } from './vehicle-tag';
import { Vehicle } from './vehicle.dto';

@Component({
  selector: 'app-vehicle-marker',
  imports: [TranslocoPipe, VehicleTag],
  templateUrl: './vehicle-marker.html',
  styleUrl: './vehicle-marker.css',
})
export class VehicleMarker {
  readonly vehicle = input.required<Vehicle>();
  readonly isStale = input(false);
  readonly isProposed = input(false);

  protected readonly name = computed(() => formatVehicleName(this.vehicle()));
  protected readonly status = computed(() => findVehicleStatusPresentation(this.vehicle().status));
  protected readonly appearance = computed<VehicleAppearance>(() => {
    if (this.isStale()) {
      return 'stale';
    }
    return this.isProposed() ? 'proposed' : (this.status()?.appearance ?? 'outlined');
  });
}
