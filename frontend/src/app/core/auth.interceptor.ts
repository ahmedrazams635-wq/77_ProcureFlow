import { HttpErrorResponse, HttpInterceptorFn, HttpRequest } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, switchMap, throwError } from 'rxjs';
import { AuthService } from './auth.service';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (request.url.includes('/auth/')) return next(request);

  const authorised = (r: HttpRequest<unknown>) =>
    auth.token ? r.clone({ setHeaders: { Authorization: `Bearer ${auth.token}` } }) : r;

  return next(authorised(request)).pipe(
    catchError((error: HttpErrorResponse) => {
      if (error.status !== 401 || !auth.user) return throwError(() => error);
      return auth.refresh().pipe(
        catchError((refreshError) => {
          auth.clear();
          void router.navigate(['/login']);
          return throwError(() => refreshError);
        }),
        switchMap(() => next(authorised(request))),
      );
    }),
  );
};
