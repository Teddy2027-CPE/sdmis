import type {
  ExpressionSpecification,
  FilterSpecification,
  LayerSpecification,
  StyleSpecification,
} from 'maplibre-gl';

const palette = {
  land: '#eef1f5',
  green: '#dfe9e2',
  building: '#e1e6ed',
  water: '#8fb8dc',
  waterName: '#1f5583',
  rail: '#cdd5df',
  road: '#ffffff',
  roadEdge: '#d3dae4',
  motorway: '#b9c6d8',
  motorwayEdge: '#a3b3c9',
  placeName: '#46546a',
  nameHalo: '#f4f6f9',
};

type RoadWidths = readonly [atZoom10: number, atZoom13: number, atZoom16: number];

function matchClasses(...classes: string[]): FilterSpecification {
  return ['in', ['get', 'class'], ['literal', classes]];
}

function road(
  id: string,
  classes: string[],
  color: string,
  [far, middle, near]: RoadWidths,
): LayerSpecification {
  const width: ExpressionSpecification = [
    'interpolate',
    ['exponential', 1.5],
    ['zoom'],
    10,
    far,
    13,
    middle,
    16,
    near,
  ];
  return {
    id,
    type: 'line',
    source: 'map',
    'source-layer': 'transportation',
    filter: matchClasses(...classes),
    layout: { 'line-cap': 'round', 'line-join': 'round' },
    paint: { 'line-color': color, 'line-width': width },
  };
}

const localName: ExpressionSpecification = ['coalesce', ['get', 'name:fr'], ['get', 'name']];

function placeName(placeClass: string[], size: number): LayerSpecification {
  return {
    id: `name-${placeClass[0]}`,
    type: 'symbol',
    source: 'map',
    'source-layer': 'place',
    filter: matchClasses(...placeClass),
    layout: {
      'text-field': localName,
      'text-font': ['Noto Sans Bold'],
      'text-size': size,
      'text-max-width': 7,
      'text-padding': 10,
    },
    paint: {
      'text-color': palette.placeName,
      'text-halo-color': palette.nameHalo,
      'text-halo-width': 1.6,
    },
  };
}

export const flatBackgroundStyle: StyleSpecification = {
  version: 8,
  glyphs: 'https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf',
  sources: { map: { type: 'vector', url: 'https://tiles.openfreemap.org/planet' } },
  layers: [
    { id: 'land', type: 'background', paint: { 'background-color': palette.land } },
    {
      id: 'green',
      type: 'fill',
      source: 'map',
      'source-layer': 'landcover',
      filter: matchClasses('wood', 'grass'),
      paint: { 'fill-color': palette.green },
    },
    {
      id: 'park',
      type: 'fill',
      source: 'map',
      'source-layer': 'park',
      paint: { 'fill-color': palette.green, 'fill-opacity': 0.6 },
    },
    {
      id: 'building',
      type: 'fill',
      source: 'map',
      'source-layer': 'building',
      minzoom: 13,
      paint: { 'fill-color': palette.building },
    },
    {
      id: 'water',
      type: 'fill',
      source: 'map',
      'source-layer': 'water',
      paint: { 'fill-color': palette.water },
    },
    {
      id: 'rail',
      type: 'line',
      source: 'map',
      'source-layer': 'transportation',
      filter: matchClasses('rail'),
      paint: { 'line-color': palette.rail, 'line-width': 1 },
    },
    road('street', ['minor', 'service'], palette.road, [0, 0.7, 6]),
    road('avenue-edge', ['tertiary', 'secondary'], palette.roadEdge, [1, 3.4, 11.4]),
    road('boulevard-edge', ['primary', 'trunk'], palette.roadEdge, [1.8, 4.6, 14.6]),
    road('avenue', ['tertiary', 'secondary'], palette.road, [0.3, 2, 10]),
    road('boulevard', ['primary', 'trunk'], palette.road, [1, 3, 13]),
    road('motorway-edge', ['motorway'], palette.motorwayEdge, [2.3, 5.6, 15.6]),
    road('motorway', ['motorway'], palette.motorway, [1.5, 4, 14]),
    {
      id: 'street-name',
      type: 'symbol',
      source: 'map',
      'source-layer': 'transportation_name',
      minzoom: 14.5,
      layout: {
        'symbol-placement': 'line',
        'text-field': localName,
        'text-font': ['Noto Sans Regular'],
        'text-size': 11.5,
      },
      paint: {
        'text-color': palette.placeName,
        'text-halo-color': palette.nameHalo,
        'text-halo-width': 1.4,
      },
    },
    {
      id: 'river-name',
      type: 'symbol',
      source: 'map',
      'source-layer': 'waterway',
      filter: matchClasses('river'),
      layout: {
        'symbol-placement': 'line',
        'symbol-spacing': 400,
        'text-field': localName,
        'text-font': ['Noto Sans Italic'],
        'text-letter-spacing': 0.15,
        'text-size': 14,
      },
      paint: {
        'text-color': palette.waterName,
        'text-halo-color': palette.nameHalo,
        'text-halo-width': 1.6,
      },
    },
    placeName(['suburb'], 11.5),
    placeName(['town', 'village'], 13),
    placeName(['city'], 17),
  ],
};
