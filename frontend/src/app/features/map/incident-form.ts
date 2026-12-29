import { Component, computed, inject, input, model, output, signal } from '@angular/core';
import { TranslocoPipe, TranslocoService } from '@jsverse/transloco';
import { finalize } from 'rxjs';
import { Problem, readProblem } from '../../core/api/problem.dto';
import { LanguageService } from '../../core/language/language.service';
import { IncidentApi } from '../../shared/domain/incident/incident-api';
import {
  findIncidentIcon,
  findSeverityTone,
} from '../../shared/domain/incident/incident-appearance';
import type {
  Incident,
  Position,
  ReportableIncidentType,
} from '../../shared/domain/incident/incident.dto';
import { describeRequiredVehicles } from '../../shared/domain/incident/required-vehicles';
import { Button } from '../../shared/ui/button/button';
import { Choice, ChoiceGroup } from '../../shared/ui/choice-group/choice-group';
import { FormLayout } from '../../shared/ui/form-layout/form-layout';
import { Notice } from '../../shared/ui/notice/notice';
import { TextArea } from '../../shared/ui/text-area/text-area';
import { ValueField } from '../../shared/ui/value-field/value-field';

const severities = [1, 2, 3];
const maxDescriptionLength = 2000;

@Component({
  selector: 'app-incident-form',
  imports: [Button, ChoiceGroup, FormLayout, Notice, TextArea, TranslocoPipe, ValueField],
  templateUrl: './incident-form.html',
})
export class IncidentForm {
  readonly incidentTypes = input.required<readonly ReportableIncidentType[]>();
  readonly position = input.required<Position | null>();
  readonly typeCode = model<string | null>(null);
  readonly reported = output<Incident>();
  readonly cancelled = output();

  private readonly incidentApi = inject(IncidentApi);
  private readonly language = inject(LanguageService);
  private readonly transloco = inject(TranslocoService);

  protected readonly maxDescriptionLength = maxDescriptionLength;
  protected readonly severity = signal<string | null>(null);
  protected readonly description = signal('');
  protected readonly submitted = signal(false);
  protected readonly sending = signal(false);
  protected readonly failure = signal<Pick<Problem, 'title' | 'detail'> | null>(null);

  protected readonly positionText = computed(() => {
    const position = this.position();
    return position && `${position.lat.toFixed(5)}, ${position.lon.toFixed(5)}`;
  });

  protected readonly typeChoices = computed<Choice[]>(() =>
    this.incidentTypes().map(({ code, label, icon }) => ({
      value: code,
      label,
      icon: findIncidentIcon(icon),
    })),
  );

  protected readonly severityChoices = computed<Choice[]>(() => {
    const language = this.language.current();
    const type = this.incidentTypes().find(({ code }) => code === this.typeCode());
    return severities.map((severity) => ({
      value: String(severity),
      label: this.transloco.translate(`severity.${severity}`),
      tone: findSeverityTone(severity),
      hint: describeRequiredVehicles(
        type?.requiredVehicles.filter((required) => required.severity === severity) ?? [],
        language,
        (key) => this.transloco.translate(key),
      ),
    }));
  });

  protected submit(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    const position = this.position();
    const typeCode = this.typeCode();
    const severity = this.severity();
    if (!position || !typeCode || !severity || this.sending()) {
      return;
    }
    const description = this.description().trim();
    this.failure.set(null);
    this.sending.set(true);
    this.incidentApi
      .report({
        typeCode,
        severity: Number(severity),
        position,
        ...(description && { description }),
      })
      .pipe(finalize(() => this.sending.set(false)))
      .subscribe({
        next: (incident) => this.reported.emit(incident),
        error: (error: unknown) => this.failure.set(readProblem(error) ?? this.unknownFailure()),
      });
  }

  private unknownFailure(): Pick<Problem, 'title' | 'detail'> {
    return {
      title: this.transloco.translate('incidentForm.failure.title'),
      detail: this.transloco.translate('incidentForm.failure.description'),
    };
  }
}
