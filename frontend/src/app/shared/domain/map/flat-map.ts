import { LatLngTuple, Layer, Map as LeafletMap, divIcon, map as createMap, marker } from 'leaflet';
import type { Theme } from '../../../core/theme/theme';
import type { Coordinates } from '../geography/coordinates.dto';
import { createFlatBackground } from './flat-background';
import { flatMapSources } from './map-sources';
import type { ClickListener, MapSurface, MarkerPlacement, PlacedMarker } from './map-surface';

const cityCenter: LatLngTuple = [45.7605, 4.8605];
const initialZoom = 13;

export class FlatMap implements MapSurface {
  readonly sources = flatMapSources;

  private readonly map: LeafletMap;
  private background: Layer | null = null;
  private theme: Theme | null = null;

  constructor(container: HTMLElement, onClick: ClickListener) {
    this.map = createMap(container, {
      attributionControl: false,
      zoomControl: false,
      maxZoom: 19,
    }).setView(cityCenter, initialZoom);
    this.map.on('click', ({ latlng }) => {
      const { lat, lng } = latlng.wrap();
      onClick({ lat, lon: lng });
    });
  }

  async showTheme(theme: Theme): Promise<void> {
    this.theme = theme;
    const background = await createFlatBackground(theme);
    if (this.theme === theme) {
      this.background?.remove();
      this.background = background.addTo(this.map);
    }
  }

  addMarker(placement: MarkerPlacement): PlacedMarker {
    const {
      content,
      coordinates,
      anchor,
      size = [0, 0],
      priority = 0,
      hoverable = false,
    } = placement;
    const leafletMarker = marker([coordinates.lat, coordinates.lon], {
      icon: divIcon({
        html: content,
        className: '',
        iconSize: [...size],
        iconAnchor: anchor && [...anchor],
      }),
      interactive: hoverable,
      keyboard: false,
      zIndexOffset: priority,
    }).addTo(this.map);
    return {
      move: ({ lat, lon }: Coordinates) => leafletMarker.setLatLng([lat, lon]),
      remove: () => leafletMarker.remove(),
    };
  }

  recenter(): void {
    this.map.setView(cityCenter, initialZoom);
  }

  zoomIn(): void {
    this.map.zoomIn();
  }

  zoomOut(): void {
    this.map.zoomOut();
  }

  destroy(): void {
    this.theme = null;
    this.map.remove();
  }
}
