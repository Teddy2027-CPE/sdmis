import { Provider, signal } from '@angular/core';
import type { Theme, ThemeChoice } from '../app/core/theme/theme';
import { ThemeService } from '../app/core/theme/theme.service';

export function createFakeTheme() {
  return {
    choice: signal<ThemeChoice>('device'),
    current: signal<Theme>('light'),
    choose: vi.fn<(choice: ThemeChoice) => void>(),
  };
}

export type FakeTheme = ReturnType<typeof createFakeTheme>;

export function provideFakeTheme(theme: FakeTheme = createFakeTheme()): Provider {
  return { provide: ThemeService, useValue: theme };
}
