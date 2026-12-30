import { Injectable, inject, signal } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import { Observable, finalize } from 'rxjs';
import { Problem, readProblem } from '../../core/api/problem.dto';
import type { Incident } from '../../shared/domain/incident/incident.dto';
import { DispatchApi } from '../../shared/domain/intervention/dispatch-api';
import type { Proposal } from '../../shared/domain/intervention/proposal.dto';
import { VehicleCrewApi } from '../../shared/domain/intervention/vehicle-crew-api';
import type { VehicleCrew } from '../../shared/domain/intervention/vehicle-crew.dto';

type Refusal = Pick<Problem, 'title' | 'detail'> & Partial<Pick<Problem, 'code'>>;

@Injectable()
export class VehicleDispatch {
  private readonly dispatchApi = inject(DispatchApi);
  private readonly vehicleCrewApi = inject(VehicleCrewApi);
  private readonly transloco = inject(TranslocoService);
  private readonly openedIncidentId = signal<number | null>(null);
  private readonly pendingRequest = signal(false);
  private readonly lastRefusal = signal<Refusal | null>(null);
  private readonly lastConfirmation = signal<string | null>(null);

  readonly incidentId = this.openedIncidentId.asReadonly();
  readonly sending = this.pendingRequest.asReadonly();
  readonly refusal = this.lastRefusal.asReadonly();
  readonly confirmationKey = this.lastConfirmation.asReadonly();

  open(incident: Incident): void {
    this.clear();
    this.openedIncidentId.set(incident.id);
  }

  clear(): void {
    this.openedIncidentId.set(null);
    this.lastRefusal.set(null);
    this.lastConfirmation.set(null);
  }

  send(incident: Incident, proposal: Proposal | undefined, vehicleIds: number[]): void {
    this.run(
      proposal
        ? this.dispatchApi.validate(proposal, vehicleIds)
        : this.dispatchApi.dispatchManually(incident, vehicleIds),
      'dispatch.done',
    );
  }

  reject(proposal: Proposal): void {
    this.run(this.dispatchApi.reject(proposal), 'dispatch.rejected');
  }

  resendAlerts(crew: VehicleCrew): void {
    this.run(this.vehicleCrewApi.resendAlerts(crew), 'crew.alertsResent');
  }

  acceptReducedCrew(crew: VehicleCrew): void {
    this.run(this.vehicleCrewApi.acceptReducedCrew(crew), 'crew.reducedAccepted');
  }

  private run(request: Observable<null>, confirmationKey: string): void {
    if (this.sending()) {
      return;
    }
    this.lastRefusal.set(null);
    this.lastConfirmation.set(null);
    this.pendingRequest.set(true);
    request.pipe(finalize(() => this.pendingRequest.set(false))).subscribe({
      next: () => {
        this.openedIncidentId.set(null);
        this.lastConfirmation.set(confirmationKey);
      },
      error: (error: unknown) => {
        const refusal = readProblem(error) ?? this.unknownFailure();
        this.lastRefusal.set(refusal);
        if (refusal.code !== 'VEHICLES_UNAVAILABLE') {
          this.openedIncidentId.set(null);
        }
      },
    });
  }

  private unknownFailure(): Refusal {
    return {
      title: this.transloco.translate('dispatch.failure.title'),
      detail: this.transloco.translate('dispatch.failure.description'),
    };
  }
}
