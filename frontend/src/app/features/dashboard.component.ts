import { DecimalPipe } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Order, Page, Requisition } from '../core/models';
import { errorMessage, label } from '../core/rules';
import { StatusBadgeComponent } from '../shared/ui';

type Row = Record<string, any>;

@Component({
  standalone: true,
  imports: [DecimalPipe, RouterLink, StatusBadgeComponent],
  template: `
    <h1>Dashboard</h1>
    @if (error) { <p class="error" role="alert">{{ error }}</p> }
    @if (auth.hasRole('ADMIN', 'PROCUREMENT_MANAGER', 'DEPARTMENT_MANAGER')) {
      <div class="grid">
        <section class="card"><h2>Spend (12 months)</h2><div class="stat">{{ totalSpend | number: '1.0-0' }}</div></section>
        <section class="card"><h2>Pending approvals</h2><div class="stat">{{ pendingCount }}</div></section>
        <section class="card"><h2>Low stock items</h2><div class="stat">{{ lowStock }}</div></section>
      </div>
      <div class="grid">
        <section class="card"><h2>Spend by department</h2>
          @for (d of departments; track d['code']) {
            <div>{{ d['department'] }} — {{ d['spend'] | number: '1.0-0' }} of {{ d['budget'] | number: '1.0-0' }}
              <div class="bar" [style.width.%]="share(d)"></div></div>
          }
        </section>
        <section class="card"><h2>Orders by status</h2>
          @for (s of statuses; track s['status']) { <p><pf-status [value]="s['status']" /> {{ s['orders'] }}</p> } @empty { <p class="muted">No orders.</p> }
        </section>
        <section class="card"><h2>Supplier performance</h2>
          @for (s of suppliers; track s['supplier']) { <p>{{ s['supplier'] }} · rating {{ s['average_rating'] ?? '–' }} · defects {{ s['defect_percent'] ?? 0 }}%</p> }
        </section>
      </div>
    }
    @if (queue.length) {
      <section class="card"><h2>Waiting for your approval</h2>
        @for (r of queue; track r.id) { <p><a [routerLink]="['/requisitions', r.id]">{{ r.number }}</a> {{ r.title }} — {{ r.total | number: '1.2-2' }}</p> }
      </section>
    }
    @if (orders.length) {
      <section class="card"><h2>Recent purchase orders</h2>
        @for (o of orders; track o.id) { <p><a [routerLink]="['/orders', o.id]">{{ o.number }}</a> <pf-status [value]="o.status" /></p> }
      </section>
    }`,
})
export class DashboardComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly auth = inject(AuthService);
  departments: Row[] = [];
  statuses: Row[] = [];
  suppliers: Row[] = [];
  queue: Requisition[] = [];
  orders: Order[] = [];
  totalSpend = 0;
  pendingCount = 0;
  lowStock = 0;
  error = '';
  readonly text = label;

  ngOnInit() {
    const fail = (e: unknown) => (this.error = errorMessage(e));
    if (this.auth.hasRole('ADMIN', 'PROCUREMENT_MANAGER', 'DEPARTMENT_MANAGER')) {
      const report = (type: string) => this.api.get<Row[]>(`/reports/${type}`);
      forkJoin({ spend: report('SPEND_BY_DEPARTMENT'), status: report('ORDER_STATUS'), pending: report('PENDING_APPROVALS'), suppliers: report('SUPPLIER_PERFORMANCE'), stock: report('INVENTORY') })
        .subscribe({
          next: (r) => {
            this.departments = r.spend;
            this.statuses = r.status;
            this.suppliers = r.suppliers.slice(0, 5);
            this.totalSpend = r.spend.reduce((sum, d) => sum + Number(d['spend']), 0);
            this.pendingCount = r.pending.reduce((sum, d) => sum + Number(d['requisitions']), 0);
            this.lowStock = r.stock.filter((i) => i['low_stock']).length;
          },
          error: fail,
        });
    }
    if (!this.auth.hasRole('SUPPLIER')) this.api.get<Requisition[]>('/requisitions/approvals').subscribe({ next: (q) => (this.queue = q), error: fail });
    if (!this.auth.hasRole('EMPLOYEE')) this.api.get<Page<Order>>('/orders', { size: 5 }).subscribe({ next: (p) => (this.orders = p.content), error: fail });
  }

  share(d: Row) { return Math.min(100, (Number(d['spend']) / (Number(d['budget']) || 1)) * 100); }
}
