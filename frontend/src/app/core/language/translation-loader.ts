import { Injectable } from '@angular/core';
import type { Translation, TranslocoLoader } from '@jsverse/transloco';
import type { SupportedLanguage } from './supported-languages';

const translationFiles: Record<SupportedLanguage, () => Promise<{ default: Translation }>> = {
  fr: () => import('../../../i18n/fr.json'),
  en: () => import('../../../i18n/en.json'),
};

@Injectable({ providedIn: 'root' })
export class TranslationLoader implements TranslocoLoader {
  async getTranslation(language: SupportedLanguage): Promise<Translation> {
    const translationFile = await translationFiles[language]();
    return translationFile.default;
  }
}
