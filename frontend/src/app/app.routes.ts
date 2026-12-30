import { inject } from '@angular/core';
import { Route, Routes } from '@angular/router';
import { AuthenticationService } from './core/auth/authentication.service';
import { requireAnyRole } from './core/auth/role.guard';
import {
  NavigationEntry,
  legalNoticePath,
  navigation,
  navigationEntries,
} from './core/navigation/navigation';
import { Shell } from './layout/shell/shell';

export const routes: Routes = [
  {
    path: 'access-denied',
    loadComponent: async () =>
      (await import('./features/access-denied/access-denied-page')).AccessDeniedPage,
  },
  { path: '', pathMatch: 'full', redirectTo: findFirstAllowedPage },
  {
    path: '',
    component: Shell,
    children: [
      page(navigation.map, async () => (await import('./features/map/map-page')).MapPage),
      upcomingPage(navigation.missions),
      upcomingPage(navigation.history),
      upcomingPage(navigation.referenceData),
      upcomingPage(navigation.accounts),
      {
        path: legalNoticePath,
        loadComponent: async () =>
          (await import('./features/legal-notice/legal-notice-page')).LegalNoticePage,
      },
    ],
  },
  { path: '**', redirectTo: findFirstAllowedPage },
];

function page(entry: NavigationEntry, loadComponent: Route['loadComponent']): Route {
  return { path: entry.path, canActivate: [requireAnyRole(entry.roles)], loadComponent };
}

function upcomingPage(entry: NavigationEntry): Route {
  return {
    ...page(entry, async () => (await import('./features/upcoming/upcoming-page')).UpcomingPage),
    data: { titleKey: entry.labelKey },
  };
}

function findFirstAllowedPage(): string {
  const authentication = inject(AuthenticationService);
  const allowedEntry = navigationEntries.find((entry) => authentication.hasAnyRole(entry.roles));
  return allowedEntry ? `/${allowedEntry.path}` : '/access-denied';
}
