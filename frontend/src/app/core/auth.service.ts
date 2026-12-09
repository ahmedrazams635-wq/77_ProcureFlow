import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { BehaviorSubject, Observable, catchError, finalize, map, of, shareReplay, tap } from 'rxjs';
import { AuthResponse, Role, User } from './models';

/** The access token lives only in memory; the refresh token is an HttpOnly cookie the app cannot read. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly userSubject = new BehaviorSubject<User | null>(null);
  private refreshing: Observable<AuthResponse> | null = null;
  private readonly options = { headers: new HttpHeaders({ 'X-Requested-With': 'ProcureFlow' }) };
  readonly user$ = this.userSubject.asObservable();
  token: string | null = null;

  get user(): User | null { return this.userSubject.value; }

  hasRole(...roles: Role[]): boolean { return !!this.user && roles.includes(this.user.role); }

  login(email: string, password: string): Observable<User> {
    return this.http.post<AuthResponse>('/api/v1/auth/login', { email, password }).pipe(map((r) => this.accept(r)));
  }

  /** Concurrent callers share one refresh, because each refresh token can be used only once. */
  refresh(): Observable<AuthResponse> {
    this.refreshing ??= this.http.post<AuthResponse>('/api/v1/auth/refresh', {}, this.options).pipe(
      tap((r) => this.accept(r)),
      finalize(() => (this.refreshing = null)),
      shareReplay(1),
    );
    return this.refreshing;
  }

  restore(): Observable<unknown> { return this.refresh().pipe(catchError(() => of(null))); }

  logout(): Observable<unknown> {
    return this.http.post('/api/v1/auth/logout', {}, this.options).pipe(finalize(() => this.clear()));
  }

  clear(): void {
    this.token = null;
    this.userSubject.next(null);
  }

  private accept(response: AuthResponse): User {
    this.token = response.accessToken;
    this.userSubject.next(response.user);
    return response.user;
  }
}
