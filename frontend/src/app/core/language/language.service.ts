import { DOCUMENT, Injectable, inject, signal } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import { firstValueFrom } from 'rxjs';
import { SupportedLanguage, defaultLanguage, isSupportedLanguage } from './supported-languages';

const storageKey = 'sdmis.language';

@Injectable({ providedIn: 'root' })
export class LanguageService {
  private readonly transloco = inject(TranslocoService);
  private readonly document = inject(DOCUMENT);
  private readonly activeLanguage = signal<SupportedLanguage>(defaultLanguage);

  readonly current = this.activeLanguage.asReadonly();

  async start(): Promise<void> {
    await this.activate(this.findPreferredLanguage());
  }

  async choose(language: SupportedLanguage): Promise<void> {
    localStorage.setItem(storageKey, language);
    await this.activate(language);
  }

  private async activate(language: SupportedLanguage): Promise<void> {
    await firstValueFrom(this.transloco.load(language));
    this.transloco.setActiveLang(language);
    this.document.documentElement.lang = language;
    this.activeLanguage.set(language);
  }

  private findPreferredLanguage(): SupportedLanguage {
    const chosenLanguage = localStorage.getItem(storageKey);
    if (isSupportedLanguage(chosenLanguage)) {
      return chosenLanguage;
    }
    return (
      navigator.languages
        .map((languageTag) => languageTag.split('-')[0])
        .find((language) => isSupportedLanguage(language)) ?? defaultLanguage
    );
  }
}
