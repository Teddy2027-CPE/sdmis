import {
  Component,
  DestroyRef,
  ElementRef,
  afterNextRender,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';
import { LatLngTuple, Map as LeafletMap, map as createMap, tileLayer } from 'leaflet';
import { Icon } from '../../ui/icon/icon';

const cityCenter: LatLngTuple = [45.7605, 4.8605];
const initialZoom = 13;
const tileAddress = 'https://tile.openstreetmap.org/{z}/{x}/{y}.png';
const tileAttribution =
  '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>';

@Component({
  selector: 'app-city-map',
  imports: [Icon, TranslocoPipe],
  templateUrl: './city-map.html',
  styleUrl: './city-map.css',
})
export class CityMap {
  private readonly canvas = viewChild.required<ElementRef<HTMLElement>>('canvas');
  private readonly createdMap = signal<LeafletMap | null>(null);

  readonly map = this.createdMap.asReadonly();

  constructor() {
    afterNextRender(() => this.createMap());
    inject(DestroyRef).onDestroy(() => this.map()?.remove());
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
    map.setView(cityCenter, initialZoom);
    tileLayer(tileAddress, { attribution: tileAttribution, maxZoom: 19 }).addTo(map);
    this.createdMap.set(map);
  }
}
