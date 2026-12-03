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
    <div class="page-container">
      <div class="card" style="max-width:460px;margin:24px auto">
        <p class="eyebrow">Join AutoInspect</p>
        <h2>Create your account</h2>
        @if (sellerNotice()) {
          <p class="notice">An account is required to publish a listing.</p>
        }
        <form [formGroup]="form" (ngSubmit)="submit()" class="form-stack" style="margin-top:16px">
          <label class="field">Full name<input formControlName="fullName" placeholder="Your display name"></label>
          <label class="field">Phone<input formControlName="phone" placeholder="+216 ..."></label>
          <label class="field">Email
            <input formControlName="email" type="email" autocomplete="email">
          </label>
          <label class="field">Password (min 12 chars)
            <input formControlName="password" type="password" autocomplete="new-password">
          </label>
          <label class="field">Account type
            <select formControlName="role">
              <option value="BUYER">Buyer — Request inspections &amp; buy cars</option>
              <option value="SELLER">Seller — Publish &amp; manage car listings</option>
            </select>
          </label>
          <button class="primary-button" type="submit" [disabled]="form.invalid || submitting()">
            {{ submitting() ? 'Creating account…' : 'Create account →' }}
          </button>
          <a class="text-button" [routerLink]="['/login']" [queryParams]="{ returnUrl: returnUrl() }">
            Already have an account? Sign in
          </a>
        </form>
      </div>
    </div>
  `,
  styles: [`
    .notice { margin: 8px 0 0; padding: 10px 12px; border-radius: 8px; background: #edf2e4; color: #3d5618; font-size: 12px; font-weight: 600; }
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
        this.toast.success('Account created!');
        void this.router.navigateByUrl(this.returnUrl());
      },
      error: () => this.submitting.set(false),
    });
  }
}
