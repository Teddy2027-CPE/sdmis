import { Component, computed, inject, input } from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';
import { LanguageService } from '../../../core/language/language.service';
import { formatParisTime } from '../../date/paris-time';
import { formatVehicleName } from '../vehicle/vehicle-name';
import { VehicleTag } from '../vehicle/vehicle-tag';
import { describeAssignmentStatus } from './assignment-status';
import type { AssignedVehicle } from './dispatched-intervention.dto';

@Component({
  selector: 'app-vehicle-progress',
  imports: [TranslocoPipe, VehicleTag],
  templateUrl: './vehicle-progress.html',
  styleUrl: './vehicle-progress.css',
})
export class VehicleProgress {
  readonly vehicles = input.required<readonly AssignedVehicle[]>();
  readonly detailed = input(false);

  private readonly language = inject(LanguageService);

  protected readonly progress = computed(() =>
    this.vehicles().map((vehicle) => ({
      id: vehicle.vehicleId,
      name: formatVehicleName(vehicle),
      status: describeAssignmentStatus(vehicle.status),
      steps: this.detailed() ? this.describeSteps(vehicle) : [],
    })),
  );

  private describeSteps(vehicle: AssignedVehicle): { labelKey: string; time: string }[] {
    const steps = [
      { labelKey: 'vehicleStep.departed', date: vehicle.departedAt },
      { labelKey: 'vehicleStep.arrived', date: vehicle.arrivedAt },
      { labelKey: 'vehicleStep.workCompleted', date: vehicle.workCompletedAt },
      { labelKey: 'vehicleStep.returned', date: vehicle.returnedAt },
    ];
    return steps.flatMap(({ labelKey, date }) =>
      date ? [{ labelKey, time: formatParisTime(date, this.language.current()) }] : [],
    );
  }
}
