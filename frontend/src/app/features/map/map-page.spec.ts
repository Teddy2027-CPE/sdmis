import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  TestRequest,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { createFakeKeycloak, provideFakeKeycloak } from '../../../testing/fake-keycloak';
import { FakeStomp, provideFakeStomp } from '../../../testing/fake-stomp';
import { createIncident, houseFire, testApiUrl } from '../../../testing/incidents';
import { provideTestTranslations } from '../../../testing/translations';
import { provideFakeTheme } from '../../../testing/fake-theme';
import { RUNTIME_CONFIG } from '../../core/config/runtime-config';
import { LanguageService } from '../../core/language/language.service';
import type { Incident } from '../../shared/domain/incident/incident.dto';
import { CityMap } from '../../shared/domain/map/city-map';
import { MapPage } from './map-page';

const position = { lat: 45.76, lon: 4.85 };

describe('MapPage', () => {
  let fixture: ComponentFixture<MapPage>;
  let page: HTMLElement;
  let server: HttpTestingController;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideTestTranslations(),
        provideFakeTheme(),
        provideFakeKeycloak(createFakeKeycloak('operator')),
        provideFakeStomp(new FakeStomp()),
        { provide: RUNTIME_CONFIG, useValue: { apiUrl: testApiUrl } },
      ],
    });
    await TestBed.inject(LanguageService).choose('fr');
    server = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(MapPage);
    page = fixture.nativeElement as HTMLElement;
    fixture.detectChanges();
  });

  afterEach(() => server.verify());

  async function answerWith(incidents: Incident[]): Promise<void> {
    server.expectOne(`${testApiUrl}/stations`).flush([]);
    server.expectOne(`${testApiUrl}/vehicle-orders?status=FAILED`).flush([]);
    server.expectOne(`${testApiUrl}/vehicle-crews?status=ACTIVE`).flush([]);
    server.expectOne(`${testApiUrl}/dispatched-interventions`).flush([]);
    server.expectOne(`${testApiUrl}/interventions?status=PROPOSED`).flush([]);
    server.expectOne(`${testApiUrl}/incident-types`).flush([houseFire]);
    server.expectOne(`${testApiUrl}/incidents?status=OPEN`).flush(incidents);
    await fixture.whenStable();
  }

  async function clickButton(label: string): Promise<void> {
    const buttons = [...page.querySelectorAll('button')];
    buttons.find((button) => button.textContent.trim() === label)?.click();
    await fixture.whenStable();
  }

  async function fillTheForm(): Promise<void> {
    await clickButton('Nouvel incident');
    const map = fixture.debugElement.query(By.directive(CityMap)).componentInstance as CityMap;
    map.positionPicked.emit(position);
    page.querySelector<HTMLInputElement>('input[value="HOUSE_FIRE"]')?.click();
    page.querySelector<HTMLInputElement>('input[value="2"]')?.click();
    await fixture.whenStable();
  }

  function expectReport(): TestRequest {
    return server.expectOne({ method: 'POST', url: `${testApiUrl}/incidents` });
  }

  it('shows the open incidents on the map', async () => {
    await answerWith([createIncident({ id: 1 }), createIncident({ id: 2 })]);

    expect(page.querySelectorAll('.canvas app-incident-marker')).toHaveLength(2);
  });

  it('shows the vehicles required by the chosen type', async () => {
    await answerWith([]);
    await fillTheForm();

    const hints = [...page.querySelectorAll('.hint')].map((hint) => hint.textContent);

    expect(hints).toEqual(['1\u00a0fourgon', '1\u00a0fourgon et 1\u00a0échelle']);
  });

  it('reports the incident, then shows it on the map', async () => {
    await answerWith([]);
    await fillTheForm();
    await clickButton("Déclarer l'incident");

    const report = expectReport();
    expect(report.request.body).toEqual({ typeCode: 'HOUSE_FIRE', severity: 2, position });
    report.flush(createIncident());
    fixture.detectChanges();
    server.expectOne(`${testApiUrl}/incidents?status=OPEN`).flush([createIncident()]);
    await fixture.whenStable();

    expect(page.querySelector('h1')?.textContent).toBe('Situation');
    expect(page.querySelector('[role="status"]')?.textContent).toContain('Incident déclaré');
    expect(page.querySelectorAll('.canvas app-incident-marker')).toHaveLength(1);
    expect(page.querySelector('app-position-pin')).toBeNull();
  });

  it('names what is missing and sends nothing', async () => {
    await answerWith([]);
    await clickButton('Nouvel incident');
    await clickButton("Déclarer l'incident");

    const errors = [...page.querySelectorAll('[role="alert"]')].map((error) => error.textContent);

    expect(errors).toEqual([
      "Cliquez sur la carte à l'endroit de l'incident.",
      "Choisissez un type d'incident.",
      'Choisissez une gravité.',
    ]);
  });

  it('keeps the form and shows the reason when the API refuses the report', async () => {
    await answerWith([]);
    await fillTheForm();
    await clickButton("Déclarer l'incident");
    expectReport().flush(
      { title: 'Compte non provisionné', status: 403, code: 'ACCOUNT_NOT_PROVISIONED' },
      { status: 403, statusText: 'Forbidden' },
    );
    await fixture.whenStable();

    expect(page.querySelector('[role="alert"]')?.textContent).toContain('Compte non provisionné');
    expect(page.querySelector<HTMLInputElement>('input[value="HOUSE_FIRE"]')?.checked).toBe(true);
  });

  it('offers to reload the incidents after a failure', async () => {
    server.expectOne(`${testApiUrl}/stations`).flush([]);
    server.expectOne(`${testApiUrl}/vehicle-orders?status=FAILED`).flush([]);
    server.expectOne(`${testApiUrl}/vehicle-crews?status=ACTIVE`).flush([]);
    server.expectOne(`${testApiUrl}/dispatched-interventions`).flush([]);
    server.expectOne(`${testApiUrl}/interventions?status=PROPOSED`).flush([]);
    server.expectOne(`${testApiUrl}/incident-types`).flush([houseFire]);
    server
      .expectOne(`${testApiUrl}/incidents?status=OPEN`)
      .flush(null, { status: 503, statusText: 'Service Unavailable' });
    await fixture.whenStable();

    const retry = [...page.querySelectorAll('button')].find(
      (button) => button.textContent.trim() === 'Réessayer',
    );
    retry?.click();
    fixture.detectChanges();
    server.expectOne(`${testApiUrl}/incidents?status=OPEN`).flush([createIncident()]);
    await fixture.whenStable();

    expect(page.querySelectorAll('.canvas app-incident-marker')).toHaveLength(1);
  });
});
