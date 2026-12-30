import { Injectable, inject, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { parseDto } from '../api/dto';
import { LanguageService } from '../language/language.service';
import { Role } from './role';
import { Token, tokenSchema } from './token.dto';

const minimumTokenValidityInSeconds = 30;

export interface AuthenticatedUser {
  readonly displayName: string;
  readonly roles: readonly string[];
}

@Injectable({ providedIn: 'root' })
export class AuthenticationService {
  private readonly keycloak = inject(Keycloak);
  private readonly language = inject(LanguageService);
  private readonly authenticatedUser = signal<AuthenticatedUser | null>(null);
  private readonly signInFailed = signal(false);

  readonly user = this.authenticatedUser.asReadonly();
  readonly hasSignInFailed = this.signInFailed.asReadonly();

  async start(options: { signInRequired: boolean }): Promise<void> {
    try {
      const isSignedIn = await this.keycloak.init({
        onLoad: options.signInRequired ? 'login-required' : 'check-sso',
        pkceMethod: 'S256',
        checkLoginIframe: false,
        locale: this.language.current(),
      });
      if (!isSignedIn) {
        return;
      }
      const token = parseDto(tokenSchema, this.keycloak.tokenParsed, 'the Keycloak token');
      this.authenticatedUser.set(toAuthenticatedUser(token));
    } catch (error) {
      console.error('Sign-in failed', error);
      this.signInFailed.set(true);
    }
  }

  hasAnyRole(roles: readonly Role[]): boolean {
    const userRoles = this.user()?.roles ?? [];
    return roles.some((role) => userRoles.includes(role));
  }

  async getValidToken(): Promise<string | undefined> {
    await this.keycloak.updateToken(minimumTokenValidityInSeconds);
    return this.keycloak.token;
  }

  async signOut(): Promise<void> {
    await this.keycloak.logout({ redirectUri: document.baseURI });
  }
}

function toAuthenticatedUser(token: Token): AuthenticatedUser {
  const { given_name: firstName, family_name: lastName } = token;
  const displayName =
    firstName && lastName ? `${firstName.charAt(0)}. ${lastName}` : token.preferred_username;
  return { displayName, roles: token.realm_access.roles };
}
