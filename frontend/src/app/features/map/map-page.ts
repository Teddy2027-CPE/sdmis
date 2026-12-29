import { Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { TranslocoPipe } from '@jsverse/transloco';
import { map, timer } from 'rxjs';
import { LanguageService } from '../../core/language/language.service';
import { RealtimeService } from '../../core/realtime/realtime.service';
import { formatParisTime } from '../../shared/date/paris-time';
import { CityMap } from '../../shared/domain/map/city-map';
import { MapMarker } from '../../shared/domain/map/map-marker';
import { StationMarker } from '../../shared/domain/station/station-marker';
import { StationStore } from '../../shared/domain/station/station-store';
import { VehicleMarker } from '../../shared/domain/vehicle/vehicle-marker';
import { VehicleStore } from '../../shared/domain/vehicle/vehicle-store';
import { Banner } from '../../shared/ui/banner/banner';
import { Panel } from '../../shared/ui/panel/panel';
import { SplitLayout } from '../../shared/ui/split-layout/split-layout';
import { Table } from '../../shared/ui/table/table';
import { describeStations, describeVehiclesOutsideStations } from './map-situation';

const refreshIntervalInMilliseconds = 5000;

@Component({
  selector: 'app-map-page',
  imports: [
    Banner,
    CityMap,
    MapMarker,
    Panel,
    SplitLayout,
    StationMarker,
    Table,
    TranslocoPipe,
    VehicleMarker,
  ],
  providers: [StationStore, VehicleStore],
  templateUrl: './map-page.html',
})
export class MapPage {
  private readonly stationStore = inject(StationStore);
  private readonly vehicleStore = inject(VehicleStore);
  private readonly language = inject(LanguageService);
  private readonly realtime = inject(RealtimeService);
  private readonly now = toSignal(
    timer(0, refreshIntervalInMilliseconds).pipe(map(() => new Date())),
    { initialValue: new Date() },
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
}
