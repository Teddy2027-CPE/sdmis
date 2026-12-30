import { Layer, Map as LeafletMap, tileLayer } from 'leaflet';

const rasterTiles = 'https://tile.openstreetmap.org/{z}/{x}/{y}.png';

/** Le fond vectoriel demande WebGL. Sans lui, les images d'OpenStreetMap gardent la carte utilisable. */
export async function addFlatBackground(map: LeafletMap): Promise<void> {
  let isMapRemoved = false;
  map.once('unload', () => (isMapRemoved = true));
  const background = await createVectorBackground().catch(createRasterBackground);
  if (!isMapRemoved) {
    background.addTo(map);
  }
}

async function createVectorBackground(): Promise<Layer> {
  if (!document.createElement('canvas').getContext('webgl2')) {
    throw new Error('WebGL is unavailable');
  }
  const [{ maplibreGL }, { flatBackgroundStyle }] = await Promise.all([
    import('@maplibre/maplibre-gl-leaflet'),
    import('./flat-background-style'),
  ]);
  return maplibreGL({ style: flatBackgroundStyle, interactive: false });
}

function createRasterBackground(): Layer {
  return tileLayer(rasterTiles, { className: 'raster-background', maxZoom: 19 });
}
