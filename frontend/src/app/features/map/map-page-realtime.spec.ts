import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { createFakeKeycloak, provideFakeKeycloak } from '../../../testing/fake-keycloak';
import { FakeStomp, provideFakeStomp } from '../../../testing/fake-stomp';
import { provideTestTranslations } from '../../../testing/translations';
import { provideFakeTheme } from '../../../testing/fake-theme';
import { createIncident, houseFire } from '../../../testing/incidents';
import { createVehicleResponse, partDieuStation } from '../../../testing/vehicles';
import { RUNTIME_CONFIG } from '../../core/config/runtime-config';
import { LanguageService } from '../../core/language/language.service';
import { MapPage } from './map-page';

const apiUrl = 'https://api.example.test/api/v1';

describe('MapPage in real time', () => {
  let stomp: FakeStomp;
  let page: ComponentFixture<MapPage>;
  let server: HttpTestingController;

  function readPage(): string {
    return (page.nativeElement as HTMLElement).textContent.replaceAll(' ', ' ');
  }

  beforeEach(async () => {
    stomp = new FakeStomp();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideTestTranslations(),
        provideFakeTheme(),
        provideFakeKeycloak(createFakeKeycloak('operator')),
        provideFakeStomp(stomp),
        { provide: RUNTIME_CONFIG, useValue: { apiUrl } },
      ],
    });
    await TestBed.inject(LanguageService).choose('fr');
    page = TestBed.createComponent(MapPage);
    server = TestBed.inject(HttpTestingController);
    page.detectChanges();
    server.expectOne(`${apiUrl}/stations`).flush([partDieuStation]);
    server.expectOne(`${apiUrl}/incident-types`).flush([houseFire]);
    server.expectOne(`${apiUrl}/incidents?status=OPEN`).flush([]);
    server.expectOne(`${apiUrl}/vehicle-orders?status=FAILED`).flush([]);
    server.expectOne(`${apiUrl}/vehicle-crews?status=ACTIVE`).flush([]);
    server.expectOne(`${apiUrl}/dispatched-interventions`).flush([]);
    server.expectOne(`${apiUrl}/interventions?status=PROPOSED`).flush([]);
    stomp.open();
    server.expectOne(`${apiUrl}/incidents?status=OPEN`).flush([]);
    server.expectOne(`${apiUrl}/vehicle-orders?status=FAILED`).flush([]);
    server.expectOne(`${apiUrl}/vehicle-crews?status=ACTIVE`).flush([]);
    server.expectOne(`${apiUrl}/dispatched-interventions`).flush([]);
    server.expectOne(`${apiUrl}/interventions?status=PROPOSED`).flush([]);
    server.expectOne(`${apiUrl}/vehicles`).flush([createVehicleResponse()]);
    await page.whenStable();
  });

  it('shows the stations and the vehicles', () => {
    expect(readPage()).toContain('Lyon Part-Dieu');
    expect(readPage()).toContain('FPT 1');
    expect(readPage()).toContain('Véhicules disponibles : 1 sur 1');
  });

  it('follows a status change', async () => {
    stomp.receive('/topic/vehicles', {
      type: 'VEHICLE_STATUS_CHANGED',
      vehicleId: 10,
      status: 'UNAVAILABLE',
      version: 1,
    });
    await page.whenStable();

    expect(readPage()).toContain('Véhicules disponibles : 0 sur 1');
  });

  it('adds a vehicle that leaves its station before the ones already shown', async () => {
    stomp.close();
    stomp.open();
    server
      .expectOne(`${apiUrl}/vehicles`)
      .flush([createVehicleResponse({ id: 9, radioId: 9 }), createVehicleResponse()]);
    await page.whenStable();

    expect(readPage()).toContain('FPT 9');
    expect(readPage()).toContain('FPT 1');
  });

  it('shows an incident reported by someone else', async () => {
    stomp.receive('/topic/incidents', { type: 'INCIDENT_CHANGED', incidentId: 1 });
    server.expectOne(`${apiUrl}/incidents?status=OPEN`).flush([createIncident()]);
    await page.whenStable();

    expect(readPage()).toContain("Incendie d'habitation");
  });

  it('shows the proposal under its incident', async () => {
    stomp.receive('/topic/incidents', { type: 'INCIDENT_CHANGED', incidentId: 1 });
    server.expectOne(`${apiUrl}/incidents?status=OPEN`).flush([createIncident()]);
    await page.whenStable();
    expect(readPage()).toContain('Proposition en calcul');

    stomp.receive('/topic/interventions', {
      type: 'INTERVENTION_CHANGED',
      interventionId: 5,
      incidentId: 1,
    });
    server.expectOne(`${apiUrl}/vehicle-orders?status=FAILED`).flush([]);
    server.expectOne(`${apiUrl}/vehicle-crews?status=ACTIVE`).flush([]);
    server.expectOne(`${apiUrl}/dispatched-interventions`).flush([]);
    server.expectOne(`${apiUrl}/interventions?status=PROPOSED`).flush([
      {
        id: 5,
        incidentId: 1,
        firefighterCount: 4,
        vehicles: [
          {
            vehicleId: 10,
            radioId: 1,
            typeCode: 'FPT',
            stationId: partDieuStation.id,
            distanceMeters: 2620,
          },
        ],
        missingVehicles: [{ vehicleTypeCode: 'EPA', quantity: 1 }],
        version: 0,
      },
    ]);
    await page.whenStable();

    const summary = page.nativeElement as HTMLElement;
    expect(summary.querySelector('app-proposal-summary')?.textContent).toMatch(
      /FPT\s1\s*Lyon Part-Dieu\s*2,6\skm/u,
    );
    expect(readPage()).toContain('Il manque 1 échelle');
    expect(summary.querySelector('.canvas app-vehicle-tag.proposed')).not.toBeNull();
  });

  it('loads the vehicles again after a reconnection', () => {
    stomp.close();
    stomp.open();

    expect(server.match(`${apiUrl}/vehicles`)).toHaveLength(1);
  });
});
