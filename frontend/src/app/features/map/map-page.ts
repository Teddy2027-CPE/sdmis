import { NgTemplateOutlet } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { TranslocoPipe } from '@jsverse/transloco';
import { map, timer } from 'rxjs';
import { LanguageService } from '../../core/language/language.service';
import { RealtimeService } from '../../core/realtime/realtime.service';
import { formatParisTime } from '../../shared/date/paris-time';
import { IncidentApi } from '../../shared/domain/incident/incident-api';
import { findIncidentIcon } from '../../shared/domain/incident/incident-appearance';
import { IncidentFeed } from '../../shared/domain/incident/incident-feed';
import { IncidentList } from '../../shared/domain/incident/incident-list';
import type { Incident, Position } from '../../shared/domain/incident/incident.dto';
import { isAwaitingDispatch } from '../../shared/domain/incident/incident-status';
import { DispatchedInterventionFeed } from '../../shared/domain/intervention/dispatched-intervention-feed';
import type { Proposal } from '../../shared/domain/intervention/proposal.dto';
import { ProposalFeed } from '../../shared/domain/intervention/proposal-feed';
import { VehicleCrewApi } from '../../shared/domain/intervention/vehicle-crew-api';
import { VehicleOrderFeed } from '../../shared/domain/intervention/vehicle-order-feed';
import { CityMap } from '../../shared/domain/map/city-map';
import { MapMarker } from '../../shared/domain/map/map-marker';
import { StationMarker } from '../../shared/domain/station/station-marker';
import { StationStore } from '../../shared/domain/station/station-store';
import { VehicleMarker } from '../../shared/domain/vehicle/vehicle-marker';
import { VehicleStore } from '../../shared/domain/vehicle/vehicle-store';
import { Banner } from '../../shared/ui/banner/banner';
import { Button } from '../../shared/ui/button/button';
import { Icon } from '../../shared/ui/icon/icon';
import { Notice } from '../../shared/ui/notice/notice';
import { Panel } from '../../shared/ui/panel/panel';
import { SplitLayout } from '../../shared/ui/split-layout/split-layout';
import { Table } from '../../shared/ui/table/table';
import { DispatchForm } from './dispatch-form';
import { IncidentEnding } from './incident-ending';
import { IncidentEndingForm } from './incident-ending-form';
import { IncidentFollowUp } from './incident-follow-up';
import { IncidentForm } from './incident-form';
import { VehicleDispatch } from './vehicle-dispatch';
import { describeStations, describeVehiclesOutsideStations } from './map-situation';

const refreshIntervalInMilliseconds = 5000;

@Component({
  selector: 'app-map-page',
  imports: [
    Banner,
    Button,
    CityMap,
    DispatchForm,
    Icon,
    IncidentEndingForm,
    IncidentFollowUp,
    IncidentForm,
    IncidentList,
    MapMarker,
    NgTemplateOutlet,
    Notice,
    Panel,
    SplitLayout,
    StationMarker,
    Table,
    TranslocoPipe,
    VehicleMarker,
  ],
  providers: [IncidentEnding, StationStore, VehicleDispatch, VehicleStore],
  templateUrl: './map-page.html',
})
export class MapPage {
  private readonly stationStore = inject(StationStore);
  private readonly vehicleStore = inject(VehicleStore);
  private readonly realtime = inject(RealtimeService);
  private readonly now = toSignal(
    timer(0, refreshIntervalInMilliseconds).pipe(map(() => new Date())),
    { initialValue: new Date() },
  );
  private readonly incidentApi = inject(IncidentApi);
  private readonly incidentFeed = inject(IncidentFeed);
  private readonly language = inject(LanguageService);

