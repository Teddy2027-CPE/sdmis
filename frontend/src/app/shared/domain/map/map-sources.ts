export interface MapSource {
  readonly labelKey: string;
  readonly usageKey: string;
  readonly licenseKey: string;
  readonly address: string;
}

export const flatMapSources: readonly MapSource[] = [
  {
    labelKey: 'map.sources.openStreetMap.label',
    usageKey: 'map.sources.openStreetMap.usage',
    licenseKey: 'map.sources.openStreetMap.license',
    address: 'https://www.openstreetmap.org/copyright',
  },
  {
    labelKey: 'map.sources.openMapTiles.label',
    usageKey: 'map.sources.openMapTiles.usage',
    licenseKey: 'map.sources.openMapTiles.license',
    address: 'https://openmaptiles.org/',
  },
  {
    labelKey: 'map.sources.openFreeMap.label',
    usageKey: 'map.sources.openFreeMap.usage',
    licenseKey: 'map.sources.openFreeMap.license',
    address: 'https://openfreemap.org',
  },
];

export const citySceneSources: readonly MapSource[] = [
  {
    labelKey: 'map.sources.cityModel.label',
    usageKey: 'map.sources.cityModel.usage',
    licenseKey: 'map.sources.cityModel.license',
    address: 'https://www.data.gouv.fr/datasets/photomaillage-3d-de-la-metropole-de-lyon',
  },
  {
    labelKey: 'map.sources.cesium.label',
    usageKey: 'map.sources.cesium.usage',
    licenseKey: 'map.sources.cesium.license',
    address: 'https://github.com/CesiumGS/cesium/blob/main/LICENSE.md',
  },
];

const stationSource: MapSource = {
  labelKey: 'map.sources.stations.label',
  usageKey: 'map.sources.stations.usage',
  licenseKey: 'map.sources.stations.license',
  address:
    'https://data.grandlyon.com/portail/fr/jeux-de-donnees/casernes-sur-le-territoire-du-departement-du-rhone-et-de-la-metropole-de-lyon/info',
};

export const mapSources: readonly MapSource[] = [
  ...flatMapSources,
  ...citySceneSources,
  stationSource,
];
