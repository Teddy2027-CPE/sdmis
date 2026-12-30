import { Component, computed, inject, input, model } from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';
import { LanguageService } from '../../../core/language/language.service';
import { formatDistance } from '../../number/distance';
import type { Station } from '../station/station.dto';
import { formatVehicleName } from '../vehicle/vehicle-name';
import { VehicleTag } from '../vehicle/vehicle-tag';
import type { AvailableVehicle } from './dispatch.dto';

@Component({
  selector: 'app-vehicle-picker',
  imports: [TranslocoPipe, VehicleTag],
  templateUrl: './vehicle-picker.html',
  styleUrl: './vehicle-picker.css',
})
export class VehiclePicker {
  readonly vehicles = input.required<readonly AvailableVehicle[]>();
  readonly stations = input.required<readonly Station[]>();
  readonly selectedIds = model.required<ReadonlySet<number>>();

  private readonly language = inject(LanguageService);

  protected readonly groups = computed(() => {
    const choices = this.vehicles().map((vehicle) => ({
      id: vehicle.vehicleId,
      compatible: vehicle.compatible,
      name: formatVehicleName(vehicle),
      stationName: this.stations().find(({ id }) => id === vehicle.stationId)?.name,
      distance: formatDistance(vehicle.distanceMeters, this.language.current()),
    }));
    return [
      {
        labelKey: 'dispatch.expectedVehicles',
        choices: choices.filter(({ compatible }) => compatible),
      },
      {
        labelKey: 'dispatch.otherVehicles',
        choices: choices.filter(({ compatible }) => !compatible),
      },
    ].filter((group) => group.choices.length > 0);
  });

  protected toggle(vehicleId: number): void {
    const selectedIds = new Set(this.selectedIds());
    if (!selectedIds.delete(vehicleId)) {
      selectedIds.add(vehicleId);
    }
    this.selectedIds.set(selectedIds);
  }
}
