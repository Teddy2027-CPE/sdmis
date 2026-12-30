import {
  BoundingSphere,
  Cartesian2,
  Cartesian3,
  Cartographic,
  Color,
  HeadingPitchRange,
  Math as CesiumMath,
} from '@cesium/core';
import {
  CameraEventType,
  Cesium3DTileset,
  CesiumWidget,
  CustomShader,
  LightingModel,
  SceneTransforms,
  ScreenSpaceEventHandler,
  ScreenSpaceEventType,
} from '@cesium/engine';
import type { Coordinates } from '../geography/coordinates.dto';
import type { SceneOptions } from './city-scene-loader';
import type { MapCredit, MapSurface, MarkerPlacement, PlacedMarker } from './map-surface';

// Photomaillage 3D de la Métropole de Lyon, été 2023, Licence Ouverte 2.0.
const cityModelAddress = 'https://data.grandlyon.com/files/grandlyon/2023/mesh/tileset.json';
const loadingTimeoutInMilliseconds = 60_000;
const heightRefreshIntervalInMilliseconds = 100;
const flightDurationInSeconds = 4;

/** Hauteur du sol de la Presqu'île au-dessus de l'ellipsoïde WGS84, en mètres. */
const groundHeight = 220;
const markerClearance = 2;

interface Viewpoint {
  readonly target: Coordinates;
  readonly heading: number;
  readonly pitch: number;
  readonly range: number;
}

const cityViewpoint: Viewpoint = {
  target: { lat: 45.76, lon: 4.848 },
  heading: 75,
  pitch: -27,
  range: 3600,
};
const incidentView = { heading: 28, pitch: -28, range: 1050 };

// Les photos ont déjà leur lumière : on ravive leurs couleurs et on voile le lointain.
const photoAppearance = `
  void fragmentMain(FragmentInput fsInput, inout czm_modelMaterial material) {
    vec3 color = material.diffuse;
    float luminance = dot(color, vec3(0.3, 0.59, 0.11));
    color = pow(max(mix(vec3(luminance), color, 1.38), 0.0), vec3(1.12)) * 1.42;
    float haze = smoothstep(3500.0, 22000.0, -fsInput.attributes.positionEC.z);
    material.diffuse = mix(color, vec3(0.62, 0.76, 0.89), haze * 0.8);
  }
`;

class SceneMarker {
  readonly element = document.createElement('div');
  height = groundHeight;
  needsHeight = true;

  constructor(
    placement: MarkerPlacement,
    public coordinates: Coordinates,
  ) {
    const { content, anchor = [0, 0], size = [0, 0], priority = 0, title } = placement;
    const [left, top] = anchor;
    const [width, height] = size;
    this.element.className = 'scene-marker';
    this.element.style.cssText = `width:${width}px;height:${height}px;margin:${-top}px 0 0 ${-left}px;z-index:${priority}`;
    if (title) {
      this.element.title = title;
    }
    this.element.append(content);
  }

  get location(): Cartesian3 {
    return toCartesian(this.coordinates, this.height + markerClearance);
  }
}

function toCartesian({ lat, lon }: Coordinates, height: number): Cartesian3 {
  return Cartesian3.fromDegrees(lon, lat, height);
}

export class CityScene implements MapSurface {
  readonly credits: readonly MapCredit[] = [
    {
      labelKey: 'map.credits.cityModel',
      address:
        'https://data.grandlyon.com/portail/fr/jeux-de-donnees/photomaillage-3d-de-la-metropole-de-lyon',
    },
    { labelKey: 'map.credits.cesium', address: 'https://cesium.com/platform/cesiumjs/' },
  ];

  private readonly widget: CesiumWidget;
  private readonly clicks: ScreenSpaceEventHandler;
  private readonly markers = new Set<SceneMarker>();
  private readonly markerLayer = document.createElement('div');
  private readonly heightRefresh: ReturnType<typeof setInterval>;

  static async open(container: HTMLElement, options: SceneOptions): Promise<CityScene> {
    Object.assign(globalThis, { CESIUM_BASE_URL: new URL('cesium/', document.baseURI).href });
    const scene = new CityScene(container, options);
    try {
      await scene.loadCity(options.signal);
    } catch (error) {
      scene.destroy();
      throw error;
    }
    scene.flyTo(options.focus);
    return scene;
  }

  private constructor(container: HTMLElement, { onClick }: SceneOptions) {
    this.widget = new CesiumWidget(container, {
      baseLayer: false,
      globe: false,
      skyBox: false,
      skyAtmosphere: false,
      scene3DOnly: true,
      requestRenderMode: true,
      showRenderLoopErrors: false,
      // Aucun service de Cesium n'est utilisé : les sources sont citées par la carte elle-même.
      creditContainer: document.createElement('div'),
    });
    const { scene } = this.widget;
    scene.backgroundColor = Color.fromCssColorString(getComputedStyle(container).backgroundColor);
    const controls = scene.screenSpaceCameraController;
    controls.minimumZoomDistance = 120;
    controls.maximumZoomDistance = 25_000;
    controls.tiltEventTypes = [
      CameraEventType.RIGHT_DRAG,
      CameraEventType.MIDDLE_DRAG,
      CameraEventType.PINCH,
    ];
    controls.zoomEventTypes = [CameraEventType.WHEEL, CameraEventType.PINCH];

    this.markerLayer.className = 'scene-markers';
    container.append(this.markerLayer);
    scene.postRender.addEventListener(() => this.placeMarkers());
    this.heightRefresh = setInterval(
      () => this.refreshNextHeight(),
      heightRefreshIntervalInMilliseconds,
    );

    this.clicks = new ScreenSpaceEventHandler(scene.canvas);
    this.clicks.setInputAction(({ position }: { position: Cartesian2 }) => {
      const location = scene.pickPosition(position);
      if (location) {
        const { latitude, longitude } = Cartographic.fromCartesian(location);
        onClick({
          lat: CesiumMath.toDegrees(latitude),
          lon: CesiumMath.toDegrees(longitude),
        });
      }
    }, ScreenSpaceEventType.LEFT_CLICK);
  }

