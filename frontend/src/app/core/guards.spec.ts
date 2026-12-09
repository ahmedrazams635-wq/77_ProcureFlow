import { TestBed } from '@angular/core/testing';
import { UrlTree, provideRouter } from '@angular/router';
import { AuthService } from './auth.service';
import { withRole } from './guards';

describe('withRole', () => {
  const run = (allowed: boolean) => {
    TestBed.configureTestingModule({ providers: [provideRouter([]), { provide: AuthService, useValue: { hasRole: () => allowed } }] });
    return TestBed.runInInjectionContext(() => withRole('ADMIN')({} as never, {} as never));
  };

  it('allows a matching role', () => expect(run(true)).toBeTrue());
  it('redirects other roles', () => expect(run(false)).toBeInstanceOf(UrlTree));
});
