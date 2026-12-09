import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { OrderDetail, Page, RequisitionDetail, Supplier } from '../core/models';
import { label } from '../core/rules';
import { DetailBase } from '../shared/detail.base';
import { StatusBadgeComponent } from '../shared/ui';

@Component({
  standalone: true,
  imports: [DatePipe, DecimalPipe, FormsModule, RouterLink, StatusBadgeComponent],
  template: `
    @if (error) { <p class="error" role="alert">{{ error }}</p> }
    @if (data; as r) {
      <h1>{{ r.summary.number }} {{ r.summary.title }} <pf-status [value]="r.summary.status" /></h1>
      <section class="card">
        <p>{{ r.justification }}</p>
        <p class="muted">Total {{ r.summary.total | number: '1.2-2' }} · Department budget remaining {{ r.departmentBudgetRemaining | number: '1.2-2' }}</p>
        <div class="scroll"><table><thead><tr><th>SKU</th><th>Description</th><th>Qty</th><th>Est. price</th></tr></thead><tbody>
          @for (i of r.items; track $index) { <tr><td>{{ i.sku }}</td><td>{{ i.description }}</td><td>{{ i.quantity }}</td><td>{{ i.estimatedUnitPrice | number: '1.2-2' }}</td></tr> }
        </tbody></table></div>
        @if (mine) {
          <div class="row">
            @if (['DRAFT', 'REJECTED'].includes(r.summary.status)) {
              <button [disabled]="busy" (click)="act('submit')">Submit for approval</button>
              <a [routerLink]="['/requisitions', id, 'edit']">Edit</a>
            }
            @if (!['CANCELLED', 'ORDERED'].includes(r.summary.status)) { <button class="danger" [disabled]="busy" (click)="act('cancel')">Cancel requisition</button> }
          </div>
        }
      </section>
      @if (r.canDecide) {
        <section class="card"><h2>Your decision</h2>
          <label>Comment (required to reject) <textarea [(ngModel)]="comment" maxlength="500"></textarea></label>
          <div class="row"><button [disabled]="busy" (click)="decide(true)">Approve</button>
            <button class="danger" [disabled]="busy || !comment.trim()" (click)="decide(false)">Reject</button></div>
        </section>
      }
      <section class="card"><h2>Approval history</h2>
        @for (a of r.approvals; track $index) { <p>Round {{ a.round }}, level {{ a.level }} ({{ text(a.requiredRole) }}): <pf-status [value]="a.decision" /> {{ a.comment }} {{ a.decidedAt | date: 'medium' }}</p> }
        @empty { <p class="muted">Not submitted yet.</p> }
      </section>
      @if (r.summary.status === 'APPROVED' && auth.hasRole('ADMIN', 'PROCUREMENT_MANAGER')) {
        <section class="card"><h2>Create purchase order</h2>
          <div class="row"><label>Approved supplier <select [(ngModel)]="supplierId">
              @for (s of suppliers; track s.id) { <option [ngValue]="s.id">{{ s.name }}</option> }
            </select></label>
            <label>Expected date <input type="date" [(ngModel)]="expectedDate"></label></div>
          @for (p of prices; track p.sku) {
            <div class="row"><strong>{{ p.sku }}</strong><label>Unit price <input type="number" min="0" step="0.01" [(ngModel)]="p.unitPrice"></label>
              <label>Tax % <input type="number" min="0" max="100" [(ngModel)]="p.taxRate"></label></div>
          }
          <p><button [disabled]="!supplierId || busy" (click)="createOrder()">Create order</button></p>
        </section>
      }
    }`,
})
export class RequisitionDetailComponent extends DetailBase<RequisitionDetail> implements OnInit {
  private readonly router = inject(Router);
  protected readonly path = '/requisitions';
  readonly text = label;
  comment = '';
  suppliers: Supplier[] = [];
  supplierId: number | null = null;
  expectedDate = '';
  prices: { sku: string; unitPrice: number; taxRate: number }[] = [];

  get mine() { return this.data?.summary.requesterId === this.auth.user?.id || this.auth.hasRole('ADMIN'); }

  ngOnInit() {
    this.load();
    if (this.auth.hasRole('ADMIN', 'PROCUREMENT_MANAGER'))
      this.api.get<Page<Supplier>>('/suppliers', { status: 'APPROVED', size: 100 }).subscribe((p) => (this.suppliers = p.content));
  }

  override load() {
    this.api.get<RequisitionDetail>(`/requisitions/${this.id}`).subscribe({
      next: (d) => { this.data = d; this.prices = d.items.map((i) => ({ sku: i.sku, unitPrice: i.estimatedUnitPrice, taxRate: 0 })); },
      error: (e) => this.fail(e),
    });
  }

  act(action: 'submit' | 'cancel') { this.run(this.api.post(`/requisitions/${this.id}/${action}`, { version: this.data!.summary.version })); }

  decide(approve: boolean) {
    this.run(this.api.post(`/requisitions/${this.id}/decision`, { approve, comment: this.comment, version: this.data!.summary.version }));
  }

  createOrder() {
    this.api.post<OrderDetail>('/orders', { requisitionId: this.id, supplierId: this.supplierId, expectedDate: this.expectedDate || null, prices: this.prices })
      .subscribe({ next: (o) => void this.router.navigate(['/orders', o.summary.id]), error: (e) => this.fail(e) });
  }
}
