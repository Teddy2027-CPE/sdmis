import { Component, computed, inject, input } from '@angular/core';
import { TranslocoPipe, TranslocoService } from '@jsverse/transloco';
import { LanguageService } from '../../../core/language/language.service';
import { formatDistance } from '../../number/distance';
import { describeRequiredVehicles } from '../incident/required-vehicles';
import { Station } from '../station/station.dto';
import { formatVehicleName } from '../vehicle/vehicle-name';
import { VehicleTag } from '../vehicle/vehicle-tag';
import { Proposal } from './proposal.dto';

@Component({
  selector: 'app-proposal-summary',
  imports: [TranslocoPipe, VehicleTag],
  templateUrl: './proposal-summary.html',
  styleUrl: './proposal-summary.css',
})
export class ProposalSummary {
  readonly proposal = input.required<Proposal>();
  readonly stations = input.required<readonly Station[]>();

  private readonly language = inject(LanguageService);
  private readonly transloco = inject(TranslocoService);

  protected readonly vehicles = computed(() =>
    this.proposal().vehicles.map((vehicle) => ({
      id: vehicle.vehicleId,
      name: formatVehicleName(vehicle),
      stationName: this.stations().find(({ id }) => id === vehicle.stationId)?.name,
      distance:
        vehicle.distanceMeters === null
          ? null
          : formatDistance(vehicle.distanceMeters, this.language.current()),
    })),
  );
  protected readonly missingVehicles = computed(() =>
    describeRequiredVehicles(this.proposal().missingVehicles, this.language.current(), (key) =>
      this.transloco.translate(key),
    ),
  );
}
