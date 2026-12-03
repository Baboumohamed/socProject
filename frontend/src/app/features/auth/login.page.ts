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
    <div class="page-container">
      <div class="card" style="max-width:440px;margin:24px auto">
        <p class="eyebrow">Account access</p>
        <h2>Sign in to AutoInspect</h2>
        <form [formGroup]="form" (ngSubmit)="submit()" class="form-stack" style="margin-top:16px">
          <label class="field">Email
            <input formControlName="email" type="email" autocomplete="email">
            @if (form.controls.email.touched && form.controls.email.invalid) {
              <span class="field-error">Valid email is required.</span>
            }
          </label>
          <label class="field">Password
            <input formControlName="password" type="password" autocomplete="current-password">
            @if (form.controls.password.touched && form.controls.password.invalid) {
              <span class="field-error">Password is required (min 12 chars).</span>
            }
          </label>
          <button class="primary-button" type="submit" [disabled]="form.invalid || submitting()">
            {{ submitting() ? 'Signing in…' : 'Sign in →' }}
          </button>
          <a class="text-button" routerLink="/register">New here? Create an account</a>
        </form>
      </div>
    </div>
  `,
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
        this.toast.success('Signed in.');
        const returnUrl = this.route.snapshot.queryParamMap.get('returnUrl') || '/dashboard';
        void this.router.navigateByUrl(returnUrl);
      },
      error: () => this.submitting.set(false),
    });
  }
}

