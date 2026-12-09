import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { InvoiceDetail } from '../core/models';
import { DetailBase } from '../shared/detail.base';
import { StatusBadgeComponent } from '../shared/ui';

@Component({
  standalone: true,
  imports: [DatePipe, DecimalPipe, FormsModule, RouterLink, StatusBadgeComponent],
  template: `
    @if (error) { <p class="error" role="alert">{{ error }}</p> }
    @if (data; as i) {
      <h1>Invoice {{ i.summary.supplierInvoiceNo }} <pf-status [value]="i.summary.status" /></h1>
      <section class="card">
        <p><a [routerLink]="['/orders', i.summary.purchaseOrderId]">View purchase order</a> · due {{ i.summary.dueDate | date }} @if (i.summary.overdue) { <span class="badge bad">Overdue</span> }</p>
        <p>Total <strong>{{ i.summary.total | number: '1.2-2' }}</strong> · linked receipts: {{ i.receiptIds.length }}</p>
        <h2>Three-way match</h2>
        @for (d of i.discrepancies; track $index) { <p class="error">{{ d }}</p> } @empty { <p>Purchase order, goods receipts and invoice agree.</p> }
        @if (auth.hasRole('ADMIN', 'PROCUREMENT_MANAGER')) {
          <label>Note (required to reject) <input [(ngModel)]="note" maxlength="500"></label>
          <div class="row">
            @if (['MATCHED', 'DISCREPANCY'].includes(i.summary.status)) {
              <button class="secondary" [disabled]="busy" (click)="rematch()">Match again</button>
              <button class="danger" [disabled]="busy || !note.trim()" (click)="act('REJECTED')">Reject</button>
            }
            @if (i.summary.status === 'MATCHED') { <button [disabled]="busy" (click)="act('APPROVED')">Approve</button> }
            @if (i.summary.status === 'APPROVED') { <button [disabled]="busy" (click)="act('PAID')">Record as paid</button> }
          </div>
        }
      </section>
    }`,
})
export class InvoiceDetailComponent extends DetailBase<InvoiceDetail> implements OnInit {
  protected readonly path = '/invoices';
  note = '';
  ngOnInit() { this.load(); }
  rematch() { this.run(this.api.post(`/invoices/${this.id}/match`)); }
  act(status: string) { this.run(this.api.post(`/invoices/${this.id}/status`, { status, note: this.note, version: this.data!.summary.version })); }
}