  protected readonly incidentTypes = rxResource({
    params: () => this.language.current(),
    stream: () => this.incidentApi.listReportableTypes(),
  });
  protected readonly openIncidents = rxResource({
    params: () => this.language.current(),
    stream: () => this.incidentFeed.watchOpenIncidents(),
  });
  protected readonly knownTypes = computed(() =>
    this.incidentTypes.hasValue() ? this.incidentTypes.value() : [],
  );
  protected readonly knownIncidents = computed(() =>
    this.openIncidents.hasValue() ? this.openIncidents.value() : [],
  );

  protected readonly reporting = signal(false);
  protected readonly justReported = signal(false);
  protected readonly dispatch = inject(VehicleDispatch);
  protected readonly dispatchedIncident = computed(() =>
    this.knownIncidents().find(
      (incident) =>
        incident.id === this.dispatch.incidentId() &&
        (isAwaitingDispatch(incident) || this.dispatch.sending()),
    ),
  );
  protected readonly ending = inject(IncidentEnding);
  protected readonly openedIncident = computed(() =>
    this.knownIncidents().find(({ id }) => id === this.ending.incidentId()),
  );
  protected readonly isAwaitingDispatch = isAwaitingDispatch;
  protected readonly position = signal<Position | null>(null);
  protected readonly typeCode = signal<string | null>(null);
  protected readonly pinIcon = computed(() =>
    findIncidentIcon(
      this.knownTypes().find(({ code }) => code === this.typeCode())?.icon ?? 'incident',
    ),
  );

  protected readonly knownVehicles = this.vehicleStore.vehicles;
  protected readonly knownStations = this.stationStore.stations;
  protected readonly proposals = toSignal(inject(ProposalFeed).watchProposals(), {
    initialValue: [],
  });
  protected readonly interventions = toSignal(
    inject(DispatchedInterventionFeed).watchDispatchedInterventions(),
    { initialValue: [] },
  );
  protected readonly unansweredOrders = toSignal(inject(VehicleOrderFeed).watchUnansweredOrders(), {
    initialValue: [],
  });
  protected readonly crews = toSignal(inject(VehicleCrewApi).watchCrews(), { initialValue: [] });
  protected readonly proposedVehicleIds = computed(
    () =>
      new Set(
        this.proposals().flatMap(({ vehicles }) => vehicles.map(({ vehicleId }) => vehicleId)),
      ),
  );

  protected readonly isInterrupted = this.realtime.isInterrupted;
  protected readonly interruptionTime = computed(() => {
    const interruptedSince = this.realtime.interruptedSince();
    return interruptedSince && formatParisTime(interruptedSince, this.language.current());
  });
  protected readonly stations = computed(() =>
    describeStations(this.stationStore.stations(), this.vehicleStore.vehicles()),
  );
  protected readonly vehicles = computed(() =>
    describeVehiclesOutsideStations(
      this.stationStore.stations(),
      this.vehicleStore.vehicles(),
      this.now(),
    ),
  );
  protected readonly availableVehicles = computed(() => ({
    count: this.vehicleStore.vehicles().filter(({ status }) => status === 'AVAILABLE').length,
    total: this.vehicleStore.vehicles().length,
  }));

  protected startReport(): void {
    this.position.set(null);
    this.typeCode.set(null);
    this.justReported.set(false);
    this.dispatch.clear();
    this.ending.clear();
    this.reporting.set(true);
  }

  protected openIncident(incident: Incident): void {
    this.justReported.set(false);
    this.dispatch.clear();
    this.ending.open(incident);
  }

  protected chooseVehicles(incident: Incident): void {
    this.justReported.set(false);
    this.ending.clear();
    this.dispatch.open(incident);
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

  protected findProposal(incident: Incident): Proposal | undefined {
    return this.proposals().find(({ incidentId }) => incidentId === incident.id);
  }

  protected validate(proposal: Proposal): void {
    const incident = this.knownIncidents().find(({ id }) => id === proposal.incidentId);
    if (incident) {
      this.justReported.set(false);
      this.ending.clear();
      this.dispatch.send(
        incident,
        proposal,
        proposal.vehicles.map(({ vehicleId }) => vehicleId),
      );
    }
  }
}
