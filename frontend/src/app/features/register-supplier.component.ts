import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { PASSWORD_PATTERN, errorMessage } from '../core/rules';

@Component({
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <main class="auth">
      <div class="card">
        <h1>Supplier registration</h1>
        @if (done) { <p role="status">Registration received. You can sign in while procurement verifies your company.</p> }
        @else {
          <form [formGroup]="form" (ngSubmit)="submit()">
            <label>Company name <input formControlName="name"></label>
            <label>Tax ID <input formControlName="taxId"></label>
            <label>Company email <input type="email" formControlName="email"></label>
            <label>Category <input formControlName="category"></label>
            <label>Contact name <input formControlName="contactName"></label>
            <label>Sign-in email <input type="email" formControlName="loginEmail"></label>
            <label>Password (10+ characters, upper, lower, digit) <input type="password" formControlName="password" autocomplete="new-password"></label>
            @if (error) { <p class="error" role="alert">{{ error }}</p> }
            <button type="submit" [disabled]="form.invalid">Register</button>
          </form>
        }
        <p><a routerLink="/login">Back to sign in</a></p>
      </div>
    </main>`,
})
export class RegisterSupplierComponent {
  private readonly api = inject(ApiService);
  readonly form = inject(FormBuilder).nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(160)]],
    taxId: ['', [Validators.required, Validators.maxLength(40)]],
    email: ['', [Validators.required, Validators.email]],
    category: [''],
    contactName: ['', Validators.required],
    loginEmail: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.pattern(PASSWORD_PATTERN)]],
  });
  done = false;
  error = '';

  submit() {
    const { contactName, loginEmail, password, ...company } = this.form.getRawValue();
    this.api.post('/suppliers/register', { company: { ...company, version: 0 }, contactName, loginEmail, password })
      .subscribe({ next: () => (this.done = true), error: (e) => (this.error = errorMessage(e)) });
  }
}
