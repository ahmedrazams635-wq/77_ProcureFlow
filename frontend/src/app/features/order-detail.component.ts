import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { InvoiceDetail, OrderDetail } from '../core/models';
import { label, totals } from '../core/rules';
import { DetailBase } from '../shared/detail.base';
import { StatusBadgeComponent } from '../shared/ui';

interface ReceiveRow { orderItemId: number; sku: string; open: number; accepted: number; damaged: number; rejected: number; reason: string; }
interface BillRow { orderItemId: number; sku: string; quantity: number; unitPrice: number; taxRate: number; }

@Component({
  standalone: true,
  imports: [DatePipe, DecimalPipe, FormsModule, StatusBadgeComponent],
  template: `
    @if (error) { <p class="error" role="alert">{{ error }}</p> }
    @if (data; as o) {
      <h1>{{ o.summary.number }} <pf-status [value]="o.summary.status" /></h1>
      <section class="card"><p>{{ o.supplierName }} · expected {{ o.summary.expectedDate | date }}</p>
        <div class="scroll"><table><thead><tr><th>SKU</th><th>Description</th><th>Ordered</th><th>Received</th><th>Price</th><th>Tax %</th></tr></thead><tbody>
          @for (i of o.items; track i.id) { <tr><td>{{ i.sku }}</td><td>{{ i.description }}</td><td>{{ i.quantity }}</td><td>{{ i.receivedQuantity }}</td><td>{{ i.unitPrice | number: '1.2-2' }}</td><td>{{ i.taxRate }}</td></tr> }
        </tbody></table></div>
        <p>Subtotal {{ o.subtotal | number: '1.2-2' }} · Tax {{ o.taxTotal | number: '1.2-2' }} · <strong>Total {{ o.summary.total | number: '1.2-2' }}</strong></p>
        <div class="row">
          @for (s of o.allowedTransitions; track s) { <button [disabled]="busy" (click)="setStatus(s)">Mark {{ text(s) }}</button> }
          <button class="secondary" (click)="pdf()">Download PDF</button>
        </div>
      </section>
      @if (canReceive) {
        <section class="card"><h2>Record goods receipt</h2>
          @for (r of receiveRows; track r.orderItemId) {
            <div class="row"><strong>{{ r.sku }} ({{ r.open }} open)</strong>
              <label>Accepted <input type="number" min="0" [max]="r.open" [(ngModel)]="r.accepted"></label>
              <label>Damaged <input type="number" min="0" [(ngModel)]="r.damaged"></label>
              <label>Rejected <input type="number" min="0" [(ngModel)]="r.rejected"></label>
              <label>Reason <input [(ngModel)]="r.reason" maxlength="300"></label></div>
          }
          <label>Note <input [(ngModel)]="note" maxlength="500"></label>
          <p><button [disabled]="busy" (click)="receive()">Save receipt</button></p>
        </section>
      }
      <section class="card"><h2>Receipts</h2>
        @for (g of o.receipts; track g.id) { <p>{{ g.number }} · {{ g.receivedAt | date: 'medium' }} · {{ g.note }}
          @for (l of g.lines; track $index) { <span class="muted"> [accepted {{ l.accepted }}, damaged {{ l.damaged }}, rejected {{ l.rejected }}]</span> }</p> }
        @empty { <p class="muted">Nothing received yet.</p> }
      </section>
      @if (canInvoice) {
        <section class="card"><h2>Register supplier invoice</h2>
          <div class="row"><label>Invoice number <input [(ngModel)]="invoiceNo" maxlength="60"></label>
            <label>Invoice date <input type="date" [(ngModel)]="invoiceDate"></label><label>Due date <input type="date" [(ngModel)]="dueDate"></label></div>
          @for (b of billRows; track b.orderItemId) {
            <div class="row"><strong>{{ b.sku }}</strong><label>Quantity <input type="number" min="0" [(ngModel)]="b.quantity"></label>
              <label>Unit price <input type="number" min="0" step="0.01" [(ngModel)]="b.unitPrice"></label><label>Tax % <input type="number" min="0" [(ngModel)]="b.taxRate"></label></div>
          }
          <p>Invoice total {{ billTotal | number: '1.2-2' }}</p>
          <button [disabled]="busy || !invoiceNo.trim() || !dueDate || dueDate < invoiceDate" (click)="register()">Register and match</button>
        </section>
      }
    }`,
})
export class OrderDetailComponent extends DetailBase<OrderDetail> implements OnInit {
  private readonly router = inject(Router);
  protected readonly path = '/orders';
  readonly text = label;
  receiveRows: ReceiveRow[] = [];
  billRows: BillRow[] = [];
  note = '';
  invoiceNo = '';
  invoiceDate = new Date().toISOString().slice(0, 10);
  dueDate = '';

  get canReceive() {
    return this.auth.hasRole('ADMIN', 'PROCUREMENT_MANAGER', 'DEPARTMENT_MANAGER') && ['ISSUED', 'ACKNOWLEDGED', 'PARTIALLY_RECEIVED'].includes(this.data?.summary.status ?? '');
  }

  get canInvoice() { return this.auth.hasRole('ADMIN', 'PROCUREMENT_MANAGER', 'SUPPLIER') && !!this.data?.receipts.length && this.data.summary.status !== 'CANCELLED'; }

  get billTotal() { return totals(this.billRows).total; }

  ngOnInit() { this.load(); }

  override load() {
    this.api.get<OrderDetail>(`/orders/${this.id}`).subscribe({
      next: (o) => {
        this.data = o;
        this.receiveRows = o.items.filter((i) => i.receivedQuantity < i.quantity)
          .map((i) => ({ orderItemId: i.id, sku: i.sku, open: i.quantity - i.receivedQuantity, accepted: 0, damaged: 0, rejected: 0, reason: '' }));
        this.billRows = o.items.map((i) => ({ orderItemId: i.id, sku: i.sku, quantity: i.receivedQuantity, unitPrice: i.unitPrice, taxRate: i.taxRate }));
      },
      error: (e) => this.fail(e),
    });
  }

  setStatus(status: string) { this.run(this.api.post(`/orders/${this.id}/status`, { status, version: this.data!.summary.version })); }

  pdf() { this.run(this.api.download(`/orders/${this.id}/document`, `${this.data!.summary.number}.pdf`), () => {}); }

  receive() {
    const lines = this.receiveRows.filter((r) => r.accepted + r.damaged + r.rejected > 0).map(({ sku, open, ...line }) => line);
    if (!lines.length) { this.error = 'Enter at least one quantity'; return; }
    this.run(this.api.post(`/orders/${this.id}/receipts`, { note: this.note, lines, version: this.data!.summary.version }));
  }

  register() {
    const lines = this.billRows.filter((b) => b.quantity > 0).map(({ sku, ...line }) => line);
    this.api.post<InvoiceDetail>('/invoices', { purchaseOrderId: this.id, supplierInvoiceNo: this.invoiceNo, invoiceDate: this.invoiceDate, dueDate: this.dueDate, lines, receiptIds: this.data!.receipts.map((r) => r.id) })
      .subscribe({ next: (i) => void this.router.navigate(['/invoices', i.summary.id]), error: (e) => this.fail(e) });
  }
}
