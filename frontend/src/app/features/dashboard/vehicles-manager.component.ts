import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { switchMap } from 'rxjs';
import { TUNISIA_CITIES } from '../../core/data/tunisia-cities';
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
        <label class="field">Brand<input formControlName="make" placeholder="e.g. Toyota"></label>
        <label class="field">Model<input formControlName="model" placeholder="e.g. Corolla"></label>
        <label class="field">Year<input formControlName="manufacturingYear" type="number"></label>
        <label class="field">License plate<input formControlName="registrationNumber" placeholder="e.g. 220-TN-1042"></label>
        <label class="field">Distance driven (km)<input formControlName="mileage" type="number"></label>
        <label class="field">Fuel type
          <select formControlName="fuelType">
            <option value="Petrol">Petrol</option>
            <option value="Diesel">Diesel</option>
            <option value="Hybrid">Hybrid</option>
            <option value="Electric">Electric</option>
          </select>
        </label>
        <label class="field">Gearbox
          <select formControlName="transmission">
            <option value="Automatic">Automatic</option>
            <option value="Manual">Manual</option>
          </select>
        </label>
        <label class="field">City
          <select formControlName="location" (change)="onCityChange()">
            @for (c of cities; track c.name) {
              <option [value]="c.name">{{ c.name }}</option>
            }
          </select>
        </label>
        <label class="field full-width">Chassis number / VIN (optional)<input formControlName="vin" maxlength="17"></label>
        <div class="full-width">
          <button class="primary-button" type="submit" [disabled]="form.invalid">Save vehicle</button>
        </div>
      </form>

      @if (loading()) {
        <app-loading label="Loading your vehicles…" />
      } @else if (!vehicles().length) {
        <div class="empty-state">No vehicles saved yet.</div>
      } @else {
        @for (v of vehicles(); track v.id) {
          <article class="card row-between">
            <div>
              <strong>{{ v.manufacturingYear }} {{ v.make }} {{ v.model }}</strong>
              <div class="muted">{{ v.registrationNumber }} · {{ v.mileage.toLocaleString() }} km · {{ v.location }} · {{ v.images?.length || 0 }} photo(s)</div>
            </div>
            <div class="row-actions">
              <label class="secondary-button" style="cursor:pointer">
                Add photo or document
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

  readonly cities = TUNISIA_CITIES;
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
    latitude: [36.8065, Validators.required],
    longitude: [10.1815, Validators.required],
  });

  ngOnInit(): void {
    this.load();
  }

  onCityChange(): void {
    const city = this.cities.find((c) => c.name === this.form.controls.location.value);
    if (city) {
      this.form.patchValue({ latitude: city.latitude, longitude: city.longitude });
    }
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
        this.toast.success('Vehicle saved.');
        this.form.reset({ manufacturingYear: 2021, mileage: 30000, fuelType: 'Petrol', transmission: 'Automatic', location: 'Tunis', latitude: 36.8065, longitude: 10.1815 });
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
        this.toast.success('Photo or document attached.');
        this.load();
      },
    });
    input.value = '';
  }

  remove(id: number): void {
    this.api.deleteVehicle(id).subscribe({
      next: () => {
        this.toast.success('Vehicle removed.');
        this.load();
      },
    });
  }
}
