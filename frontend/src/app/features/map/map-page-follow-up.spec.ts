import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { createFakeKeycloak, provideFakeKeycloak } from '../../../testing/fake-keycloak';
import { FakeStomp, provideFakeStomp } from '../../../testing/fake-stomp';
import { createIncident, testApiUrl } from '../../../testing/incidents';
import { provideTestTranslations } from '../../../testing/translations';
import { provideFakeTheme } from '../../../testing/fake-theme';
import { createVehicleResponse, partDieuStation } from '../../../testing/vehicles';
import { RUNTIME_CONFIG } from '../../core/config/runtime-config';
import { LanguageService } from '../../core/language/language.service';
import { MapPage } from './map-page';

const inProgressIncident = createIncident({ status: 'IN_PROGRESS', version: 2 });
const resolvedIncident = createIncident({ status: 'RESOLVED', version: 3 });
const fireEngine = {
  vehicleId: 10,
  radioId: 1,
  typeCode: 'FPT',
  stationId: 1,
  status: 'ON_SITE',
  departedAt: '2026-12-29T13:40:00Z',
  arrivedAt: '2026-12-29T13:52:00Z',
  workCompletedAt: null,
  returnedAt: null,
};
const intervention = {
  id: 5,
  incidentId: 1,
  status: 'ON_SITE',
  validatedAt: '2026-12-29T13:35:00Z',
  vehicles: [fireEngine],
  version: 3,
};
const closureUrl = `${testApiUrl}/incidents/1/closure`;
const cancellationUrl = `${testApiUrl}/incidents/1/cancellation`;

describe('MapPage incident follow-up', () => {
  let stomp: FakeStomp;
  let fixture: ComponentFixture<MapPage>;
  let page: HTMLElement;
  let server: HttpTestingController;

  async function openPage(incidents: object[], interventions: object[] = []): Promise<void> {
    stomp = new FakeStomp();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideTestTranslations(),
        provideFakeTheme(),
        provideFakeKeycloak(createFakeKeycloak('operator')),
        provideFakeStomp(stomp),
        { provide: RUNTIME_CONFIG, useValue: { apiUrl: testApiUrl } },
      ],
    });
    await TestBed.inject(LanguageService).choose('fr');
    stomp.open();
    fixture = TestBed.createComponent(MapPage);
    page = fixture.nativeElement as HTMLElement;
    server = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
    server.expectOne(`${testApiUrl}/stations`).flush([partDieuStation]);
    server.expectOne(`${testApiUrl}/incident-types`).flush([]);
    server.expectOne(`${testApiUrl}/vehicles`).flush([createVehicleResponse()]);
    await answerSituation(incidents, interventions);
  }

  async function answerSituation(incidents: object[], interventions: object[]): Promise<void> {
    const answers = [
      { url: `${testApiUrl}/incidents?status=OPEN`, content: incidents },
      { url: `${testApiUrl}/dispatched-interventions`, content: interventions },
      { url: `${testApiUrl}/interventions?status=PROPOSED`, content: [] },
      { url: `${testApiUrl}/vehicle-orders?status=FAILED`, content: [] },
      { url: `${testApiUrl}/vehicle-crews?status=ACTIVE`, content: [] },
    ];
    for (const { url, content } of answers) {
      for (const request of server.match(url).filter(({ cancelled }) => !cancelled)) {
        request.flush(content);
      }
    }
    await fixture.whenStable();
    fixture.detectChanges();
  }

  async function announce(incidents: object[], interventions: object[]): Promise<void> {
    stomp.receive('/topic/incidents', { type: 'INCIDENT_CHANGED', incidentId: 1 });
    stomp.receive('/topic/interventions', {
      type: 'INTERVENTION_CHANGED',
      interventionId: 5,
      incidentId: 1,
    });
    await answerSituation(incidents, interventions);
  }

  function findButton(label: string): HTMLButtonElement {
    const button = [...page.querySelectorAll('button')].find(
      (candidate) => candidate.textContent.trim() === label,
    );
    if (!button) {
      throw new Error(`No button "${label}"`);
    }
    return button;
  }

  function click(label: string): void {
    findButton(label).click();
    fixture.detectChanges();
  }

  function write(text: string): void {
    const textArea = page.querySelector('textarea');
    if (!textArea) {
      throw new Error('No text area');
    }
    textArea.value = text;
    textArea.dispatchEvent(new Event('input'));
    fixture.detectChanges();
  }

  it('shows the progress of the vehicles, then the closure once everything is finished', async () => {
    await openPage([inProgressIncident], [intervention]);
    expect(page.querySelector('app-incident-list')?.textContent).toContain('sur place');

    click('Voir le suivi');
    const steps = [...page.querySelectorAll('dl div')].map((step) =>
      step.textContent.replaceAll(/\s+/gu, ' ').trim(),
    );
    expect(steps).toEqual(['Départ14:40', 'Sur place14:52']);
    expect(page.querySelector('textarea')).toBeNull();

    await announce(
      [resolvedIncident],
      [
        {
          ...intervention,
          status: 'COMPLETED',
          vehicles: [
            { ...fireEngine, status: 'RETURNING', workCompletedAt: '2026-12-29T14:30:00Z' },
          ],
        },
      ],
    );
    expect(page.querySelector('dl')?.textContent).toContain('15:30');

    write('  Feu éteint ');
    click("Clôturer l'incident");
    const closure = server.expectOne(closureUrl);
    expect(closure.request.body).toEqual({ version: 3, note: 'Feu éteint' });
    await announce([], []);
    expect(page.textContent).not.toContain('Un autre opérateur');
    closure.flush(null, { status: 204, statusText: 'No Content' });
    fixture.detectChanges();

    expect(page.querySelector('[role="status"]')?.textContent).toContain('Incident clos');
  });

  it('closes an incident without a note', async () => {
    await openPage([resolvedIncident], [intervention]);

    click("Clôturer l'incident");
    click("Clôturer l'incident");

    expect(server.expectOne(closureUrl).request.body).toEqual({ version: 3 });
  });

  it('explains why the closure was refused', async () => {
    await openPage([resolvedIncident], [intervention]);
    click("Clôturer l'incident");
    click("Clôturer l'incident");

    server.expectOne(closureUrl).flush(
      {
        title: "L'incident a changé",
        status: 409,
        detail: "L'incident a été modifié entre-temps.",
        code: 'INCIDENT_CHANGED',
      },
      { status: 409, statusText: 'Conflict' },
    );
    fixture.detectChanges();

    expect(page.querySelector('[role="alert"]')?.textContent).toContain("L'incident a changé");
    expect(findButton("Clôturer l'incident").disabled).toBe(false);
  });

  it('cancels a false alarm with a reason', async () => {
    await openPage([createIncident({ status: 'AWAITING_VALIDATION', version: 1 })]);

    click("Annuler l'incident");
    expect(findButton("Confirmer l'annulation").disabled).toBe(true);
    write('Doublon');
    click("Confirmer l'annulation");

    const cancellation = server.expectOne(cancellationUrl);
    expect(cancellation.request.body).toEqual({ version: 1, reason: 'Doublon' });
    cancellation.flush(null, { status: 204, statusText: 'No Content' });
    await announce([], []);
    expect(page.querySelector('[role="status"]')?.textContent).toContain('Incident annulé');
  });

  it('tells that another operator has ended the incident', async () => {
    await openPage([resolvedIncident], [intervention]);
    click("Clôturer l'incident");

    await announce([], []);

    expect(page.textContent).toContain('Un autre opérateur vient de terminer cet incident.');
  });
});
