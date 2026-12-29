import {
  ApplicationRef,
  Binding,
  Component,
  ComponentRef,
  DestroyRef,
  ElementRef,
  EnvironmentInjector,
  Type,
  afterNextRender,
  createComponent,
  effect,
  inject,
  input,
  inputBinding,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';
import {
  LatLngTuple,
  Map as LeafletMap,
  Marker,
  MarkerOptions,
  map as createMap,
  divIcon,
  marker,
  tileLayer,
} from 'leaflet';
import { Icon } from '../../ui/icon/icon';
import { IconName } from '../../ui/icon/icons';
import type { Incident, Position } from '../incident/incident.dto';
import { IncidentMarker } from '../incident/incident-marker';
import { PositionPin } from './position-pin';

const cityCenter: LatLngTuple = [45.7605, 4.8605];
const initialZoom = 13;
const tileAddress = 'https://tile.openstreetmap.org/{z}/{x}/{y}.png';
const tileAttribution =
  '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>';
const coordinateDecimals = 6;

interface MarkerAppearance {
  readonly component: Type<unknown>;
  readonly bindings: Binding[];
  readonly size: [number, number];
  readonly anchor: [number, number];
  readonly options?: MarkerOptions;
}

@Component({
  selector: 'app-city-map',
  imports: [Icon, TranslocoPipe],
  templateUrl: './city-map.html',
  styleUrl: './city-map.css',
  host: { '[class.picking]': 'picking()' },
})
export class CityMap {
  readonly incidents = input<readonly Incident[]>([]);
  readonly picking = input(false);
  readonly pickedPosition = input<Position | null>(null);
  readonly pickedIcon = input<IconName>('incident');
  readonly positionPicked = output<Position>();

  private readonly canvas = viewChild.required<ElementRef<HTMLElement>>('canvas');
  private readonly applicationRef = inject(ApplicationRef);
  private readonly environmentInjector = inject(EnvironmentInjector);
  private readonly createdMap = signal<LeafletMap | null>(null);

  readonly map = this.createdMap.asReadonly();

  constructor() {
    afterNextRender(() => this.createMap());
    inject(DestroyRef).onDestroy(() => this.map()?.remove());
    effect((onCleanup) => {
      const map = this.map();
      if (map) {
        const removeMarkers = this.incidents().map((incident) => this.addIncident(map, incident));
        onCleanup(() => removeMarkers.forEach((removeMarker) => removeMarker()));
      }
    });
    effect((onCleanup) => {
      const map = this.map();
      const position = this.pickedPosition();
      if (map && position) {
        onCleanup(this.addPin(map, position));
      }
    });
  }

  protected recenter(): void {
    this.map()?.setView(cityCenter, initialZoom);
  }

  protected zoomIn(): void {
    this.map()?.zoomIn();
  }

  protected zoomOut(): void {
    this.map()?.zoomOut();
  }

  private createMap(): void {
    const map = createMap(this.canvas().nativeElement, { zoomControl: false });
    map.attributionControl.setPrefix(false);
    tileLayer(tileAddress, { attribution: tileAttribution, maxZoom: 19 }).addTo(map);
    map.setView(cityCenter, initialZoom);
    map.on('click', ({ latlng }) => {
      if (this.picking()) {
        const { lat, lng } = latlng.wrap();
        this.positionPicked.emit({
          lat: Number(lat.toFixed(coordinateDecimals)),
          lon: Number(lng.toFixed(coordinateDecimals)),
        });
      }
    });
    this.createdMap.set(map);
  }

  private addIncident(map: LeafletMap, incident: Incident): () => void {
    return this.addMarker(map, incident.position, {
      component: IncidentMarker,
      bindings: [
        inputBinding('icon', () => incident.type.icon),
        inputBinding('severity', () => incident.severity),
      ],
      size: [36, 36],
      anchor: [18, 18],
      options: { title: incident.type.label },
    });
  }

  private addPin(map: LeafletMap, position: Position): () => void {
    return this.addMarker(map, position, {
      component: PositionPin,
      bindings: [inputBinding('icon', this.pickedIcon)],
      size: [44, 54],
      anchor: [22, 52],
      options: { interactive: false, zIndexOffset: 1000 },
    });
  }

  private addMarker(
    map: LeafletMap,
    position: Position,
    { component, bindings, size, anchor, options }: MarkerAppearance,
  ): () => void {
    const content: ComponentRef<unknown> = createComponent(component, {
      environmentInjector: this.environmentInjector,
      bindings,
    });
    this.applicationRef.attachView(content.hostView);
    const mapMarker: Marker = marker([position.lat, position.lon], {
      keyboard: false,
      ...options,
      icon: divIcon({
        html: content.location.nativeElement,
        className: '',
        iconSize: size,
        iconAnchor: anchor,
      }),
    }).addTo(map);
    return () => {
      mapMarker.remove();
      content.destroy();
    };
  }
}
