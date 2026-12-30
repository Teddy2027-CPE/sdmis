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

const awaitingIncident = createIncident({ status: 'AWAITING_VALIDATION', version: 1 });
const fireEngine = { vehicleId: 10, radioId: 1, typeCode: 'FPT', stationId: 1 };
const ladder = { vehicleId: 11, radioId: 3, typeCode: 'EPA', stationId: 1 };
const proposal = {
  id: 5,
  incidentId: awaitingIncident.id,
  firefighterCount: 6,
  vehicles: [
    { ...fireEngine, distanceMeters: 2620 },
    { ...ladder, distanceMeters: 2700 },
  ],
  missingVehicles: [],
  version: 0,
};
const availableVehicles = [
  { ...fireEngine, distanceMeters: 2620, compatible: true },
  { ...ladder, distanceMeters: 2700, compatible: true },
  {
    vehicleId: 12,
    radioId: 6,
    typeCode: 'VTU',
    stationId: 1,
    distanceMeters: 900,
    compatible: false,
  },
];
const incidentsUrl = `${testApiUrl}/incidents?status=OPEN`;
const proposalsUrl = `${testApiUrl}/interventions?status=PROPOSED`;
const unansweredOrdersUrl = `${testApiUrl}/vehicle-orders?status=FAILED`;
const crewsUrl = `${testApiUrl}/vehicle-crews?status=ACTIVE`;
const validationUrl = `${testApiUrl}/interventions/5/validation`;
const availableVehiclesUrl = `${testApiUrl}/incidents/1/available-vehicles`;

function refuse(code: string, title: string): [object, { status: number; statusText: string }] {
  return [
    { title, status: 409, detail: `${title}.`, code },
    { status: 409, statusText: 'Conflict' },
  ];
}

function readText(element: Element | null): string {
  return element?.textContent.replaceAll(/\s+/gu, ' ').trim() ?? '';
}

