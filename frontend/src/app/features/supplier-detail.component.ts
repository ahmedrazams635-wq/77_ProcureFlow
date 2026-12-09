import { DatePipe } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { SupplierDetail } from '../core/models';
import { label } from '../core/rules';
import { DetailBase } from '../shared/detail.base';
import { StatusBadgeComponent } from '../shared/ui';

const NEXT: Record<string, string[]> = { PENDING: ['VERIFIED', 'REJECTED'], VERIFIED: ['APPROVED', 'REJECTED'], APPROVED: ['SUSPENDED'], SUSPENDED: ['APPROVED', 'REJECTED'], REJECTED: ['PENDING'] };

@Component({
  standalone: true,
  imports: [DatePipe, FormsModule, ReactiveFormsModule, StatusBadgeComponent],
  template: `
    @if (error) { <p class="error" role="alert">{{ error }}</p> }
    @if (data; as s) {
      <h1>{{ s.summary.name }} <pf-status [value]="s.summary.status" /></h1>
      <section class="card"><p>{{ s.summary.email }} · Tax ID {{ s.summary.taxId }} · {{ s.phone }} · {{ s.address }}</p>
        @if (auth.hasRole('ADMIN', 'PROCUREMENT_MANAGER')) {
          <div class="row"><label>Comment <input [(ngModel)]="comment" maxlength="500"></label>
            @for (n of next(s.summary.status); track n) { <button [disabled]="busy" (click)="setStatus(n)">{{ text(n) }}</button> }
          </div>
          <div class="row"><label>Rating (1-5) <input type="number" min="1" max="5" [(ngModel)]="rating"></label>
            <button class="secondary" [disabled]="!comment || busy" (click)="rate()">Add rating</button></div>
        }
      </section>
      <section class="card"><h2>Contacts</h2>
        @for (c of s.contacts; track c.id) { <p>{{ c.name }} · {{ c.email }} · {{ c.position }}
          @if (canManage) { <button class="secondary" (click)="removeContact(c.id)">Remove</button> }</p> }
        @if (canManage) {
          <form class="row" [formGroup]="contact" (ngSubmit)="addContact()">
            <label>Name <input formControlName="name"></label><label>Email <input formControlName="email" type="email"></label>
            <label>Position <input formControlName="position"></label><button [disabled]="contact.invalid || busy">Add contact</button>
          </form>
        }
      </section>
      @if (canManage) {
        <section class="card"><h2>Documents</h2>
          @for (d of s.documents; track d.id) { <p><button class="secondary" (click)="get(d.id, d.name)">Download</button> {{ d.name }} ({{ d.uploadedAt | date }})</p> }
          <label>Upload PDF, PNG or JPEG (max 5 MB) <input type="file" accept=".pdf,.png,.jpg,.jpeg" (change)="upload($event)"></label>
        </section>
      }
      <section class="card"><h2>History</h2>
        @for (h of s.history; track $index) { <p>{{ h.at | date: 'medium' }} — {{ h.status ? text(h.status) : h.rating + '/5' }} {{ h.comment }}</p> }
      </section>
    }`,
})
export class SupplierDetailComponent extends DetailBase<SupplierDetail> implements OnInit {
  protected readonly path = '/suppliers';
  readonly contact = inject(FormBuilder).nonNullable.group({ name: ['', Validators.required], email: ['', [Validators.required, Validators.email]], position: [''] });
  readonly text = label;
  comment = '';
  rating = 5;

  get canManage() { return this.auth.hasRole('ADMIN', 'PROCUREMENT_MANAGER') || this.auth.user?.supplierId === this.id; }

  ngOnInit() { this.load(); }

  next(status: string) { return NEXT[status] ?? []; }

  setStatus(status: string) { this.run(this.api.post(`/suppliers/${this.id}/status`, { status, comment: this.comment, version: this.data!.summary.version })); }

  rate() { this.run(this.api.post(`/suppliers/${this.id}/ratings`, { rating: this.rating, comment: this.comment })); }

  addContact() { this.run(this.api.post(`/suppliers/${this.id}/contacts`, this.contact.getRawValue()), () => { this.contact.reset(); this.load(); }); }

  removeContact(contactId: number) { this.run(this.api.delete(`/suppliers/${this.id}/contacts/${contactId}`)); }

  get(documentId: number, name: string) { this.run(this.api.download(`/suppliers/${this.id}/documents/${documentId}`, name), () => {}); }

  upload(event: Event) {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    if (file.size > 5 * 1024 * 1024) { this.error = 'File exceeds 5 MB'; return; }
    const body = new FormData();
    body.append('file', file);
    this.run(this.api.post(`/suppliers/${this.id}/documents`, body), () => { input.value = ''; this.load(); });
  }
}
