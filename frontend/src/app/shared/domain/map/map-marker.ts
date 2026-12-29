import { Component, DestroyRef, ElementRef, effect, inject, input, viewChild } from '@angular/core';
import { Marker, divIcon } from 'leaflet';
import { Coordinates } from '../geography/coordinates.dto';
import { CityMap } from './city-map';

@Component({
  selector: 'app-map-marker',
  template: '<div #content class="content"><ng-content /></div>',
  styleUrl: './map-marker.css',
})
export class MapMarker {
  private readonly cityMap = inject(CityMap);
  private readonly content = viewChild.required<ElementRef<HTMLElement>>('content');
  private marker?: Marker;

  readonly coordinates = input.required<Coordinates>();
  readonly priority = input(0);

  constructor() {
    effect(() => this.place());
    inject(DestroyRef).onDestroy(() => this.marker?.remove());
  }

  private place(): void {
    const map = this.cityMap.map();
    const { lat, lon } = this.coordinates();
    if (!map) {
      return;
    }
    this.marker ??= new Marker([lat, lon], {
      icon: divIcon({ html: this.content().nativeElement, className: '', iconSize: [0, 0] }),
      interactive: false,
      keyboard: false,
    }).addTo(map);
    this.marker.setLatLng([lat, lon]).setZIndexOffset(this.priority());
  }
}
