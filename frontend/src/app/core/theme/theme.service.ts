import { Injectable, computed, effect, inject, signal } from '@angular/core';
import { RUNTIME_CONFIG } from '../config/runtime-config';
import {
  ThemeChoice,
  darkDevice,
  findSharedDomain,
  readThemeChoice,
  resolveTheme,
  saveThemeChoice,
  showTheme,
} from './theme';

@Injectable({ providedIn: 'root' })
export class ThemeService {
  private readonly signInAddress = inject(RUNTIME_CONFIG).keycloak.url;
  private readonly device = darkDevice();
  private readonly isDeviceDark = signal(this.device.matches);
  private readonly activeChoice = signal(readThemeChoice());

  readonly choice = this.activeChoice.asReadonly();
  readonly current = computed(() => resolveTheme(this.activeChoice(), this.isDeviceDark()));

  constructor() {
    this.device.addEventListener('change', ({ matches }) => this.isDeviceDark.set(matches));
    effect(() => showTheme(this.current()));
  }

  choose(choice: ThemeChoice): void {
    saveThemeChoice(
      choice,
      findSharedDomain(location.hostname, new URL(this.signInAddress).hostname),
    );
    this.activeChoice.set(choice);
  }
}
