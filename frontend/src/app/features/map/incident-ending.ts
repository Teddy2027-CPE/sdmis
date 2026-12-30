import { Injectable, inject, signal } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import { Observable, finalize } from 'rxjs';
import { Problem, readProblem } from '../../core/api/problem.dto';
import { IncidentApi } from '../../shared/domain/incident/incident-api';
import type { Incident } from '../../shared/domain/incident/incident.dto';

type Refusal = Pick<Problem, 'title' | 'detail'>;

@Injectable()
export class IncidentEnding {
  private readonly incidentApi = inject(IncidentApi);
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

  close(incident: Incident, note: string): void {
    this.run(this.incidentApi.close(incident, note), 'closure.done');
  }

  cancel(incident: Incident, reason: string): void {
    this.run(this.incidentApi.cancel(incident, reason), 'cancellation.done');
  }

  private run(request: Observable<null>, confirmationKey: string): void {
    if (this.sending()) {
      return;
    }
    this.lastRefusal.set(null);
    this.pendingRequest.set(true);
    request.pipe(finalize(() => this.pendingRequest.set(false))).subscribe({
      next: () => {
        this.openedIncidentId.set(null);
        this.lastConfirmation.set(confirmationKey);
      },
      error: (error: unknown) => {
        this.lastRefusal.set(readProblem(error) ?? this.unknownFailure());
      },
    });
  }

  private unknownFailure(): Refusal {
    return {
      title: this.transloco.translate('endingFailure.title'),
      detail: this.transloco.translate('endingFailure.description'),
    };
  }
}
