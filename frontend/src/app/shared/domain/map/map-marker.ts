import {
  Component,
  ElementRef,
  effect,
  inject,
  input,
  signal,
  untracked,
  viewChild,
} from '@angular/core';
import { Coordinates } from '../geography/coordinates.dto';
import { CityMap } from './city-map';
import type { PlacedMarker } from './map-surface';

@Component({
  selector: 'app-map-marker',
  template: '<div #content class="content"><ng-content /></div>',
  styleUrl: './map-marker.css',
})
export class MapMarker {
  private readonly cityMap = inject(CityMap);
  private readonly content = viewChild.required<ElementRef<HTMLElement>>('content');
  private readonly placedMarker = signal<PlacedMarker | null>(null);

  readonly coordinates = input.required<Coordinates>();
  readonly priority = input(0);

  constructor() {
    effect((onCleanup) => {
      const placedMarker = this.cityMap.surface()?.addMarker({
        content: this.content().nativeElement,
        coordinates: untracked(this.coordinates),
        priority: this.priority(),
      });
      this.placedMarker.set(placedMarker ?? null);
      onCleanup(() => placedMarker?.remove());
    });
    effect(() => this.placedMarker()?.move(this.coordinates()));
  }
}
