import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideTestTranslations } from '../../../../testing/translations';
import { MapCredits } from './map-credits';

describe('MapCredits', () => {
  let fixture: ComponentFixture<MapCredits>;
  let element: HTMLElement;

  beforeEach(() => {
    vi.useFakeTimers();
    TestBed.configureTestingModule({ providers: [provideTestTranslations()] });
    fixture = TestBed.createComponent(MapCredits);
    element = fixture.nativeElement as HTMLElement;
    fixture.componentRef.setInput('credits', [
      { labelKey: 'map.credits.openStreetMap', address: 'https://www.openstreetmap.org/copyright' },
    ]);
    fixture.detectChanges();
  });

  afterEach(() => vi.useRealTimers());

  it('shows the sources for five seconds, then on demand', () => {
    vi.advanceTimersByTime(4900);
    fixture.detectChanges();
    expect(element.querySelector('a')).not.toBeNull();

    vi.advanceTimersByTime(200);
    fixture.detectChanges();
    expect(element.querySelector('a')).toBeNull();

    element.querySelector('button')?.click();
    fixture.detectChanges();
    expect(element.querySelector('a')).not.toBeNull();
  });
});
