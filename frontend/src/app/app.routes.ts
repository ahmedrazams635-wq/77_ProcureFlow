import { Routes } from '@angular/router';
import { signedIn, withRole } from './core/guards';

const managers = withRole('ADMIN', 'PROCUREMENT_MANAGER', 'DEPARTMENT_MANAGER');
const staff = withRole('ADMIN', 'PROCUREMENT_MANAGER', 'DEPARTMENT_MANAGER', 'EMPLOYEE');
const billing = withRole('ADMIN', 'PROCUREMENT_MANAGER', 'SUPPLIER');
const admin = withRole('ADMIN');

export const routes: Routes = [
  { path: 'login', loadComponent: () => import('./features/login.component').then((m) => m.LoginComponent) },
  { path: 'register-supplier', loadComponent: () => import('./features/register-supplier.component').then((m) => m.RegisterSupplierComponent) },
  {
    path: '', canActivate: [signedIn], children: [
      { path: '', loadComponent: () => import('./features/dashboard.component').then((m) => m.DashboardComponent) },
      { path: 'suppliers', loadComponent: () => import('./features/lists').then((m) => m.SupplierListComponent) },
      { path: 'suppliers/:id', loadComponent: () => import('./features/supplier-detail.component').then((m) => m.SupplierDetailComponent) },
      { path: 'requisitions', canActivate: [staff], loadComponent: () => import('./features/lists').then((m) => m.RequisitionListComponent) },
      { path: 'requisitions/new', canActivate: [staff], loadComponent: () => import('./features/requisition-form.component').then((m) => m.RequisitionFormComponent) },
      { path: 'requisitions/:id/edit', canActivate: [staff], loadComponent: () => import('./features/requisition-form.component').then((m) => m.RequisitionFormComponent) },
      { path: 'requisitions/:id', canActivate: [staff], loadComponent: () => import('./features/requisition-detail.component').then((m) => m.RequisitionDetailComponent) },
      { path: 'orders', loadComponent: () => import('./features/lists').then((m) => m.OrderListComponent) },
      { path: 'orders/:id', loadComponent: () => import('./features/order-detail.component').then((m) => m.OrderDetailComponent) },
      { path: 'inventory', canActivate: [managers], loadComponent: () => import('./features/inventory.component').then((m) => m.InventoryComponent) },
      { path: 'invoices', canActivate: [billing], loadComponent: () => import('./features/lists').then((m) => m.InvoiceListComponent) },
      { path: 'invoices/:id', canActivate: [billing], loadComponent: () => import('./features/invoice-detail.component').then((m) => m.InvoiceDetailComponent) },
      { path: 'reports', canActivate: [managers], loadComponent: () => import('./features/reports.component').then((m) => m.ReportsComponent) },
      { path: 'users', canActivate: [admin], loadComponent: () => import('./features/admin.component').then((m) => m.UsersComponent) },
      { path: 'departments', canActivate: [admin], loadComponent: () => import('./features/admin.component').then((m) => m.DepartmentsComponent) },
      { path: 'audit', canActivate: [admin], loadComponent: () => import('./features/lists').then((m) => m.AuditListComponent) },
      { path: 'notifications', loadComponent: () => import('./features/notifications.component').then((m) => m.NotificationsComponent) },
    ],
  },
  { path: '**', redirectTo: '' },
];
