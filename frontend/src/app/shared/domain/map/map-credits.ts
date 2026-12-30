import { Component, effect, input, signal } from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';
import type { MapCredit } from './map-surface';

/** Délai minimal demandé par OpenStreetMap avant de replier la mention des sources. */
const visibleDurationInMilliseconds = 5000;

@Component({
  selector: 'app-map-credits',
  imports: [TranslocoPipe],
  templateUrl: './map-credits.html',
  styleUrl: './map-credits.css',
})
export class MapCredits {
  readonly credits = input.required<readonly MapCredit[]>();

  protected readonly expanded = signal(true);

  constructor() {
    effect((onCleanup) => {
      this.credits();
      this.expanded.set(true);
      const timeout = setTimeout(() => this.expanded.set(false), visibleDurationInMilliseconds);
      onCleanup(() => clearTimeout(timeout));
    });
  }

  protected toggle(): void {
    this.expanded.update((expanded) => !expanded);
  }
}
