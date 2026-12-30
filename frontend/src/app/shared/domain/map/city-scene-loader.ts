import { InjectionToken } from '@angular/core';
import type { Coordinates } from '../geography/coordinates.dto';
import type { ClickListener, MapSurface } from './map-surface';

export interface SceneOptions {
  readonly focus: Coordinates | null;
  readonly signal: AbortSignal;
  readonly onClick: ClickListener;
}

export type SceneLoader = (container: HTMLElement, options: SceneOptions) => Promise<MapSurface>;

/** Le moteur 3D est lourd : il n'est téléchargé qu'à la première ouverture de la vue 3D. */
export const CITY_SCENE_LOADER = new InjectionToken<SceneLoader>('CITY_SCENE_LOADER', {
  providedIn: 'root',
  factory: () => async (container, options) => {
    const { CityScene } = await import('./city-scene');
    return CityScene.open(container, options);
  },
});
