import { bootstrapApplication } from '@angular/platform-browser';
import { App } from './app/app';
import { createApplicationConfig } from './app/app.config';
import { loadRuntimeConfig } from './app/core/config/runtime-config';

try {
  const runtimeConfig = await loadRuntimeConfig();
  await bootstrapApplication(App, createApplicationConfig(runtimeConfig));
} catch (error) {
  console.error(error);
}
