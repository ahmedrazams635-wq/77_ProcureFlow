import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthService } from './auth.service';

describe('AuthService', () => {
  let auth: AuthService;
  let http: HttpTestingController;
  const response = { accessToken: 't1', user: { id: 1, role: 'EMPLOYEE' } };

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    auth = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());

  it('keeps the token in memory after login', () => {
    auth.login('a@b.example', 'pw').subscribe();
    http.expectOne('/api/v1/auth/login').flush(response);
    expect(auth.token).toBe('t1');
    expect(auth.hasRole('EMPLOYEE')).toBeTrue();
    expect(auth.hasRole('ADMIN')).toBeFalse();
  });

  it('shares a single refresh between concurrent callers', () => {
    auth.refresh().subscribe();
    auth.refresh().subscribe();
    const request = http.expectOne('/api/v1/auth/refresh');
    expect(request.request.headers.has('X-Requested-With')).toBeTrue();
    request.flush(response);
  });
});
