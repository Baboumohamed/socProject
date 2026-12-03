import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { ToastService } from '../../core/services/toast.service';

@Component({
  selector: 'app-login-page',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <div class="page-container auth-wrap">
      <div class="card auth-card">
        <div class="auth-head">
          <p class="eyebrow">Welcome back</p>
          <h1>Sign in to AutoInspect</h1>
          <p class="muted">Access your bookings, listings, and inspection reports.</p>
        </div>

        <form [formGroup]="form" (ngSubmit)="submit()" class="form-stack">
          <label class="field">Email address
            <input formControlName="email" type="email" autocomplete="email" placeholder="you@example.com">
            @if (form.controls.email.touched && form.controls.email.invalid) {
              <span class="field-error">Please enter a valid email address.</span>
            }
          </label>
          <label class="field">Password
            <input formControlName="password" type="password" autocomplete="current-password" placeholder="••••••••••••">
            @if (form.controls.password.touched && form.controls.password.invalid) {
              <span class="field-error">Please enter your password (at least 12 characters).</span>
            }
          </label>
          <button class="primary-button full-btn" type="submit" [disabled]="form.invalid || submitting()">
            {{ submitting() ? 'Signing in…' : 'Sign in' }}
          </button>
        </form>

        <div class="auth-foot">
          <span class="muted">New to AutoInspect?</span>
          <a class="text-button" routerLink="/register">Create a free account ›</a>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .auth-wrap { display: grid; place-items: center; min-height: calc(100vh - 200px); }
    .auth-card { width: min(440px, 100%); padding: 32px; display: grid; gap: 22px; }
    .auth-head h1 { margin: 0 0 6px; font-size: 26px; }
    .auth-head p:last-child { margin: 0; }
    .full-btn { width: 100%; margin-top: 4px; }
    .auth-foot { display: flex; align-items: center; justify-content: center; gap: 4px; padding-top: 12px; border-top: 1px solid var(--line); }
  `],
})
export class LoginPage {
  private readonly auth = inject(AuthService);
  private readonly toast = inject(ToastService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly fb = inject(FormBuilder);

  readonly submitting = signal(false);
  readonly form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(12)]],
  });

  submit(): void {
    if (this.form.invalid) return;
    this.submitting.set(true);
    const { email, password } = this.form.getRawValue();
    this.auth.login(email, password).subscribe({
      next: () => {
        this.submitting.set(false);
        this.toast.success('Welcome back!');
        const returnUrl = this.route.snapshot.queryParamMap.get('returnUrl') || '/dashboard';
        void this.router.navigateByUrl(returnUrl);
      },
      error: () => this.submitting.set(false),
    });
  }
}
