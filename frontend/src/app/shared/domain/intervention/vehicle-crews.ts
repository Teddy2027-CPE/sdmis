import { Component, computed, input, output } from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';
import { Button } from '../../ui/button/button';
import { Notice } from '../../ui/notice/notice';
import { formatVehicleName } from '../vehicle/vehicle-name';
import { VehicleTag } from '../vehicle/vehicle-tag';
import type { VehicleCrew } from './vehicle-crew.dto';

function findStateKey(crew: VehicleCrew): string {
  if (crew.complete) {
    return crew.members.length < crew.minimumSize ? 'crew.reduced' : 'crew.complete';
  }
  if (crew.departed) {
    return 'crew.departedIncomplete';
  }
  return crew.pendingAlertCount ? 'crew.waiting' : 'crew.incomplete';
}

@Component({
  selector: 'app-vehicle-crews',
  imports: [Button, Notice, TranslocoPipe, VehicleTag],
  templateUrl: './vehicle-crews.html',
  styleUrl: './vehicle-crews.css',
})
export class VehicleCrews {
  readonly crews = input.required<readonly VehicleCrew[]>();
  readonly disabled = input(false);
  readonly alertsResent = output<VehicleCrew>();
  readonly reducedCrewAccepted = output<VehicleCrew>();

  protected readonly rows = computed(() =>
    this.crews().map((crew) => ({
      crew,
      vehicle: formatVehicleName(crew),
      stateKey: findStateKey(crew),
      names: crew.members.map(({ firstName, lastName }) => `${firstName} ${lastName}`).join(', '),
    })),
  );
}
