import { Location } from '@angular/common';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import {
  ApplicationConfig,
  inject,
  isDevMode,
  provideAppInitializer,
  provideBrowserGlobalErrorListeners,
} from '@angular/core';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { provideTransloco } from '@jsverse/transloco';
import { RxStomp } from '@stomp/rx-stomp';
import Keycloak from 'keycloak-js';
import { routes } from './app.routes';
import { apiInterceptor } from './core/api/api.interceptor';
import { AuthenticationService } from './core/auth/authentication.service';
import { RUNTIME_CONFIG, RuntimeConfig } from './core/config/runtime-config';
import { LanguageService } from './core/language/language.service';
import { defaultLanguage, supportedLanguages } from './core/language/supported-languages';
import { TranslationLoader } from './core/language/translation-loader';
import { isPublicPage } from './core/navigation/navigation';

export function createApplicationConfig(runtimeConfig: RuntimeConfig): ApplicationConfig {
  return {
    providers: [
      provideBrowserGlobalErrorListeners(),
      provideRouter(routes, withComponentInputBinding()),
      provideHttpClient(withInterceptors([apiInterceptor])),
      provideTransloco({
        config: {
          availableLangs: [...supportedLanguages],
          defaultLang: defaultLanguage,
          reRenderOnLangChange: true,
          prodMode: !isDevMode(),
        },
        loader: TranslationLoader,
      }),
      { provide: RUNTIME_CONFIG, useValue: runtimeConfig },
      { provide: RxStomp, useFactory: () => new RxStomp() },
      { provide: Keycloak, useFactory: () => new Keycloak(runtimeConfig.keycloak) },
      provideAppInitializer(async () => {
        const language = inject(LanguageService);
        const authentication = inject(AuthenticationService);
        const address = inject(Location).path();
        await language.start();
        await authentication.start({ signInRequired: !isPublicPage(address) });
      }),
    ],
  };
}
