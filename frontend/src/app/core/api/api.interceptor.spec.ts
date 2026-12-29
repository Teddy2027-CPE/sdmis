import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { createFakeKeycloak, provideFakeKeycloak } from '../../../testing/fake-keycloak';
import { provideTestTranslations } from '../../../testing/translations';
import { RUNTIME_CONFIG } from '../config/runtime-config';
import { apiInterceptor } from './api.interceptor';

const apiUrl = 'https://api.example.test/api/v1';

describe('apiInterceptor', () => {
  let http: HttpClient;
  let server: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([apiInterceptor])),
        provideHttpClientTesting(),
        provideTestTranslations(),
        provideFakeKeycloak(createFakeKeycloak('operator')),
        { provide: RUNTIME_CONFIG, useValue: { apiUrl } },
      ],
    });
    http = TestBed.inject(HttpClient);
    server = TestBed.inject(HttpTestingController);
  });

  it('adds the token and the language to API requests', async () => {
    http.get(`${apiUrl}/vehicle-types`).subscribe();

    const { request } = await vi.waitFor(() => server.expectOne(`${apiUrl}/vehicle-types`));

    expect(request.headers.get('Authorization')).toBe('Bearer access-token');
    expect(request.headers.get('Accept-Language')).toBe('fr');
  });

  it('never sends the token to another site', () => {
    const otherAddress = 'https://api-adresse.data.gouv.fr/search';
    http.get(otherAddress).subscribe();

    const { request } = server.expectOne(otherAddress);

    expect(request.headers.has('Authorization')).toBe(false);
  });
});
