import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Subject, firstValueFrom } from 'rxjs';
import { createIncident } from '../../../../testing/incidents';
import { provideTestTranslations } from '../../../../testing/translations';
import { provideFakeTheme } from '../../../../testing/fake-theme';
import type { Position } from '../incident/incident.dto';
import { CityMap } from './city-map';
import { CITY_SCENE_LOADER, SceneLoader, SceneOptions } from './city-scene-loader';
import { citySceneSources } from './map-sources';
import type { MapSurface } from './map-surface';

class FakeScene implements MapSurface {
  readonly sources = citySceneSources;
  readonly recenter = vi.fn<() => void>();
  readonly zoomIn = vi.fn<() => void>();
  readonly zoomOut = vi.fn<() => void>();
  readonly destroy = vi.fn<() => void>();

  constructor(private readonly container: HTMLElement) {}

  addMarker({ content }: { content: HTMLElement }) {
    this.container.append(content);
    return { move: () => undefined, remove: () => content.remove() };
  }
}

describe('CityMap', () => {
  let fixture: ComponentFixture<CityMap>;
  let element: HTMLElement;
  let pickedPositions: Position[];
  let scene: FakeScene;
  let loadScene: ReturnType<typeof vi.fn<SceneLoader>>;

  beforeEach(async () => {
    loadScene = vi.fn<SceneLoader>(async (container) => (scene = new FakeScene(container)));
    TestBed.configureTestingModule({
      providers: [
        provideTestTranslations(),
        provideFakeTheme(),
        { provide: CITY_SCENE_LOADER, useValue: loadScene },
      ],
    });
    fixture = TestBed.createComponent(CityMap);
    element = fixture.nativeElement as HTMLElement;
    pickedPositions = [];
    fixture.componentInstance.positionPicked.subscribe((position) =>
      pickedPositions.push(position),
    );
    await fixture.whenStable();
  });

  function clickTheMap(): void {
    element
      .querySelector('.canvas:not(.scene)')
      ?.dispatchEvent(new MouseEvent('click', { bubbles: true, clientX: 0, clientY: 0 }));
  }

  async function toggleScene(): Promise<void> {
    element.querySelector<HTMLButtonElement>('.tools .view')?.click();
    await fixture.whenStable();
  }

  function receivedOptions(): SceneOptions {
    return loadScene.mock.calls[0]![1];
  }

  it('gives the clicked position while picking', async () => {
    fixture.componentRef.setInput('picking', true);
    await fixture.whenStable();

    clickTheMap();

    expect(pickedPositions).toHaveLength(1);
    expect(pickedPositions[0]?.lat).toBeCloseTo(45.7605, 3);
    expect(pickedPositions[0]?.lon).toBeCloseTo(4.8605, 3);
  });

  it('ignores a click when no position is expected', () => {
    clickTheMap();

    expect(pickedPositions).toEqual([]);
  });

  it('replaces the incidents shown', async () => {
    fixture.componentRef.setInput('incidents', [
      createIncident({ id: 1 }),
      createIncident({ id: 2 }),
    ]);
    await fixture.whenStable();
    expect(element.querySelectorAll('app-incident-marker')).toHaveLength(2);

    fixture.componentRef.setInput('incidents', [createIncident({ id: 3, severity: 3 })]);
    await fixture.whenStable();

    const markers = [...element.querySelectorAll('app-incident-marker')];
    expect(markers.map((marker) => marker.className)).toEqual(['high']);
  });

  it('shows the picked position', async () => {
    fixture.componentRef.setInput('pickedPosition', { lat: 45.76, lon: 4.85 });
    await fixture.whenStable();
    expect(element.querySelector('app-position-pin')).not.toBeNull();

    fixture.componentRef.setInput('pickedPosition', null);
    await fixture.whenStable();
    expect(element.querySelector('app-position-pin')).toBeNull();
  });

  it('moves the markers to the 3D view and back', async () => {
    fixture.componentRef.setInput('incidents', [createIncident()]);
    await fixture.whenStable();

    await toggleScene();
    expect(element.querySelectorAll('.scene app-incident-marker')).toHaveLength(1);
    expect(element.querySelectorAll('app-incident-marker')).toHaveLength(1);

    await toggleScene();
    expect(element.querySelectorAll('.scene app-incident-marker')).toHaveLength(0);
    expect(element.querySelectorAll('app-incident-marker')).toHaveLength(1);
    expect(scene.destroy).toHaveBeenCalledOnce();
  });

  it('opens the 3D view on the latest incident', async () => {
    const latest = createIncident({
      id: 2,
      reportedAt: '2027-01-02T10:00:00Z',
      position: { lat: 45.75, lon: 4.86 },
    });
    fixture.componentRef.setInput('incidents', [
      latest,
      createIncident({ id: 1, reportedAt: '2027-01-01T10:00:00Z' }),
    ]);
    await fixture.whenStable();

    await toggleScene();

    expect(receivedOptions().focus).toEqual(latest.position);
  });

  it('gives the position clicked in the 3D view', async () => {
    fixture.componentRef.setInput('picking', true);
    await toggleScene();

    receivedOptions().onClick({ lat: 45.7612345678, lon: 4.85 });

    expect(pickedPositions).toEqual([{ lat: 45.761235, lon: 4.85 }]);
  });

  it('keeps the flat map when the 3D view fails', async () => {
    loadScene.mockRejectedValue(new Error('WebGL is unavailable'));

    await toggleScene();

    expect(element.querySelector('[role="alert"]')?.textContent).toContain(
      "La vue 3D n'a pas pu s'ouvrir.",
    );
    expect(element.classList).not.toContain('three-dimensional');
  });

  it('forgets a 3D view cancelled while it loads', async () => {
    const loading = new Subject<MapSurface>();
    loadScene.mockReturnValue(firstValueFrom(loading));
    await toggleScene();
    expect(element.querySelector('.loading')).not.toBeNull();

    await toggleScene();
    const lateScene = new FakeScene(element);
    loading.next(lateScene);
    await fixture.whenStable();

    expect(receivedOptions().signal.aborted).toBe(true);
    expect(lateScene.destroy).toHaveBeenCalledOnce();
    expect(element.classList).not.toContain('three-dimensional');
  });
});
