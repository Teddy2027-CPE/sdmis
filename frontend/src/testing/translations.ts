import { EnvironmentProviders, Provider } from '@angular/core';
import {
  TranslocoMissingHandler,
  provideTransloco,
  provideTranslocoMissingHandler,
} from '@jsverse/transloco';
import { defaultLanguage, supportedLanguages } from '../app/core/language/supported-languages';
import { TranslationLoader } from '../app/core/language/translation-loader';

class FailOnMissingTranslation implements TranslocoMissingHandler {
  handle(key: string): never {
    throw new Error(`Missing translation: ${key}`);
  }
}

export function provideTestTranslations(): (Provider | EnvironmentProviders)[] {
  return [
    provideTransloco({
      config: {
        availableLangs: [...supportedLanguages],
        defaultLang: defaultLanguage,
        reRenderOnLangChange: true,
      },
      loader: TranslationLoader,
    }),
    provideTranslocoMissingHandler(FailOnMissingTranslation),
  ];
}
