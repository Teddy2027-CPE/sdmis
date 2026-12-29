import { TestBed } from '@angular/core/testing';
import { TranslocoService } from '@jsverse/transloco';
import { provideTestTranslations } from '../../../testing/translations';
import { LanguageService } from './language.service';

describe('LanguageService', () => {
  let language: LanguageService;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({ providers: [provideTestTranslations()] });
    language = TestBed.inject(LanguageService);
  });

  afterEach(() => vi.restoreAllMocks());

  it('uses the first supported language of the browser', async () => {
    vi.spyOn(navigator, 'languages', 'get').mockReturnValue(['de-DE', 'en-US', 'fr-FR']);

    await language.start();

    expect(language.current()).toBe('en');
    expect(document.documentElement.lang).toBe('en');
  });

  it('falls back to French', async () => {
    vi.spyOn(navigator, 'languages', 'get').mockReturnValue(['de-DE']);

    await language.start();

    expect(language.current()).toBe('fr');
  });

  it('remembers the chosen language', async () => {
    vi.spyOn(navigator, 'languages', 'get').mockReturnValue(['fr-FR']);
    await language.choose('en');

    await language.start();

    expect(language.current()).toBe('en');
    expect(TestBed.inject(TranslocoService).translate('navigation.map')).toBe('Map');
  });
});
