import { Component, computed, inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { TranslocoPipe } from '@jsverse/transloco';
import { LanguageService } from '../../core/language/language.service';
import { IncidentApi } from '../../shared/domain/incident/incident-api';
import { findIncidentIcon } from '../../shared/domain/incident/incident-appearance';
import { IncidentList } from '../../shared/domain/incident/incident-list';
import type { Position } from '../../shared/domain/incident/incident.dto';
import { CityMap } from '../../shared/domain/map/city-map';
import { Button } from '../../shared/ui/button/button';
import { Icon } from '../../shared/ui/icon/icon';
import { Notice } from '../../shared/ui/notice/notice';
import { Panel } from '../../shared/ui/panel/panel';
import { SplitLayout } from '../../shared/ui/split-layout/split-layout';
import { IncidentForm } from './incident-form';

@Component({
  selector: 'app-map-page',
  imports: [
    Button,
    CityMap,
    Icon,
    IncidentForm,
    IncidentList,
    Notice,
    Panel,
    SplitLayout,
    TranslocoPipe,
  ],
  templateUrl: './map-page.html',
})
export class MapPage {
  private readonly incidentApi = inject(IncidentApi);
  private readonly language = inject(LanguageService);

  protected readonly incidentTypes = rxResource({
    params: () => this.language.current(),
    stream: () => this.incidentApi.listReportableTypes(),
  });
  protected readonly openIncidents = rxResource({
    params: () => this.language.current(),
    stream: () => this.incidentApi.listOpenIncidents(),
  });
  protected readonly knownTypes = computed(() =>
    this.incidentTypes.hasValue() ? this.incidentTypes.value() : [],
  );
  protected readonly knownIncidents = computed(() =>
    this.openIncidents.hasValue() ? this.openIncidents.value() : [],
  );

  protected readonly reporting = signal(false);
  protected readonly justReported = signal(false);
  protected readonly position = signal<Position | null>(null);
  protected readonly typeCode = signal<string | null>(null);
  protected readonly pinIcon = computed(() =>
    findIncidentIcon(
      this.knownTypes().find(({ code }) => code === this.typeCode())?.icon ?? 'incident',
    ),
  );

  protected startReport(): void {
    this.position.set(null);
    this.typeCode.set(null);
    this.justReported.set(false);
    this.reporting.set(true);
  }

  protected stopReport(): void {
    this.position.set(null);
    this.reporting.set(false);
  }

  protected finishReport(): void {
    this.stopReport();
    this.justReported.set(true);
    this.openIncidents.reload();
  }
}
