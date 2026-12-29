import { ComponentFixture, TestBed } from '@angular/core/testing';
import { createIncident } from '../../../../testing/incidents';
import { provideTestTranslations } from '../../../../testing/translations';
import type { Position } from '../incident/incident.dto';
import { CityMap } from './city-map';

describe('CityMap', () => {
  let fixture: ComponentFixture<CityMap>;
  let element: HTMLElement;
  let pickedPositions: Position[];

  beforeEach(async () => {
    TestBed.configureTestingModule({ providers: [provideTestTranslations()] });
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
      .querySelector('.canvas')
      ?.dispatchEvent(new MouseEvent('click', { bubbles: true, clientX: 0, clientY: 0 }));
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
});
