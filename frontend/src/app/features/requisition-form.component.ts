import { DecimalPipe } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormArray, FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Department, Item, RequisitionDetail } from '../core/models';
import { errorMessage, totals } from '../core/rules';

@Component({
  standalone: true,
  imports: [ReactiveFormsModule, DecimalPipe],
  template: `
    <h1>{{ id ? 'Edit requisition' : 'New requisition' }}</h1>
    <form class="card" [formGroup]="form" (ngSubmit)="save()">
      <div class="row">
        <label>Title <input formControlName="title"></label>
        <label>Needed by <input type="date" formControlName="neededBy"></label>
        @if (auth.hasRole('ADMIN', 'PROCUREMENT_MANAGER')) {
          <label>Department <select formControlName="departmentId">
            @for (d of departments; track d.id) { <option [ngValue]="d.id">{{ d.name }}</option> }
          </select></label>
        }
      </div>
      <label>Justification <textarea formControlName="justification" rows="3"></textarea></label>
      <h2>Items</h2>
      <div formArrayName="items">
        @for (line of items.controls; track line; let i = $index) {
          <div class="row" [formGroupName]="i">
            <label>SKU <input formControlName="sku"></label>
            <label>Description <input formControlName="description"></label>
            <label>Quantity <input type="number" step="0.01" formControlName="quantity"></label>
            <label>Estimated unit price <input type="number" step="0.01" formControlName="estimatedUnitPrice"></label>
            <button type="button" class="secondary" [disabled]="items.length === 1" (click)="items.removeAt(i)">Remove</button>
          </div>
        }
      </div>
      <p><button type="button" class="secondary" (click)="addItem()">Add item</button> Estimated total: <strong>{{ total | number: '1.2-2' }}</strong></p>
      @if (error) { <p class="error" role="alert">{{ error }}</p> }
      <button type="submit" [disabled]="form.invalid || busy">Save draft</button>
    </form>`,
})
export class RequisitionFormComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  readonly auth = inject(AuthService);
  readonly id = Number(inject(ActivatedRoute).snapshot.paramMap.get('id')) || null;
  readonly form = this.fb.group({
    title: ['', [Validators.required, Validators.maxLength(160)]],
    justification: ['', Validators.maxLength(1000)],
    neededBy: [''],
    departmentId: [this.auth.user?.departmentId ?? null],
    items: this.fb.array([this.line()]),
  });
  departments: Department[] = [];
  version = 0;
  error = '';
  busy = false;

  get items(): FormArray { return this.form.controls.items; }

  get total() {
    return totals(this.form.getRawValue().items.map((i: any) => ({ quantity: i.quantity, unitPrice: i.estimatedUnitPrice, taxRate: 0 }))).total;
  }

  ngOnInit() {
    this.api.get<Department[]>('/departments').subscribe((d) => (this.departments = d));
    if (!this.id) return;
    this.api.get<RequisitionDetail>(`/requisitions/${this.id}`).subscribe({
      next: (r) => {
        this.version = r.summary.version;
        this.items.clear();
        r.items.forEach((i) => this.items.push(this.line(i)));
        this.form.patchValue({ title: r.summary.title, justification: r.justification ?? '', neededBy: r.summary.neededBy ?? '', departmentId: r.summary.departmentId });
      },
      error: (e) => (this.error = errorMessage(e)),
    });
  }

  line(item?: Item) {
    return this.fb.group({
      sku: [item?.sku ?? '', [Validators.required, Validators.pattern(/^[A-Za-z0-9-]{1,40}$/)]],
      description: [item?.description ?? '', [Validators.required, Validators.maxLength(200)]],
      quantity: [item?.quantity ?? 1, [Validators.required, Validators.min(0.01)]],
      estimatedUnitPrice: [item?.estimatedUnitPrice ?? 0, [Validators.required, Validators.min(0)]],
    });
  }

  addItem() { if (this.items.length < 50) this.items.push(this.line()); }

  save() {
    if (this.form.invalid) return;
    this.busy = true;
    const value = this.form.getRawValue();
    const body = { ...value, neededBy: value.neededBy || null, version: this.version };
    const request = this.id ? this.api.put<RequisitionDetail>(`/requisitions/${this.id}`, body) : this.api.post<RequisitionDetail>('/requisitions', body);
    request.subscribe({
      next: (r) => void this.router.navigate(['/requisitions', r.summary.id]),
      error: (e) => { this.busy = false; this.error = errorMessage(e); },
    });
  }
}
