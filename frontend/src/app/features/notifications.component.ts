import { DatePipe } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { Notice, Page } from '../core/models';
import { NotificationStore } from '../core/notification.store';

@Component({
  standalone: true,
  imports: [DatePipe, RouterLink],
  template: `
    <h1>Notifications</h1>
    <p><button class="secondary" (click)="readAll()">Mark all as read</button></p>
    <section class="card" aria-live="polite">
      @for (n of items; track n.id) {
        <p [class.muted]="n.read">@if (!n.read) { <strong>New · </strong> }
          <a [routerLink]="n.link ?? '/'">{{ n.message }}</a> <small>{{ n.createdAt | date: 'short' }}</small>
          <button class="secondary" (click)="toggle(n)">{{ n.read ? 'Mark unread' : 'Mark read' }}</button></p>
      } @empty { <p class="muted">No notifications.</p> }
    </section>`,
})
export class NotificationsComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly store = inject(NotificationStore);
  items: Notice[] = [];

  ngOnInit() { this.load(); }

  load() {
    this.api.get<Page<Notice>>('/notifications', { size: 50 }).subscribe((p) => (this.items = p.content));
    this.store.fetch().subscribe();
  }

  toggle(n: Notice) { this.api.patch(`/notifications/${n.id}?read=${!n.read}`).subscribe(() => this.load()); }

  readAll() { this.api.post('/notifications/read-all').subscribe(() => this.load()); }
}
