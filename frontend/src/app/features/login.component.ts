import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { errorMessage } from '../core/rules';

@Component({
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <main class="auth">
      <div class="card">
        <h1>Sign in to ProcureFlow</h1>
        <form [formGroup]="form" (ngSubmit)="submit()">
          <label>Email <input type="email" formControlName="email" autocomplete="username"></label>
          <label>Password <input type="password" formControlName="password" autocomplete="current-password"></label>
          @if (error) { <p class="error" role="alert">{{ error }}</p> }
          <button type="submit" [disabled]="form.invalid || busy">Sign in</button>
        </form>
        <p><a routerLink="/register-supplier">Register as a supplier</a></p>
      </div>
    </main>`,
})
export class LoginComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  readonly form = inject(FormBuilder).nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.maxLength(72)]],
  });
  error = '';
  busy = false;

  submit() {
    if (this.form.invalid) return;
    this.busy = true;
    const { email, password } = this.form.getRawValue();
    this.auth.login(email, password).subscribe({
      next: () => {
        const next = this.route.snapshot.queryParamMap.get('next');
        // only same-application paths, never an absolute URL
        void this.router.navigateByUrl(next?.startsWith('/') && !next.startsWith('//') ? next : '/');
      },
      error: (e) => { this.busy = false; this.error = errorMessage(e); },
    });
  }
}
