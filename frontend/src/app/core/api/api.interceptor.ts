import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { from, switchMap } from 'rxjs';
import { AuthenticationService } from '../auth/authentication.service';
import { RUNTIME_CONFIG } from '../config/runtime-config';
import { LanguageService } from '../language/language.service';

export const apiInterceptor: HttpInterceptorFn = (request, next) => {
  if (!request.url.startsWith(`${inject(RUNTIME_CONFIG).apiUrl}/`)) {
    return next(request);
  }
  const language = inject(LanguageService).current();
  return from(inject(AuthenticationService).getValidToken()).pipe(
    switchMap((token) =>
      next(
        request.clone({
          setHeaders: { Authorization: `Bearer ${token}`, 'Accept-Language': language },
        }),
      ),
    ),
  );
};
