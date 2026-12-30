import {
  Component,
  computed,
  effect,
  inject,
  input,
  linkedSignal,
  output,
  untracked,
} from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { TranslocoPipe } from '@jsverse/transloco';
import type { Incident } from '../../shared/domain/incident/incident.dto';
import { DispatchApi } from '../../shared/domain/intervention/dispatch-api';
import type { Proposal } from '../../shared/domain/intervention/proposal.dto';
import { VehiclePicker } from '../../shared/domain/intervention/vehicle-picker';
import type { Station } from '../../shared/domain/station/station.dto';
import type { Vehicle } from '../../shared/domain/vehicle/vehicle.dto';
import { Button } from '../../shared/ui/button/button';
import { FormLayout } from '../../shared/ui/form-layout/form-layout';
import { Notice } from '../../shared/ui/notice/notice';

@Component({
  selector: 'app-dispatch-form',
  imports: [Button, FormLayout, Notice, TranslocoPipe, VehiclePicker],
  templateUrl: './dispatch-form.html',
})
export class DispatchForm {
  readonly incident = input.required<Incident>();
  readonly proposal = input<Proposal>();
  readonly stations = input.required<readonly Station[]>();
  readonly knownVehicles = input.required<readonly Vehicle[]>();
  readonly sending = input(false);
  readonly chosen = output<number[]>();
  readonly rejected = output<Proposal>();
  readonly cancelled = output();

  private readonly dispatchApi = inject(DispatchApi);
  private readonly incidentId = computed(() => this.incident().id);
  private readonly proposalId = computed(() => this.proposal()?.id);
  private readonly vehicleStatuses = computed(() =>
    this.knownVehicles()
      .map(({ id, status }) => `${id} ${status}`)
      .join(),
  );

  protected readonly availableVehicles = rxResource({
    params: () => this.incidentId(),
    stream: ({ params }) => this.dispatchApi.listAvailableVehicles(params),
  });
  protected readonly choices = computed(() =>
    this.availableVehicles.hasValue() ? this.availableVehicles.value() : [],
  );
  protected readonly selectedIds = linkedSignal<number | undefined, ReadonlySet<number>>({
    source: this.proposalId,
    computation: (_proposalId, previous) =>
      previous?.value.size
        ? previous.value
        : new Set(untracked(this.proposal)?.vehicles.map(({ vehicleId }) => vehicleId)),
  });
  protected readonly selectedVehicles = computed(() =>
    this.choices().filter(({ vehicleId }) => this.selectedIds().has(vehicleId)),
  );
  protected readonly includesUnexpectedVehicle = computed(() =>
    this.selectedVehicles().some(({ compatible }) => !compatible),
  );

  constructor() {
    effect(() => {
      this.vehicleStatuses();
      untracked(() => this.availableVehicles.reload());
    });
  }

  protected submit(event: Event): void {
    event.preventDefault();
    const vehicleIds = this.selectedVehicles().map(({ vehicleId }) => vehicleId);
    if (vehicleIds.length === 0 || this.sending()) {
      return;
    }
    this.chosen.emit(vehicleIds);
  }
}
