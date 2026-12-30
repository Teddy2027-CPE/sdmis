import type { Coordinates } from '../geography/coordinates.dto';

export interface MarkerPlacement {
  readonly content: HTMLElement;
  readonly coordinates: Coordinates;
  /** Point du contenu, en pixels, posé sur les coordonnées. */
  readonly anchor?: readonly [number, number];
  readonly size?: readonly [number, number];
  readonly priority?: number;
  readonly title?: string;
}

export interface PlacedMarker {
  move(coordinates: Coordinates): void;
  remove(): void;
}

export interface MapCredit {
  readonly labelKey: string;
  readonly address: string;
}

/** Ce que la carte à plat et la vue 3D savent faire toutes les deux. */
export interface MapSurface {
  readonly credits: readonly MapCredit[];
  addMarker(placement: MarkerPlacement): PlacedMarker;
  recenter(): void;
  zoomIn(): void;
  zoomOut(): void;
  destroy(): void;
}

export type ClickListener = (coordinates: Coordinates) => void;
