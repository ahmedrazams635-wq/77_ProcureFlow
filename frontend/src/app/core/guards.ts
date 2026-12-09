import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';
import { Role } from './models';

export const signedIn: CanActivateFn = (_route, state) =>
  inject(AuthService).user ? true : inject(Router).createUrlTree(['/login'], { queryParams: { next: state.url } });

/** UX only: the API enforces the same rules on every request. */
export const withRole = (...roles: Role[]): CanActivateFn => () =>
  inject(AuthService).hasRole(...roles) ? true : inject(Router).createUrlTree(['/']);
