import { TestBed } from '@angular/core/testing';
import { RUNTIME_CONFIG } from '../config/runtime-config';
import { findSharedDomain, readThemeChoice } from './theme';
import { ThemeService } from './theme.service';

function shownTheme(): string | undefined {
  TestBed.tick();
  return document.documentElement.dataset['theme'];
}

describe('ThemeService', () => {
  let device: EventTarget & { matches: boolean };
  let theme: ThemeService;

  beforeEach(() => {
    device = Object.assign(new EventTarget(), { matches: false });
    vi.stubGlobal('matchMedia', () => device);
    TestBed.configureTestingModule({
      providers: [
        { provide: RUNTIME_CONFIG, useValue: { keycloak: { url: `http://${location.hostname}` } } },
      ],
    });
    theme = TestBed.inject(ThemeService);
  });

  afterEach(() => {
    theme.choose('device');
    vi.unstubAllGlobals();
  });

  it('follows the device until a theme is chosen', () => {
    expect(shownTheme()).toBe('light');

    device.dispatchEvent(Object.assign(new Event('change'), { matches: true }));

    expect(shownTheme()).toBe('dark');
  });

  it('remembers the chosen theme', () => {
    theme.choose('dark');

    expect(shownTheme()).toBe('dark');
    expect(readThemeChoice()).toBe('dark');
  });

  it('forgets the choice when following the device again', () => {
    theme.choose('dark');
    theme.choose('device');

    expect(shownTheme()).toBe('light');
    expect(readThemeChoice()).toBe('device');
  });
});

describe('findSharedDomain', () => {
  it.each([
    ['qg.sdmis.example.fr', 'auth.sdmis.example.fr', 'sdmis.example.fr'],
    ['localhost', 'localhost', null],
    ['qg.example.fr', 'auth.other.fr', null],
  ])('finds what %s and %s have in common', (firstHost, secondHost, expected) => {
    expect(findSharedDomain(firstHost, secondHost)).toBe(expected);
  });
});