  addMarker(placement: MarkerPlacement): PlacedMarker {
    const sceneMarker = new SceneMarker(placement, placement.coordinates);
    this.markers.add(sceneMarker);
    this.markerLayer.append(sceneMarker.element);
    this.widget.scene.requestRender();
    return {
      move: (coordinates) => {
        sceneMarker.coordinates = coordinates;
        sceneMarker.needsHeight = true;
        this.requestRender();
      },
      remove: () => {
        this.markers.delete(sceneMarker);
        sceneMarker.element.remove();
      },
    };
  }

  recenter(): void {
    this.flyTo(null);
  }

  zoomIn(): void {
    this.changeDistance(0.6);
  }

  zoomOut(): void {
    this.changeDistance(1 / 0.6);
  }

  destroy(): void {
    clearInterval(this.heightRefresh);
    this.markerLayer.remove();
    if (!this.widget.isDestroyed()) {
      this.clicks.destroy();
      this.widget.destroy();
    }
  }

  private async loadCity(signal: AbortSignal): Promise<void> {
    const city = await Cesium3DTileset.fromUrl(cityModelAddress);
    signal.throwIfAborted();
    city.customShader = new CustomShader({
      lightingModel: LightingModel.UNLIT,
      fragmentShaderText: photoAppearance,
    });
    const { scene } = this.widget;
    this.lookFrom({ ...cityViewpoint, range: cityViewpoint.range * 1.5 });
    scene.primitives.add(city);
    await new Promise<void>((resolve, reject) => {
      const timeout = setTimeout(
        () => reject(new Error('The city model takes too long to load')),
        loadingTimeoutInMilliseconds,
      );
      const stop = (settle: () => void) => {
        clearTimeout(timeout);
        settle();
      };
      signal.addEventListener('abort', () => stop(() => reject(signal.reason as Error)), {
        once: true,
      });
      city.initialTilesLoaded.addEventListener(() => stop(resolve));
    });
    city.allTilesLoaded.addEventListener(() => {
      this.markers.forEach((sceneMarker) => (sceneMarker.needsHeight = true));
    });
  }

  private flyTo(focus: Coordinates | null): void {
    const reducedMotion = matchMedia('(prefers-reduced-motion: reduce)').matches;
    const viewpoint = focus ? { ...incidentView, target: focus } : cityViewpoint;
    if (reducedMotion) {
      this.lookFrom(viewpoint);
      return;
    }
    this.widget.camera.flyToBoundingSphere(this.targetOf(viewpoint), {
      offset: this.offsetOf(viewpoint),
      duration: flightDurationInSeconds,
    });
  }

  private lookFrom(viewpoint: Viewpoint): void {
    this.widget.camera.viewBoundingSphere(this.targetOf(viewpoint), this.offsetOf(viewpoint));
    this.requestRender();
  }

  private targetOf({ target }: Viewpoint): BoundingSphere {
    return new BoundingSphere(toCartesian(target, groundHeight), 0);
  }

  private offsetOf({ heading, pitch, range }: Viewpoint): HeadingPitchRange {
    return new HeadingPitchRange(CesiumMath.toRadians(heading), CesiumMath.toRadians(pitch), range);
  }

  private changeDistance(factor: number): void {
    const { camera, scene } = this.widget;
    const { clientWidth, clientHeight } = scene.canvas;
    const target = scene.pickPosition(new Cartesian2(clientWidth / 2, clientHeight / 2));
    const distance = target
      ? Cartesian3.distance(camera.positionWC, target)
      : camera.positionCartographic.height;
    camera.moveForward(distance * (1 - factor));
    this.requestRender();
  }

  private placeMarkers(): void {
    const { camera, scene } = this.widget;
    for (const sceneMarker of this.markers) {
      const { location, element } = sceneMarker;
      const towardsMarker = Cartesian3.subtract(location, camera.positionWC, new Cartesian3());
      const isAhead = Cartesian3.dot(towardsMarker, camera.directionWC) > 0;
      const point = isAhead && SceneTransforms.worldToWindowCoordinates(scene, location);
      element.hidden = !point;
      if (point) {
        element.style.transform = `translate(${point.x}px, ${point.y}px)`;
      }
    }
  }

  /** Mesurer une hauteur coûte un rendu : un seul repère à la fois. */
  private refreshNextHeight(): void {
    const sceneMarker = [...this.markers].find(({ needsHeight }) => needsHeight);
    if (sceneMarker) {
      sceneMarker.needsHeight = false;
      const { lat, lon } = sceneMarker.coordinates;
      sceneMarker.height =
        this.widget.scene.sampleHeight(Cartographic.fromDegrees(lon, lat)) ?? sceneMarker.height;
      this.requestRender();
    }
  }

  private requestRender(): void {
    this.widget.scene.requestRender();
  }
}
