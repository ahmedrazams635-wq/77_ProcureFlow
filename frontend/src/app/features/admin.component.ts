import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { Department, Page, ROLES, Supplier, User } from '../core/models';
import { PASSWORD_PATTERN, errorMessage, label } from '../core/rules';

@Component({
  standalone: true,
  imports: [ReactiveFormsModule],
  template: `
    <h1>Users</h1>
    <form class="card row" [formGroup]="form" (ngSubmit)="create()">
      <label>Name <input formControlName="fullName"></label><label>Email <input type="email" formControlName="email"></label>
      <label>Initial password <input type="password" formControlName="password" autocomplete="new-password"></label>
      <label>Role <select formControlName="role">@for (r of roles; track r) { <option [value]="r">{{ text(r) }}</option> }</select></label>
      <label>Department <select formControlName="departmentId"><option [ngValue]="null">None</option>@for (d of departments; track d.id) { <option [ngValue]="d.id">{{ d.name }}</option> }</select></label>
      <label>Supplier <select formControlName="supplierId"><option [ngValue]="null">None</option>@for (s of suppliers; track s.id) { <option [ngValue]="s.id">{{ s.name }}</option> }</select></label>
      <button [disabled]="form.invalid">Create user</button>
    </form>
    @if (error) { <p class="error" role="alert">{{ error }}</p> }
    <section class="card scroll"><table><thead><tr><th>Name</th><th>Email</th><th>Role</th><th></th></tr></thead><tbody>
      @for (u of users; track u.id) { <tr><td>{{ u.fullName }}</td><td>{{ u.email }}</td><td>{{ text(u.role) }}</td>
        <td><button class="secondary" (click)="toggle(u)">{{ u.active ? 'Deactivate' : 'Activate' }}</button></td></tr> }
    </tbody></table></section>`,
})
export class UsersComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly form = inject(FormBuilder).group({
    fullName: ['', Validators.required], email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.pattern(PASSWORD_PATTERN)]], role: ['EMPLOYEE', Validators.required],
    departmentId: [null as number | null], supplierId: [null as number | null],
  });
  readonly roles = ROLES;
  readonly text = label;
  users: User[] = [];
  departments: Department[] = [];
  suppliers: Supplier[] = [];
  error = '';

  ngOnInit() {
    this.load();
    this.api.get<Department[]>('/departments').subscribe((d) => (this.departments = d));
    this.api.get<Page<Supplier>>('/suppliers', { size: 100 }).subscribe((p) => (this.suppliers = p.content));
  }

  load() { this.api.get<Page<User>>('/users', { size: 100, sort: 'fullName,asc' }).subscribe((p) => (this.users = p.content)); }

  create() { this.save(this.api.post('/users', this.form.getRawValue())); }

  toggle(u: User) { this.save(this.api.put(`/users/${u.id}`, { ...u, active: !u.active })); }

  private save(request: ReturnType<ApiService['post']>) {
    this.error = '';
    request.subscribe({ next: () => this.load(), error: (e) => (this.error = errorMessage(e)) });
  }
}

@Component({
  standalone: true,
  imports: [ReactiveFormsModule],
  template: `
    <h1>Departments</h1>
    <form class="card row" [formGroup]="form" (ngSubmit)="save()">
      <label>Code <input formControlName="code"></label><label>Name <input formControlName="name"></label>
      <label>Annual budget <input type="number" min="0" formControlName="annualBudget"></label>
      <button [disabled]="form.invalid">{{ editing ? 'Update' : 'Add' }}</button>
    </form>
    @if (error) { <p class="error" role="alert">{{ error }}</p> }
    <section class="card">@for (d of departments; track d.id) { <p>{{ d.code }} · {{ d.name }} · {{ d.annualBudget }} <button class="secondary" (click)="edit(d)">Edit</button></p> }</section>`,
})
export class DepartmentsComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly form = inject(FormBuilder).nonNullable.group({ code: ['', Validators.required], name: ['', Validators.required], annualBudget: [0, [Validators.required, Validators.min(0)]] });
  departments: Department[] = [];
  editing: Department | null = null;
  error = '';

  ngOnInit() { this.load(); }

  load() { this.api.get<Department[]>('/departments').subscribe((d) => (this.departments = d)); }

  edit(d: Department) { this.editing = d; this.form.patchValue(d); }

  save() {
    const body = { ...this.form.getRawValue(), version: this.editing?.version ?? 0 };
    const request = this.editing ? this.api.put(`/departments/${this.editing.id}`, body) : this.api.post('/departments', body);
    request.subscribe({ next: () => { this.editing = null; this.form.reset(); this.load(); }, error: (e) => (this.error = errorMessage(e)) });
  }
}
