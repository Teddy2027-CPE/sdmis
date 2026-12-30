import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideTestTranslations } from '../../../../testing/translations';
import { MapCredits } from './map-credits';
import { citySceneSources, flatMapSources } from './map-sources';

function openMap(): ComponentFixture<MapCredits> {
  const fixture = TestBed.createComponent(MapCredits);
  fixture.componentRef.setInput('sources', flatMapSources);
  fixture.detectChanges();
  return fixture;
}

function countSources(fixture: ComponentFixture<MapCredits>): number {
  fixture.detectChanges();
  return (fixture.nativeElement as HTMLElement).querySelectorAll('a').length;
}

describe('MapCredits', () => {
  beforeEach(() => {
    vi.useFakeTimers();
    TestBed.configureTestingModule({ providers: [provideTestTranslations()] });
  });

  afterEach(() => vi.useRealTimers());

  it('shows the sources for five seconds', () => {
    const fixture = openMap();

    vi.advanceTimersByTime(4900);
    expect(countSources(fixture)).toBe(flatMapSources.length);

    vi.advanceTimersByTime(200);
    expect(countSources(fixture)).toBe(0);
  });

  it('hides them as soon as the map is used, and does not show them again', () => {
    const fixture = openMap();
    fixture.componentInstance.dismiss();
    expect(countSources(fixture)).toBe(0);

    fixture.componentRef.setInput('sources', citySceneSources);
    expect(countSources(fixture)).toBe(citySceneSources.length);

    fixture.componentRef.setInput('sources', flatMapSources);
    expect(countSources(fixture)).toBe(0);
    expect(countSources(openMap())).toBe(0);
  });

  it('shows them again when the page closed too early', () => {
    openMap().destroy();

    expect(countSources(openMap())).toBe(flatMapSources.length);
  });
});
