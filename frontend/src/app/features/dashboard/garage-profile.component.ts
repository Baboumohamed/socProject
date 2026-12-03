import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { GarageProfile } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { ToastService } from '../../core/services/toast.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-garage-profile',
  standalone: true,
  imports: [ReactiveFormsModule, LoadingComponent, StatusBadgeComponent],
  template: `
    <div class="stack">
      <div class="row-between">
        <h2>Garage Profile &amp; Verification</h2>
        @if (profile(); as p) {
          <app-status-badge [status]="p.status" />
        }
      </div>

      @if (loading()) {
        <app-loading label="Loading garage profile…" />
      } @else {
        <form [formGroup]="form" (ngSubmit)="save()" class="card form-grid">
          <label class="field">Garage name<input formControlName="name"></label>
          <label class="field">Phone<input formControlName="phone"></label>
          <label class="field full-width">Address<input formControlName="address"></label>
          <label class="field">Latitude<input formControlName="latitude" type="number" step="any"></label>
          <label class="field">Longitude<input formControlName="longitude" type="number" step="any"></label>
          <label class="field">Business reg #<input formControlName="businessRegNumber"></label>
          <label class="field">Working hours<input formControlName="workingHours" placeholder="Mon-Sat 08:00-17:00"></label>
          <label class="field full-width">Services offered<input formControlName="servicesOffered"></label>
          <label class="field full-width">Equipment info<input formControlName="equipmentInfo"></label>
          <div class="full-width">
            <button class="primary-button" type="submit" [disabled]="form.invalid">
              {{ profile() ? 'Update profile' : 'Submit application for verification' }}
            </button>
          </div>
        </form>
      }
    </div>
  `,
})
export class GarageProfileComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  private readonly fb = inject(FormBuilder);

  readonly loading = signal(true);
  readonly profile = signal<GarageProfile | null>(null);

  readonly form = this.fb.nonNullable.group({
    name: ['', Validators.required],
    phone: ['', Validators.required],
    address: ['', Validators.required],
    latitude: [36.8, Validators.required],
    longitude: [10.18, Validators.required],
    businessRegNumber: [''],
    workingHours: [''],
    servicesOffered: [''],
    equipmentInfo: [''],
  });

  ngOnInit(): void {
    this.api.getMyGarage().subscribe({
      next: (p) => {
        this.profile.set(p);
        this.form.patchValue({
          name: p.name,
          phone: p.phone,
          address: p.address,
          latitude: p.latitude,
          longitude: p.longitude,
          businessRegNumber: p.businessRegNumber || '',
          workingHours: p.workingHours || '',
          servicesOffered: p.servicesOffered || '',
          equipmentInfo: p.equipmentInfo || '',
        });
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  save(): void {
    if (this.form.invalid) return;
    const payload = this.form.getRawValue();
    const call = this.profile() ? this.api.updateMyGarage(payload) : this.api.applyGarage(payload);
    call.subscribe({
      next: (p) => {
        this.profile.set(p);
        this.toast.success(this.profile() ? 'Garage profile saved.' : 'Application submitted.');
      },
    });
  }
}
