import { Layer, tileLayer } from 'leaflet';
import type { Theme } from '../../../core/theme/theme';

const rasterTiles = 'https://tile.openstreetmap.org/{z}/{x}/{y}.png';

/** Le fond vectoriel demande WebGL. Sans lui, les images d'OpenStreetMap gardent la carte utilisable. */
export function createFlatBackground(theme: Theme): Promise<Layer> {
  return createVectorBackground(theme).catch(() => createRasterBackground(theme));
}

async function createVectorBackground(theme: Theme): Promise<Layer> {
  if (!document.createElement('canvas').getContext('webgl2')) {
    throw new Error('WebGL is unavailable');
  }
  const [{ maplibreGL }, { createFlatBackgroundStyle }] = await Promise.all([
    import('@maplibre/maplibre-gl-leaflet'),
    import('./flat-background-style'),
  ]);
  return maplibreGL({ style: createFlatBackgroundStyle(theme), interactive: false });
}

function createRasterBackground(theme: Theme): Layer {
  return tileLayer(rasterTiles, { className: `raster-background ${theme}`, maxZoom: 19 });
}
