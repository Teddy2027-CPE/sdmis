import {
  Component,
  DestroyRef,
  ElementRef,
  afterNextRender,
  inject,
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
  private map?: LeafletMap;

  constructor() {
    afterNextRender(() => this.createMap());
    inject(DestroyRef).onDestroy(() => this.map?.remove());
  }

  protected recenter(): void {
    this.map?.setView(cityCenter, initialZoom);
  }

  protected zoomIn(): void {
    this.map?.zoomIn();
  }

  protected zoomOut(): void {
    this.map?.zoomOut();
  }

  private createMap(): void {
    this.map = createMap(this.canvas().nativeElement, { zoomControl: false });
    this.map.attributionControl.setPrefix(false);
    tileLayer(tileAddress, { attribution: tileAttribution, maxZoom: 19 }).addTo(this.map);
    this.recenter();
  }
}