describe('MapPage vehicle dispatch', () => {
  let stomp: FakeStomp;
  let fixture: ComponentFixture<MapPage>;
  let page: HTMLElement;
  let server: HttpTestingController;
  let unansweredOrders: object[];
  let crews: object[];

  async function openPage(proposals: object[]): Promise<void> {
    stomp = new FakeStomp();
    unansweredOrders = [];
    crews = [];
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
    await answerSituation([awaitingIncident], proposals);
  }

  async function answerSituation(incidents: object[], proposals: object[]): Promise<void> {
    for (const request of server.match(incidentsUrl).filter(({ cancelled }) => !cancelled)) {
      request.flush(incidents);
    }
    for (const request of server.match(unansweredOrdersUrl).filter(({ cancelled }) => !cancelled)) {
      request.flush(unansweredOrders);
    }
    for (const request of server.match(crewsUrl).filter(({ cancelled }) => !cancelled)) {
      request.flush(crews);
    }
    for (const request of server.match(proposalsUrl).filter(({ cancelled }) => !cancelled)) {
      request.flush(proposals);
    }
    await fixture.whenStable();
  }

  async function announceAnotherSituation(incidents: object[], proposals: object[]): Promise<void> {
    stomp.receive('/topic/incidents', { type: 'INCIDENT_CHANGED', incidentId: 1 });
    stomp.receive('/topic/interventions', {
      type: 'INTERVENTION_CHANGED',
      interventionId: 5,
      incidentId: 1,
    });
    await answerSituation(incidents, proposals);
  }

  async function answerAvailableVehicles(vehicles: object[] = availableVehicles): Promise<void> {
    fixture.detectChanges();
    for (const request of server.match(availableVehiclesUrl)) {
      if (!request.cancelled) {
        request.flush(vehicles);
      }
    }
    await fixture.whenStable();
  }

  async function click(label: string): Promise<void> {
    const button = [...page.querySelectorAll('button')].find(
      (candidate) => candidate.textContent.trim() === label,
    );
    if (!button) {
      throw new Error(`No button "${label}"`);
    }
    button.click();
    await Promise.resolve();
    fixture.detectChanges();
  }

  async function toggle(vehicleName: string): Promise<void> {
    const label = [...page.querySelectorAll('app-vehicle-picker label')].find((candidate) =>
      readText(candidate).includes(vehicleName),
    );
    label?.querySelector('input')?.click();
    await fixture.whenStable();
  }

  it('sends the proposed vehicles in one click', async () => {
    await openPage([proposal]);
    expect(page.textContent).toContain('pour 6 pompiers');

    await click('Envoyer 2 véhicules');
    const validation = server.expectOne(validationUrl);
    expect(validation.request.body).toEqual({ version: 0, vehicleIds: [10, 11] });
    validation.flush(null, { status: 204, statusText: 'No Content' });
    await announceAnotherSituation([{ ...awaitingIncident, status: 'IN_PROGRESS' }], []);

    expect(page.querySelector('[role="status"]')?.textContent).toContain('Véhicules engagés');
    expect(page.querySelector('app-proposal-decision')).toBeNull();
  });

  it('explains that another operator was faster', async () => {
    await openPage([proposal]);

    await click('Envoyer 2 véhicules');
    server
      .expectOne(validationUrl)
      .flush(...refuse('PROPOSAL_ALREADY_HANDLED', 'Proposition déjà traitée'));
    await announceAnotherSituation([{ ...awaitingIncident, status: 'IN_PROGRESS' }], []);

    expect(page.querySelector('[role="alert"]')?.textContent).toContain('Proposition déjà traitée');
  });

  it('adjusts the proposal before sending it', async () => {
    await openPage([proposal]);
    await click('Modifier');
    await answerAvailableVehicles();

    await toggle('EPA 3');
    await toggle('VTU 6');
    expect(page.textContent).toContain("Véhicule non prévu pour ce type d'incident");
    await click('Envoyer 2 véhicules');

    expect(server.expectOne(validationUrl).request.body).toEqual({
      version: 0,
      vehicleIds: [10, 12],
    });
  });

  it('refreshes the list when a vehicle was taken in the meantime', async () => {
    await openPage([proposal]);
    await click('Modifier');
    await answerAvailableVehicles();
    await click('Envoyer 2 véhicules');
    server
      .expectOne(validationUrl)
      .flush(...refuse('VEHICLES_UNAVAILABLE', 'Véhicule indisponible'));
    stomp.receive('/topic/vehicles', {
      type: 'VEHICLE_STATUS_CHANGED',
      vehicleId: 10,
      status: 'DISPATCHED',
      version: 1,
    });
    await answerAvailableVehicles(availableVehicles.slice(1));

    expect(page.querySelector('[role="alert"]')?.textContent).toContain('Véhicule indisponible');
    expect(readText(page.querySelector('app-vehicle-picker'))).toContain('EPA 3');
    expect(readText(page.querySelector('app-vehicle-picker'))).not.toContain('FPT 1');
    expect(page.querySelector('button[type="submit"]')?.textContent.trim()).toBe(
      'Envoyer 1 véhicule',
    );
  });

  it('lets the operator choose the vehicles without a proposal', async () => {
    await openPage([]);
    await click('Choisir les véhicules');
    await answerAvailableVehicles();
    expect(page.querySelector<HTMLButtonElement>('button[type="submit"]')?.disabled).toBe(true);

    await toggle('FPT 1');
    await click('Envoyer 1 véhicule');

    const dispatch = server.expectOne({ method: 'POST', url: `${testApiUrl}/interventions` });
    expect(dispatch.request.body).toEqual({ incidentId: 1, incidentVersion: 1, vehicleIds: [10] });
  });

  it('rejects the proposal', async () => {
    await openPage([proposal]);
    await click('Modifier');
    await answerAvailableVehicles();
    await click('Refuser la proposition');
    const rejection = server.expectOne(`${testApiUrl}/interventions/5/rejection`);
    expect(rejection.request.body).toEqual({ version: 0 });
    rejection.flush(null, { status: 204, statusText: 'No Content' });
    await announceAnotherSituation([awaitingIncident], []);

    expect(page.textContent).toContain('Aucune proposition. Choisissez les véhicules à envoyer.');
  });

  it('closes the choice when another operator handles the incident', async () => {
    await openPage([proposal]);
    await click('Modifier');
    await answerAvailableVehicles();
    await announceAnotherSituation([{ ...awaitingIncident, status: 'IN_PROGRESS' }], []);

    expect(page.querySelector('app-dispatch-form')).toBeNull();
    expect(page.textContent).toContain('Un autre opérateur vient de traiter cet incident.');
  });

  it('warns when a vehicle does not answer, until it does', async () => {
    const engagedIncident = { ...awaitingIncident, status: 'IN_PROGRESS' };
    await openPage([proposal]);
    unansweredOrders = [
      { ...fireEngine, incidentId: 1, orderType: 'MISSION_ORDER' },
      { ...ladder, incidentId: 1, orderType: 'CANCELLATION' },
      { ...ladder, incidentId: 99, orderType: 'MISSION_ORDER' },
    ];
    await announceAnotherSituation([engagedIncident], []);

    expect([...page.querySelectorAll('[role="alert"] strong')].map(readText)).toEqual([
      'Ordre de mission sans réponse : FPT 1',
      'Annulation sans réponse : EPA 3',
    ]);

    unansweredOrders = [];
    crews = [];
    await announceAnotherSituation([engagedIncident], []);

    expect(page.querySelector('[role="alert"]')).toBeNull();
  });

  it('confirms the dispatch even when the live update arrives before the answer', async () => {
    await openPage([proposal]);
    await click('Modifier');
    await answerAvailableVehicles();
    await click('Envoyer 2 véhicules');
    const validation = server.expectOne(validationUrl);
    await announceAnotherSituation([{ ...awaitingIncident, status: 'IN_PROGRESS' }], []);
    validation.flush(null, { status: 204, statusText: 'No Content' });
    await fixture.whenStable();

    expect(page.querySelector('[role="status"]')?.textContent).toContain('Véhicules engagés');
    expect(page.textContent).not.toContain('Un autre opérateur');
  });

  it('shows who accepted and lets the operator decide when nobody is left', async () => {
    await openPage([]);
    const crew = {
      assignmentId: 9,
      incidentId: awaitingIncident.id,
      radioId: 1,
      typeCode: 'FPT',
      departed: false,
      minimumSize: 4,
      alertRound: 0,
      complete: false,
      pendingAlertCount: 3,
      missingFirefighterCount: 0,
      members: [{ firefighterId: 27, firstName: 'Camille', lastName: 'Martin' }],
    };
    const inProgress = { ...awaitingIncident, status: 'IN_PROGRESS' };
    crews = [crew];
    await announceAnotherSituation([inProgress], []);
    const crewList = (): string => readText(page.querySelector('app-vehicle-crews'));
    expect(crewList()).toContain('1 sur 4 pompiers Camille Martin');
    expect(crewList()).toContain('Alertés, en attente');
    expect(crewList()).not.toContain('Relancer');

    crews = [{ ...crew, departed: true }];
    await announceAnotherSituation([inProgress], []);
    expect(crewList()).toContain('Parti incomplet');

    crews = [{ ...crew, pendingAlertCount: 0, missingFirefighterCount: 3 }];
    await announceAnotherSituation([inProgress], []);
    expect(crewList()).toContain('Plus aucun pompier disponible pour FPT 1');
    await click('Relancer les alertes');
    const resend = server.expectOne(`${testApiUrl}/vehicle-crews/9/alert-rounds`);
    expect(resend.request.body).toEqual({ alertRound: 0 });
    resend.flush(...refuse('CREW_CHANGED', "L'équipage a changé"));
    await fixture.whenStable();
    expect(page.textContent).toContain("L'équipage a changé");

    await click("Accepter l'équipage réduit");
    server
      .expectOne(`${testApiUrl}/vehicle-crews/9/reduced-crew`)
      .flush(null, { status: 204, statusText: 'No Content' });
    crews = [{ ...crew, pendingAlertCount: 0, complete: true }];
    await announceAnotherSituation([inProgress], []);
    expect(crewList()).toContain('Réduit, accepté');
    expect(page.textContent).toContain('Équipage réduit accepté');
  });
});
