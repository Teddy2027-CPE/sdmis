import { LatLngTuple, Map as LeafletMap, divIcon, map as createMap, marker } from 'leaflet';
import type { Coordinates } from '../geography/coordinates.dto';
import { addFlatBackground } from './flat-background';
import type {
  ClickListener,
  MapCredit,
  MapSurface,
  MarkerPlacement,
  PlacedMarker,
} from './map-surface';

const cityCenter: LatLngTuple = [45.7605, 4.8605];
const initialZoom = 13;

export class FlatMap implements MapSurface {
  readonly credits: readonly MapCredit[] = [
    { labelKey: 'map.credits.openStreetMap', address: 'https://www.openstreetmap.org/copyright' },
    { labelKey: 'map.credits.openMapTiles', address: 'https://openmaptiles.org' },
    { labelKey: 'map.credits.openFreeMap', address: 'https://openfreemap.org' },
  ];

  private readonly map: LeafletMap;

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
    void addFlatBackground(this.map);
  }

  addMarker(placement: MarkerPlacement): PlacedMarker {
    const { content, coordinates, anchor, size = [0, 0], priority = 0, title } = placement;
    const leafletMarker = marker([coordinates.lat, coordinates.lon], {
      icon: divIcon({
        html: content,
        className: '',
        iconSize: [...size],
        iconAnchor: anchor && [...anchor],
      }),
      interactive: title !== undefined,
      keyboard: false,
      title,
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
    this.map.remove();
  }
}
