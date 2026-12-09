import { Injectable, inject } from '@angular/core';
import { BehaviorSubject, EMPTY, catchError, map, switchMap, timer } from 'rxjs';
import { ApiService } from './api.service';
import { AuthService } from './auth.service';

@Injectable({ providedIn: 'root' })
export class NotificationStore {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly count = new BehaviorSubject(0);
  readonly unread$ = this.count.asObservable();

  poll() {
    return this.auth.user$.pipe(
      switchMap((user) => {
        if (user) return timer(0, 30_000).pipe(switchMap(() => this.fetch()));
        this.count.next(0);
        return EMPTY;
      }),
    );
  }

  fetch() {
    return this.api.get<{ count: number }>('/notifications/unread-count').pipe(
      map((r) => { this.count.next(r.count); return r.count; }),
      catchError(() => EMPTY),
    );
  }
}
