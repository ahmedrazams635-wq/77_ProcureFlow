import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { DataTableComponent, ListConfig } from '../shared/data-table.component';

@Component({ standalone: true, imports: [DataTableComponent], template: '<h1>Suppliers</h1><pf-table [config]="config" />' })
export class SupplierListComponent {
  readonly config: ListConfig = {
    endpoint: '/suppliers', rowLink: '/suppliers', statuses: ['PENDING', 'VERIFIED', 'APPROVED', 'REJECTED', 'SUSPENDED'],
    columns: [{ key: 'name', title: 'Name', sortable: true }, { key: 'taxId', title: 'Tax ID' }, { key: 'category', title: 'Category', sortable: true }, { key: 'status', title: 'Status', type: 'status' }],
  };
}

@Component({ standalone: true, imports: [DataTableComponent, RouterLink], template: '<h1>Purchase requisitions</h1><p><a routerLink="/requisitions/new">New requisition</a></p><pf-table [config]="config" />' })
export class RequisitionListComponent {
  readonly config: ListConfig = {
    endpoint: '/requisitions', rowLink: '/requisitions', statuses: ['DRAFT', 'PENDING_APPROVAL', 'APPROVED', 'REJECTED', 'CANCELLED', 'ORDERED'],
    columns: [{ key: 'number', title: 'Number', sortable: true }, { key: 'title', title: 'Title', sortable: true }, { key: 'total', title: 'Total', type: 'money', sortable: true }, { key: 'neededBy', title: 'Needed by', type: 'date' }, { key: 'status', title: 'Status', type: 'status' }],
  };
}

@Component({ standalone: true, imports: [DataTableComponent], template: '<h1>Purchase orders</h1><pf-table [config]="config" />' })
export class OrderListComponent {
  readonly config: ListConfig = {
    endpoint: '/orders', rowLink: '/orders', statuses: ['DRAFT', 'ISSUED', 'ACKNOWLEDGED', 'PARTIALLY_RECEIVED', 'RECEIVED', 'CLOSED', 'CANCELLED'],
    columns: [{ key: 'number', title: 'Number', sortable: true }, { key: 'total', title: 'Total', type: 'money', sortable: true }, { key: 'createdAt', title: 'Created', type: 'date', sortable: true }, { key: 'status', title: 'Status', type: 'status' }],
  };
}

@Component({ standalone: true, imports: [DataTableComponent], template: '<h1>Supplier invoices</h1><p class="muted">Register an invoice from its purchase order.</p><pf-table [config]="config" />' })
export class InvoiceListComponent {
  readonly config: ListConfig = {
    endpoint: '/invoices', rowLink: '/invoices', statuses: ['MATCHED', 'DISCREPANCY', 'APPROVED', 'PAID', 'REJECTED'],
    columns: [{ key: 'supplierInvoiceNo', title: 'Invoice no.' }, { key: 'dueDate', title: 'Due', type: 'date', sortable: true }, { key: 'total', title: 'Total', type: 'money', sortable: true }, { key: 'overdue', title: 'Overdue' }, { key: 'status', title: 'Status', type: 'status' }],
  };
}

@Component({ standalone: true, imports: [DataTableComponent], template: '<h1>Audit log</h1><pf-table [config]="config" />' })
export class AuditListComponent {
  readonly config: ListConfig = {
    endpoint: '/audit',
    columns: [{ key: 'createdAt', title: 'When', type: 'date' }, { key: 'actorId', title: 'User ID' }, { key: 'action', title: 'Action' }, { key: 'entityType', title: 'Record' }, { key: 'entityId', title: 'Record ID' }, { key: 'detail', title: 'Detail' }],
  };
}
