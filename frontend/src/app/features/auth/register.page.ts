import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { switchMap } from 'rxjs';
import { UserRole } from '../../core/models/api.models';
import { AuthService } from '../../core/services/auth.service';
import { ToastService } from '../../core/services/toast.service';

@Component({
  selector: 'app-register-page',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <div class="page-container auth-wrap">
      <div class="card auth-card">
        <div class="auth-head">
          <p class="eyebrow">Create Account</p>
          <h1>Get started with AutoInspect</h1>
          <p class="muted">Free to join. Pick how you plan to use AutoInspect today.</p>
        </div>

        @if (sellerNotice()) {
          <p class="notice">Create a free Seller account to publish your car and photos.</p>
        }

        <form [formGroup]="form" (ngSubmit)="submit()" class="form-stack">
          <div class="role-grid" role="group" aria-label="Account type">
            <button
              type="button"
              class="role-card"
              [class.selected]="form.controls.role.value === 'BUYER'"
              (click)="form.patchValue({ role: 'BUYER' })"
            >
              <strong>I want to buy</strong>
              <span>Browse cars &amp; book checks</span>
            </button>
            <button
              type="button"
              class="role-card"
              [class.selected]="form.controls.role.value === 'SELLER'"
              (click)="form.patchValue({ role: 'SELLER' })"
            >
              <strong>I want to sell</strong>
              <span>List a car &amp; upload photos</span>
            </button>
          </div>

          <label class="field">Your name
            <input formControlName="fullName" placeholder="e.g. Amine Ben Salah">
          </label>
          <label class="field">Phone number
            <input formControlName="phone" placeholder="+216 XX XXX XXX">
          </label>
          <label class="field">Email address *
            <input formControlName="email" type="email" autocomplete="email" placeholder="you@example.com">
          </label>
          <label class="field">Create a password *
            <input formControlName="password" type="password" autocomplete="new-password" placeholder="At least 12 characters">
            <span class="field-hint">Use at least 12 characters for account safety.</span>
          </label>

          <button class="primary-button full-btn" type="submit" [disabled]="form.invalid || submitting()">
            {{ submitting() ? 'Creating account…' : 'Create account' }}
          </button>
        </form>

        <div class="auth-foot">
          <span class="muted">Already have an account?</span>
          <a class="text-button" [routerLink]="['/login']" [queryParams]="{ returnUrl: returnUrl() }">Sign in ›</a>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .auth-wrap { display: grid; place-items: center; min-height: calc(100vh - 180px); }
    .auth-card { width: min(480px, 100%); padding: 32px; display: grid; gap: 20px; }
    .auth-head h1 { margin: 0 0 6px; font-size: 26px; }
    .auth-head p:last-child { margin: 0; }
    .notice {
      margin: 0;
      padding: 11px 14px;
      border-radius: 12px;
      background: var(--accent-soft);
      color: var(--accent);
      font-size: 13px;
      font-weight: 500;
    }
    .role-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; }
    .role-card {
      text-align: left;
      padding: 14px;
      border-radius: 14px;
      border: 1.5px solid var(--line-strong);
      background: var(--paper);
      color: var(--ink);
      font: inherit;
      display: grid;
      gap: 3px;
      cursor: pointer;
      transition: all .15s ease;
    }
    .role-card strong { font-size: 14px; }
    .role-card span { font-size: 12px; color: var(--muted); }
    .role-card:hover { border-color: var(--accent); }
    .role-card.selected {
      border-color: var(--accent);
      background: var(--accent-soft);
      box-shadow: 0 0 0 3px var(--accent-soft);
    }
    .full-btn { width: 100%; margin-top: 4px; }
    .auth-foot { display: flex; align-items: center; justify-content: center; gap: 4px; padding-top: 12px; border-top: 1px solid var(--line); }
  `],
})
export class RegisterPage implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly toast = inject(ToastService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly fb = inject(FormBuilder);

  readonly submitting = signal(false);
  readonly sellerNotice = signal(false);
  readonly returnUrl = signal('/dashboard');

  readonly form = this.fb.nonNullable.group({
    fullName: [''],
    phone: [''],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(12), Validators.maxLength(72)]],
    role: ['BUYER' as UserRole, Validators.required],
  });

  ngOnInit(): void {
    const qp = this.route.snapshot.queryParamMap;
    const roleParam = qp.get('role');
    const ret = qp.get('returnUrl');
    if (ret) this.returnUrl.set(ret);
    if (roleParam === 'SELLER') {
      this.form.patchValue({ role: 'SELLER' });
      this.sellerNotice.set(true);
    } else if (roleParam === 'BUYER') {
      this.form.patchValue({ role: 'BUYER' });
    }
  }

  submit(): void {
    if (this.form.invalid) return;
    this.submitting.set(true);
    const val = this.form.getRawValue();
    this.auth.register(val).pipe(switchMap(() => this.auth.login(val.email, val.password))).subscribe({
      next: () => {
        this.submitting.set(false);
        this.toast.success('Your account is ready!');
        void this.router.navigateByUrl(this.returnUrl());
      },
      error: () => this.submitting.set(false),
    });
  }
}
