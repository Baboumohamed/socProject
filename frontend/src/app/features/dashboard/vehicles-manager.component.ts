import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { switchMap } from 'rxjs';
import { Vehicle } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { ToastService } from '../../core/services/toast.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';

@Component({
  selector: 'app-vehicles-manager',
  standalone: true,
  imports: [ReactiveFormsModule, LoadingComponent],
  template: `
    <div class="stack">
      <h2>My Vehicles</h2>
      <form [formGroup]="form" (ngSubmit)="create()" class="card form-grid">
        <label class="field">Make<input formControlName="make"></label>
        <label class="field">Model<input formControlName="model"></label>
        <label class="field">Year<input formControlName="manufacturingYear" type="number"></label>
        <label class="field">Registration #<input formControlName="registrationNumber"></label>
        <label class="field">VIN (optional)<input formControlName="vin"></label>
        <label class="field">Mileage<input formControlName="mileage" type="number"></label>
        <label class="field">Fuel type<input formControlName="fuelType"></label>
        <label class="field">Transmission<input formControlName="transmission"></label>
        <label class="field full-width">Location<input formControlName="location"></label>
        <label class="field">Latitude<input formControlName="latitude" type="number" step="any"></label>
        <label class="field">Longitude<input formControlName="longitude" type="number" step="any"></label>
        <div class="full-width">
          <button class="primary-button" type="submit" [disabled]="form.invalid">Save vehicle</button>
        </div>
      </form>

      @if (loading()) {
        <app-loading label="Loading vehicles…" />
      } @else if (!vehicles().length) {
        <div class="empty-state">No vehicles registered yet.</div>
      } @else {
        @for (v of vehicles(); track v.id) {
          <article class="card row-between">
            <div>
              <strong>{{ v.manufacturingYear }} {{ v.make }} {{ v.model }}</strong>
              <div class="muted">{{ v.registrationNumber }} · {{ v.mileage.toLocaleString() }} km · {{ v.location }} · {{ v.images?.length || 0 }} photo(s)</div>
            </div>
            <div class="row-actions">
              <label class="secondary-button" style="cursor:pointer">
                Attach photo/PDF
                <input type="file" hidden accept="image/jpeg,image/png,image/webp,application/pdf" (change)="uploadPhoto(v.id, $event)">
              </label>
              <button class="text-button text-danger" type="button" (click)="remove(v.id)">Delete</button>
            </div>
          </article>
        }
      }
    </div>
  `,
})
export class VehiclesManagerComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  private readonly fb = inject(FormBuilder);

  readonly loading = signal(true);
  readonly vehicles = signal<Vehicle[]>([]);

  readonly form = this.fb.nonNullable.group({
    make: ['', Validators.required],
    model: ['', Validators.required],
    manufacturingYear: [2021, [Validators.required, Validators.min(1886), Validators.max(2100)]],
    registrationNumber: ['', Validators.required],
    vin: [''],
    mileage: [30000, [Validators.required, Validators.min(0)]],
    fuelType: ['Petrol', Validators.required],
    transmission: ['Automatic', Validators.required],
    location: ['Tunis', Validators.required],
    latitude: [36.8, Validators.required],
    longitude: [10.18, Validators.required],
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.getVehicles().subscribe({
      next: (list) => {
        this.vehicles.set(list);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  create(): void {
    if (this.form.invalid) return;
    const val = this.form.getRawValue();
    this.api.createVehicle({ ...val, vin: val.vin.trim() || null }).subscribe({
      next: () => {
        this.toast.success('Vehicle added.');
        this.form.reset({ manufacturingYear: 2021, mileage: 30000, fuelType: 'Petrol', transmission: 'Automatic', location: 'Tunis', latitude: 36.8, longitude: 10.18 });
        this.load();
      },
    });
  }

  uploadPhoto(vehicleId: number, event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    this.api.uploadDocument(file, 'VEHICLE_PHOTO').pipe(
      switchMap((doc) => this.api.attachVehicleImage(vehicleId, doc.id))
    ).subscribe({
      next: () => {
        this.toast.success('Document uploaded & attached.');
        this.load();
      },
    });
    input.value = '';
  }

  remove(id: number): void {
    this.api.deleteVehicle(id).subscribe({
      next: () => {
        this.toast.success('Vehicle deleted.');
        this.load();
      },
    });
  }
}
