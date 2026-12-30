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
  computed,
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
import { ThemeService } from '../../../core/theme/theme.service';
import { Icon } from '../../ui/icon/icon';
import { IconName } from '../../ui/icon/icons';
import { Notice } from '../../ui/notice/notice';
import { Tooltip } from '../../ui/tooltip/tooltip';
import type { Coordinates } from '../geography/coordinates.dto';
import type { Incident, Position } from '../incident/incident.dto';
import { IncidentMarker } from '../incident/incident-marker';
import { CITY_SCENE_LOADER } from './city-scene-loader';
import { FlatMap } from './flat-map';
import { MapCredits } from './map-credits';
import type { MapSurface, MarkerPlacement } from './map-surface';
import { PositionPin } from './position-pin';

const coordinateDecimals = 6;

type MarkerAppearance = Omit<MarkerPlacement, 'content' | 'coordinates' | 'hoverable'> & {
  readonly component: Type<unknown>;
  readonly bindings: Binding[];
  readonly tooltip?: string;
};

@Component({
  selector: 'app-city-map',
  imports: [Icon, MapCredits, Notice, Tooltip, TranslocoPipe],
  templateUrl: './city-map.html',
  styleUrl: './city-map.css',
  host: {
    '[class.picking]': 'picking()',
    '[class.scene-loading]': 'isSceneLoading()',
    '[class.three-dimensional]': 'isThreeDimensional()',
  },
})
export class CityMap {
  readonly incidents = input<readonly Incident[]>([]);
  readonly picking = input(false);
  readonly pickedPosition = input<Position | null>(null);
  readonly pickedIcon = input<IconName>('incident');
  readonly positionPicked = output<Position>();

  private readonly flatCanvas = viewChild.required<ElementRef<HTMLElement>>('flatCanvas');
  private readonly sceneCanvas = viewChild.required<ElementRef<HTMLElement>>('sceneCanvas');
  private readonly credits = viewChild(MapCredits);
  private readonly applicationRef = inject(ApplicationRef);
  private readonly environmentInjector = inject(EnvironmentInjector);
  private readonly loadScene = inject(CITY_SCENE_LOADER);

  private readonly theme = inject(ThemeService).current;
  private readonly flatMap = signal<FlatMap | null>(null);
  private readonly scene = signal<MapSurface | null>(null);
  private readonly sceneLoading = signal<AbortController | null>(null);

  readonly surface = computed(() => this.scene() ?? this.flatMap());
  protected readonly isThreeDimensional = computed(() => this.scene() !== null);
  protected readonly isSceneLoading = computed(() => this.sceneLoading() !== null);
  protected readonly hasSceneFailed = signal(false);
  protected readonly viewActionKey = computed(() => {
    if (this.isSceneLoading()) {
      return 'map.cancelScene';
    }
    return this.isThreeDimensional() ? 'map.showFlat' : 'map.showScene';
  });

  constructor() {
    afterNextRender(() =>
      this.flatMap.set(
        new FlatMap(this.flatCanvas().nativeElement, (coordinates) => this.pick(coordinates)),
      ),
    );
    effect(() => void this.flatMap()?.showTheme(this.theme()));
    effect((onCleanup) => {
      const surface = this.surface();
      if (surface) {
        const removeMarkers = this.incidents().map((incident) =>
          this.addIncident(surface, incident),
        );
        onCleanup(() => removeMarkers.forEach((removeMarker) => removeMarker()));
      }
    });
    effect((onCleanup) => {
      const surface = this.surface();
      const position = this.pickedPosition();
      if (surface && position) {
        onCleanup(this.addPin(surface, position));
      }
    });
    inject(DestroyRef).onDestroy(() => {
      this.sceneLoading()?.abort();
      this.scene()?.destroy();
      this.flatMap()?.destroy();
    });
  }

  protected hideCredits(): void {
    this.credits()?.dismiss();
  }

  protected async toggleScene(): Promise<void> {
    if (this.isSceneLoading() || this.isThreeDimensional()) {
      this.closeScene();
    } else {
      await this.openScene();
    }
  }

  private async openScene(): Promise<void> {
    const loading = new AbortController();
    this.sceneLoading.set(loading);
    this.hasSceneFailed.set(false);
    try {
      const scene = await this.loadScene(this.sceneCanvas().nativeElement, {
        focus: this.pickedPosition() ?? this.findLatestIncident()?.position ?? null,
        signal: loading.signal,
        onClick: (coordinates) => this.pick(coordinates),
      });
      if (loading.signal.aborted) {
        scene.destroy();
        return;
      }
      this.scene.set(scene);
    } catch {
      this.hasSceneFailed.set(!loading.signal.aborted);
    }
    if (this.sceneLoading() === loading) {
      this.sceneLoading.set(null);
    }
  }

  private closeScene(): void {
    this.sceneLoading()?.abort();
    this.sceneLoading.set(null);
    const scene = this.scene();
    this.scene.set(null);
    scene?.destroy();
  }

  private findLatestIncident(): Incident | undefined {
    const [first, ...others] = this.incidents();
    return others.reduce(
      (latest, incident) => (latest && latest.reportedAt > incident.reportedAt ? latest : incident),
      first,
    );
  }

  private pick({ lat, lon }: Coordinates): void {
    if (this.picking()) {
      this.positionPicked.emit({
        lat: Number(lat.toFixed(coordinateDecimals)),
        lon: Number(lon.toFixed(coordinateDecimals)),
      });
    }
  }

  private addIncident(surface: MapSurface, incident: Incident): () => void {
    return this.addMarker(surface, incident.position, {
      component: IncidentMarker,
      bindings: [
        inputBinding('icon', () => incident.type.icon),
        inputBinding('severity', () => incident.severity),
      ],
      size: [36, 36],
      anchor: [18, 18],
      tooltip: incident.type.label,
    });
  }

  private addPin(surface: MapSurface, position: Position): () => void {
    return this.addMarker(surface, position, {
      component: PositionPin,
      bindings: [inputBinding('icon', this.pickedIcon)],
      size: [44, 54],
      anchor: [22, 52],
      priority: 1000,
    });
  }

  private addMarker(
    surface: MapSurface,
    coordinates: Position,
    { component, bindings, tooltip, ...placement }: MarkerAppearance,
  ): () => void {
    const content: ComponentRef<unknown> = createComponent(component, {
      environmentInjector: this.environmentInjector,
      bindings,
      directives: tooltip
        ? [{ type: Tooltip, bindings: [inputBinding('appTooltip', () => tooltip)] }]
        : [],
    });
    this.applicationRef.attachView(content.hostView);
    const placedMarker = surface.addMarker({
      ...placement,
      hoverable: tooltip !== undefined,
      coordinates,
      content: content.location.nativeElement as HTMLElement,
    });
    return () => {
      placedMarker.remove();
      content.destroy();
    };
  }
}
