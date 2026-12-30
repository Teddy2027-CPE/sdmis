import { Component, Injectable, effect, inject, input, signal } from '@angular/core';
import { TranslocoPipe } from '@jsverse/transloco';
import type { MapSource } from './map-sources';

/** Durée minimale demandée par OpenStreetMap avant de masquer la mention sans action de l'utilisateur. */
const visibleDurationInMilliseconds = 5000;

@Injectable({ providedIn: 'root' })
class CreditedSources {
  readonly alreadyShown = new Set<readonly MapSource[]>();
}

/** Cite les sources une seule fois par ouverture de l'application. Elles restent dans les mentions légales. */
@Component({
  selector: 'app-map-credits',
  imports: [TranslocoPipe],
  template: `
    @if (visible()) {
      <ul>
        @for (source of sources(); track source.labelKey) {
          <li>
            <a [href]="source.address" target="_blank" rel="noopener">{{
              source.labelKey | transloco
            }}</a>
          </li>
        }
      </ul>
    }
  `,
  styleUrl: './map-credits.css',
})
export class MapCredits {
  readonly sources = input.required<readonly MapSource[]>();

  private readonly creditedSources = inject(CreditedSources);
  protected readonly visible = signal(false);

  constructor() {
    effect((onCleanup) => {
      if (this.creditedSources.alreadyShown.has(this.sources())) {
        this.visible.set(false);
        return;
      }
      this.visible.set(true);
      const timeout = setTimeout(() => this.dismiss(), visibleDurationInMilliseconds);
      onCleanup(() => clearTimeout(timeout));
    });
  }

  dismiss(): void {
    this.creditedSources.alreadyShown.add(this.sources());
    this.visible.set(false);
  }
}
