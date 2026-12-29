import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthenticationService } from './authentication.service';
import { Role } from './role';

export function requireAnyRole(roles: readonly Role[]): CanActivateFn {
  return () => inject(AuthenticationService).hasAnyRole(roles) || inject(Router).parseUrl('/');
}
