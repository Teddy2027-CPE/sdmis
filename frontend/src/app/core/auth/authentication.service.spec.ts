import { TestBed } from '@angular/core/testing';
import {
  FakeKeycloak,
  createFakeKeycloak,
  provideFakeKeycloak,
} from '../../../testing/fake-keycloak';
import { provideTestTranslations } from '../../../testing/translations';
import { InvalidDtoError } from '../api/dto';
import { AuthenticationService } from './authentication.service';

describe('AuthenticationService', () => {
  let keycloak: FakeKeycloak;
  let authentication: AuthenticationService;

  beforeEach(() => {
    keycloak = createFakeKeycloak('operator');
    TestBed.configureTestingModule({
      providers: [provideTestTranslations(), provideFakeKeycloak(keycloak)],
    });
    authentication = TestBed.inject(AuthenticationService);
  });

  it('signs in with PKCE and in the current language', async () => {
    await authentication.start();

    expect(keycloak.init).toHaveBeenCalledWith(
      expect.objectContaining({ onLoad: 'login-required', pkceMethod: 'S256', locale: 'fr' }),
    );
  });

  it('exposes the short name and the roles of the user', async () => {
    await authentication.start();

    expect(authentication.user()?.displayName).toBe('L. Martin');
    expect(authentication.hasAnyRole(['operator', 'administrator'])).toBe(true);
    expect(authentication.hasAnyRole(['administrator'])).toBe(false);
  });

  it('uses the username when the name is incomplete', async () => {
    keycloak.tokenParsed.family_name = '';

    await authentication.start();

    expect(authentication.user()?.displayName).toBe('lmartin');
  });

  it('reports a failed sign-in', async () => {
    vi.spyOn(console, 'error').mockReturnValue();
    keycloak.init.mockRejectedValue(new Error('unreachable'));

    await authentication.start();

    expect(authentication.hasSignInFailed()).toBe(true);
    expect(authentication.user()).toBeNull();
  });

  it('refuses a token without username', async () => {
    const consoleError = vi.spyOn(console, 'error').mockReturnValue();
    Object.assign(keycloak.tokenParsed, { preferred_username: undefined });

    await authentication.start();

    expect(authentication.hasSignInFailed()).toBe(true);
    expect(consoleError).toHaveBeenCalledWith('Sign-in failed', expect.any(InvalidDtoError));
  });

  it('refreshes the token before giving it', async () => {
    keycloak.updateToken.mockImplementation(async () => {
      keycloak.token = 'refreshed-token';
      return true;
    });

    await expect(authentication.getValidToken()).resolves.toBe('refreshed-token');
  });
});
