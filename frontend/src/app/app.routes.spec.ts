import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { of } from 'rxjs';
import { FakeKeycloak, createFakeKeycloak, provideFakeKeycloak } from '../testing/fake-keycloak';
import { FakeStomp, provideFakeStomp } from '../testing/fake-stomp';
import { provideTestTranslations } from '../testing/translations';
import { provideFakeTheme } from '../testing/fake-theme';
import { routes } from './app.routes';
import { AuthenticationService } from './core/auth/authentication.service';
import { RUNTIME_CONFIG } from './core/config/runtime-config';
import { LanguageService } from './core/language/language.service';
import { IncidentApi } from './shared/domain/incident/incident-api';

async function openAs(roles: string[], address: string): Promise<HTMLElement> {
  return open(createFakeKeycloak(...roles), address, { signInRequired: true });
}

async function openAsVisitor(address: string): Promise<HTMLElement> {
  const keycloak = createFakeKeycloak();
  keycloak.init.mockResolvedValue(false);
  return open(keycloak, address, { signInRequired: false });
}

async function open(
  keycloak: FakeKeycloak,
  address: string,
  options: { signInRequired: boolean },
): Promise<HTMLElement> {
  TestBed.configureTestingModule({
    providers: [
      provideRouter(routes, withComponentInputBinding()),
      provideTestTranslations(),
      provideFakeTheme(),
      provideFakeKeycloak(keycloak),
      provideHttpClient(),
      provideHttpClientTesting(),
      provideFakeStomp(new FakeStomp()),
      { provide: RUNTIME_CONFIG, useValue: { apiUrl: 'https://api.example.test/api/v1' } },
      {
        provide: IncidentApi,
        useValue: { listReportableTypes: () => of([]), listOpenIncidents: () => of([]) },
      },
    ],
  });
  await TestBed.inject(LanguageService).choose('fr');
  await TestBed.inject(AuthenticationService).start(options);
  const harness = await RouterTestingHarness.create(address);
  return harness.fixture.nativeElement as HTMLElement;
}

describe('routes', () => {
  it.each([
    { roles: ['operator'], address: '/', expected: '/map' },
    { roles: ['administrator'], address: '/', expected: '/history' },
    { roles: ['operator'], address: '/missions', expected: '/missions' },
    { roles: ['operator'], address: '/accounts', expected: '/map' },
    { roles: ['administrator'], address: '/map', expected: '/history' },
    { roles: ['firefighter'], address: '/map', expected: '/access-denied' },
    { roles: ['operator'], address: '/unknown', expected: '/map' },
  ])('sends $roles from $address to $expected', async ({ roles, address, expected }) => {
    await openAs(roles, address);

    expect(TestBed.inject(Router).url).toBe(expected);
  });

  it.each([
    { role: 'operator', labels: ['Carte', 'Missions', 'Historique'] },
    { role: 'administrator', labels: ['Historique', 'Référentiels', 'Comptes'] },
  ])('shows the menu of the $role', async ({ role, labels }) => {
    const page = await openAs([role], '/');

    const links = [...page.querySelectorAll('nav a')];

    expect(links.map((link) => link.textContent.trim())).toEqual(labels);
  });

  it('shows the situation panel next to the map', async () => {
    const page = await openAs(['operator'], '/map');

    expect(page.querySelector('app-panel h1')?.textContent).toBe('Situation');
    expect(page.querySelector('[aria-label="Carte de Lyon et Villeurbanne"]')).not.toBeNull();
  });

  it('names the page that is not available yet', async () => {
    const page = await openAs(['administrator'], '/accounts');

    expect(page.querySelector('h1')?.textContent).toBe('Comptes');
  });

  it('cites the sources of the map in the legal notice', async () => {
    const page = await openAs(['administrator'], '/legal-notice');

    expect(page.querySelector('h1')?.textContent).toBe('Mentions légales');
    expect(page.querySelector('a[href="https://www.openstreetmap.org/copyright"]')).not.toBeNull();
    expect(page.querySelector('tbody')?.textContent).toContain('Métropole de Lyon');
  });

  it('tells who runs the website and how long personal data is kept', async () => {
    const page = await openAs(['operator'], '/legal-notice');

    expect(page.textContent).toContain('netcup GmbH');
    expect(page.textContent).toContain('15 janvier 2028');
    expect(page.querySelector('a[href^="mailto:"]')).not.toBeNull();
    expect(page.querySelector('a[href^="https://www.cnil.fr/"]')).not.toBeNull();
    expect(page.querySelector('a[href="./"]')).toBeNull();
  });

  it('shows the legal notice and a way to sign in to visitors', async () => {
    const page = await openAsVisitor('/legal-notice');

    expect(page.querySelector('h1')?.textContent).toBe('Mentions légales');
    expect(page.querySelector('a[href="./"]')?.textContent.trim()).toBe('Se connecter');
    expect(page.querySelector('nav a')).toBeNull();
  });
});
