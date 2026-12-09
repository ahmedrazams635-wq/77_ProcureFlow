import { AsyncPipe } from '@angular/common';
import { Component, OnDestroy, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { Subscription } from 'rxjs';
import { AuthService } from './core/auth.service';
import { Role } from './core/models';
import { NotificationStore } from './core/notification.store';
import { label } from './core/rules';

const ALL: Role[] = ['ADMIN', 'PROCUREMENT_MANAGER', 'DEPARTMENT_MANAGER', 'EMPLOYEE', 'SUPPLIER'];

export const MENU: { path: string; title: string; roles: Role[] }[] = [
  { path: '/', title: 'Dashboard', roles: ALL },
  { path: '/requisitions', title: 'Requisitions', roles: ['ADMIN', 'PROCUREMENT_MANAGER', 'DEPARTMENT_MANAGER', 'EMPLOYEE'] },
  { path: '/orders', title: 'Purchase orders', roles: ['ADMIN', 'PROCUREMENT_MANAGER', 'DEPARTMENT_MANAGER', 'SUPPLIER'] },
  { path: '/suppliers', title: 'Suppliers', roles: ALL },
  { path: '/inventory', title: 'Inventory', roles: ['ADMIN', 'PROCUREMENT_MANAGER', 'DEPARTMENT_MANAGER'] },
  { path: '/invoices', title: 'Invoices', roles: ['ADMIN', 'PROCUREMENT_MANAGER', 'SUPPLIER'] },
  { path: '/reports', title: 'Reports', roles: ['ADMIN', 'PROCUREMENT_MANAGER', 'DEPARTMENT_MANAGER'] },
  { path: '/users', title: 'Users', roles: ['ADMIN'] },
  { path: '/departments', title: 'Departments', roles: ['ADMIN'] },
  { path: '/audit', title: 'Audit log', roles: ['ADMIN'] },
];

@Component({
  selector: 'pf-root',
  standalone: true,
  imports: [AsyncPipe, RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    @if (auth.user$ | async; as user) {
      <a class="skip" href="#content">Skip to content</a>
      <div class="shell">
        <nav aria-label="Main">
          <strong>ProcureFlow</strong>
          <small>{{ user.fullName }} · {{ text(user.role) }}</small>
          @for (item of menu; track item.path) {
            @if (item.roles.includes(user.role)) {
              <a [routerLink]="item.path" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: item.path === '/' }">{{ item.title }}</a>
            }
          }
          <a routerLink="/notifications" routerLinkActive="active">Notifications ({{ store.unread$ | async }})</a>
          <button type="button" class="secondary" (click)="logout()">Sign out</button>
        </nav>
        <main id="content"><router-outlet /></main>
      </div>
    } @else { <router-outlet /> }`,
})
export class AppComponent implements OnDestroy {
  readonly auth = inject(AuthService);
  readonly store = inject(NotificationStore);
  private readonly router = inject(Router);
  private readonly polling: Subscription = this.store.poll().subscribe();
  readonly menu = MENU;
  readonly text = label;

  logout() { this.auth.logout().subscribe({ complete: () => void this.router.navigate(['/login']) }); }

  ngOnDestroy() { this.polling.unsubscribe(); }
}
