import { bootstrapApplication } from '@angular/platform-browser';
import { App } from './app/app';
import { createApplicationConfig } from './app/app.config';
import { loadRuntimeConfig } from './app/core/config/runtime-config';
import { darkDevice, readThemeChoice, resolveTheme, showTheme } from './app/core/theme/theme';

showTheme(resolveTheme(readThemeChoice(), darkDevice().matches));

try {
  const runtimeConfig = await loadRuntimeConfig();
  await bootstrapApplication(App, createApplicationConfig(runtimeConfig));
} catch (error) {
  console.error(error);
}
