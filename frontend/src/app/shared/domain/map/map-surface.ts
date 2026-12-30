import type { Coordinates } from '../geography/coordinates.dto';
import type { MapSource } from './map-sources';

export interface MarkerPlacement {
  readonly content: HTMLElement;
  readonly coordinates: Coordinates;
  /** Point du contenu, en pixels, posé sur les coordonnées. */
  readonly anchor?: readonly [number, number];
  readonly size?: readonly [number, number];
  readonly priority?: number;
  /** Le contenu réagit à la souris au lieu de la laisser passer à la carte. */
  readonly hoverable?: boolean;
}

export interface PlacedMarker {
  move(coordinates: Coordinates): void;
  remove(): void;
}

/** Ce que la carte à plat et la vue 3D savent faire toutes les deux. */
export interface MapSurface {
  readonly sources: readonly MapSource[];
  addMarker(placement: MarkerPlacement): PlacedMarker;
  recenter(): void;
  zoomIn(): void;
  zoomOut(): void;
  destroy(): void;
}

export type ClickListener = (coordinates: Coordinates) => void;
