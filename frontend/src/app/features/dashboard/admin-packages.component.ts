import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { InspectionPackage } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { ToastService } from '../../core/services/toast.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-admin-packages',
  standalone: true,
  imports: [ReactiveFormsModule, LoadingComponent, StatusBadgeComponent],
  template: `
    <div class="stack">
      <h2>Inspection Packages</h2>
      <form [formGroup]="form" (ngSubmit)="create()" class="card form-grid">
        <label class="field">Code<input formControlName="code" placeholder="e.g. PREMIUM"></label>
        <label class="field">Name<input formControlName="name" placeholder="Premium Inspection"></label>
        <label class="field">Price<input formControlName="price" type="number" step="0.01" min="1"></label>
        <label class="field">Minutes<input formControlName="estimatedMinutes" type="number" min="15" max="480"></label>
        <label class="field full-width">Description<input formControlName="description"></label>
        <div class="full-width">
          <button class="primary-button" type="submit" [disabled]="form.invalid">Create package</button>
        </div>
      </form>

      @if (loading()) {
        <app-loading label="Loading packages…" />
      } @else {
        @for (p of packages(); track p.id) {
          <article class="card row-between">
            <div>
              <strong>{{ p.code }} — {{ p.name }} ({{ p.price }} · {{ p.estimatedMinutes }} min)</strong>
              <div class="muted">{{ p.description }}</div>
            </div>
            <div class="row-actions">
              <app-status-badge [status]="p.active ? 'ACTIVE' : 'INACTIVE'" />
              @if (p.active) {
                <button class="text-button text-danger" type="button" (click)="deactivate(p.id)">Deactivate</button>
              }
            </div>
          </article>
        }
      }
    </div>
  `,
})
export class AdminPackagesComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  private readonly fb = inject(FormBuilder);

  readonly loading = signal(true);
  readonly packages = signal<InspectionPackage[]>([]);
  readonly form = this.fb.nonNullable.group({
    code: ['', Validators.required],
    name: ['', Validators.required],
    description: ['', Validators.required],
    price: [120, [Validators.required, Validators.min(1)]],
    estimatedMinutes: [90, [Validators.required, Validators.min(15), Validators.max(480)]],
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.getAdminPackages().subscribe({
      next: (list) => {
        this.packages.set(list);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  create(): void {
    if (this.form.invalid) return;
    this.api.createAdminPackage(this.form.getRawValue()).subscribe({
      next: () => {
        this.toast.success('Package created.');
        this.form.reset({ price: 120, estimatedMinutes: 90 });
        this.load();
      },
    });
  }

  deactivate(id: number): void {
    this.api.deactivateAdminPackage(id).subscribe({
      next: () => {
        this.toast.success('Package deactivated.');
        this.load();
      },
    });
  }
}

