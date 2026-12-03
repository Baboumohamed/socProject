import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { concatMap, from, last, switchMap, tap } from 'rxjs';
import { TUNISIA_CITIES } from '../../core/data/tunisia-cities';
import { ApiService } from '../../core/services/api.service';
import { ToastService } from '../../core/services/toast.service';

interface PhotoPreview {
  file: File;
  previewUrl: string;
}

@Component({
  selector: 'app-sell-page',
  standalone: true,
  imports: [ReactiveFormsModule],
  template: `
    <div class="page-container sell-wrap">
      <div class="sell-head">
        <p class="eyebrow">Sell Your Car · Step {{ step() }} of 4</p>
        <h1>List your car in minutes.</h1>
        <p class="muted">Follow four quick steps. No technical details required.</p>
      </div>

      <div class="step-pills" role="tablist" aria-label="Listing steps">
        @for (label of ['1. Car Details', '2. Condition', '3. Price & Contact', '4. Photos']; track label; let i = $index) {
          <button
            type="button"
            class="step-pill"
            [class.active]="step() === i + 1"
            [class.done]="step() > i + 1"
            (click)="step.set(i + 1)"
          >
            {{ label }}
          </button>
        }
      </div>

      <form [formGroup]="form" (ngSubmit)="submit()" class="card stack">
        @if (step() === 1) {
          <div class="form-grid">
            <label class="field">Brand *
              <input formControlName="make" placeholder="e.g. Toyota, Kia, Peugeot">
            </label>
            <label class="field">Model *
              <input formControlName="model" placeholder="e.g. Corolla, Sportage">
            </label>
            <label class="field">Year *
              <input formControlName="manufacturingYear" type="number" min="1950" max="2030">
            </label>
            <label class="field">License plate number *
              <input formControlName="registrationNumber" placeholder="e.g. 220-TN-1042">
            </label>
            <label class="field">Distance driven (km) *
              <input formControlName="mileage" type="number" min="0" placeholder="e.g. 45000">
            </label>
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
                <option value="Manual">Manual</option>
                <option value="Automatic">Automatic</option>
              </select>
            </label>
            <label class="field">Color
              <input formControlName="color" placeholder="e.g. Pearl White">
            </label>
            <label class="field">Previous owners
              <input formControlName="ownersCount" type="number" min="1" max="20">
            </label>
            <label class="field">City *
              <select formControlName="city" (change)="onCityChange()">
                @for (c of cities; track c.name) {
                  <option [value]="c.name">{{ c.name }}</option>
                }
              </select>
            </label>
            <label class="field full-width">Chassis number / VIN <span class="field-hint">(Optional — found on your registration card)</span>
              <input formControlName="vin" maxlength="17" placeholder="Leave blank if you don't have it handy">
            </label>
          </div>
          <div class="row-between step-foot">
            <span class="muted">* Required fields</span>
            <button class="primary-button" type="button" (click)="nextStep(2)">Next: Condition ›</button>
          </div>
        }

        @if (step() === 2) {
          <div class="stack">
            <div>
              <h3>Share helpful maintenance notes</h3>
              <p class="muted">
                Let buyers know how the car has been cared for—for example recent oil changes, new tires, or service records.
              </p>
            </div>
            <label class="field">Condition &amp; maintenance notes (optional)
              <textarea
                formControlName="conditionNotes"
                placeholder="e.g. Always serviced on time, 4 new tires fitted last month, clean interior."
              ></textarea>
            </label>
            <div class="row-between step-foot">
              <button class="secondary-button" type="button" (click)="step.set(1)">‹ Back</button>
              <button class="primary-button" type="button" (click)="nextStep(3)">Next: Price &amp; Contact ›</button>
            </div>
          </div>
        }

        @if (step() === 3) {
          <div class="form-grid">
            <label class="field full-width">Ad headline *
              <input formControlName="title" placeholder="e.g. 2021 Toyota Corolla Hybrid — Well Kept">
              <span class="field-hint">Tip: Include the year, brand, and model so buyers spot it easily.</span>
            </label>
            <label class="field">Asking price (TND) *
              <input formControlName="askingPrice" type="number" step="100" min="1">
            </label>
            <label class="field">Phone number *
              <input formControlName="contactPhone" placeholder="+216 XX XXX XXX">
            </label>
            <label class="full-width check-row">
              <input type="checkbox" formControlName="showEmail">
              <span>Also show my email address on this listing</span>
            </label>
            <label class="field full-width">Tell buyers about your car *
              <textarea formControlName="description" placeholder="Describe why you're selling, favorite features, and when buyers can visit."></textarea>
            </label>
          </div>
          <div class="row-between step-foot">
            <button class="secondary-button" type="button" (click)="step.set(2)">‹ Back</button>
            <button class="primary-button" type="button" (click)="nextStep(4)">Next: Add Photos ›</button>
          </div>
        }

        @if (step() === 4) {
          <div class="stack">
            <div>
              <h3>Add clear photos of your car</h3>
              <p class="muted">Upload 1 to 8 photos (JPEG, PNG, or WebP). Click ★ on your favorite photo to use it as the cover.</p>
            </div>

            <label class="upload-zone">
              <input type="file" multiple accept="image/jpeg,image/png,image/webp" (change)="onFilesSelected($event)" hidden />
              <strong>Choose photos from your device</strong>
              <span class="muted">Up to 8 photos · max 5 MB each</span>
            </label>

            @if (photos().length) {
              <div class="photo-grid">
                @for (p of photos(); track p.previewUrl; let idx = $index) {
                  <div class="photo-card">
                    <img [src]="p.previewUrl" alt="Car photo preview" />
                    <div class="row-between" style="margin-top:8px">
                      <button type="button" class="text-button" style="font-size:12px;padding:2px 4px" (click)="mainIndex.set(idx)">
                        {{ mainIndex() === idx ? '★ Cover photo' : 'Use as cover' }}
                      </button>
                      <button type="button" class="text-button text-danger" style="font-size:12px;padding:2px 4px" (click)="removePhoto(idx)">Remove</button>
                    </div>
                  </div>
                }
              </div>
            }

            @if (form.invalid) {
              <p class="field-error" style="margin:0">
                Please make sure all required fields in Steps 1 and 3 are filled in before publishing.
              </p>
            }

            <div class="row-between step-foot">
              <button class="secondary-button" type="button" (click)="step.set(3)">‹ Back</button>
              <button class="primary-button" type="submit" [disabled]="form.invalid || !photos().length || submitting()">
                {{ submitting() ? 'Publishing your car…' : 'Publish listing' }}
              </button>
            </div>
          </div>
        }
      </form>
    </div>
  `,
  styles: [`
    .sell-wrap { max-width: 780px; display: grid; gap: 20px; }
    .sell-head h1 { font-size: clamp(26px, 3.8vw, 38px); margin: 0 0 6px; }
    .sell-head p:last-child { margin: 0; }

    .step-pills { display: flex; gap: 8px; flex-wrap: wrap; }
    .step-pill {
      padding: 8px 16px;
      border-radius: 999px;
      border: 1px solid var(--line);
      background: var(--surface);
      color: var(--muted);
      font: inherit;
      font-size: 13px;
      font-weight: 500;
      cursor: pointer;
      transition: all .15s ease;
    }
    .step-pill.done { color: var(--success); border-color: var(--success-soft); background: var(--success-soft); }
    .step-pill.active { background: var(--ink); color: var(--paper); border-color: var(--ink); font-weight: 600; }

    .step-foot { padding-top: 12px; border-top: 1px solid var(--line); }
    .check-row { display: flex; align-items: center; gap: 10px; font-size: 14px; cursor: pointer; }
    .check-row input { width: 18px; height: 18px; accent-color: var(--accent); }

    .upload-zone {
      display: grid;
      place-items: center;
      gap: 4px;
      padding: 32px 20px;
      border: 1.5px dashed var(--line-strong);
      border-radius: 16px;
      background: var(--paper);
      cursor: pointer;
      text-align: center;
      transition: border-color .15s ease, background .15s ease;
    }
    .upload-zone:hover { border-color: var(--accent); background: var(--accent-soft); }

    .photo-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(170px, 1fr)); gap: 12px; }
    .photo-card {
      padding: 8px;
      border: 1px solid var(--line);
      border-radius: 14px;
      background: var(--paper);
    }
    .photo-card img { width: 100%; aspect-ratio: 16/10; object-fit: cover; border-radius: 10px; display: block; }
  `],
})
export class SellPage {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);

  readonly cities = TUNISIA_CITIES;
  readonly step = signal(1);
  readonly submitting = signal(false);
  readonly photos = signal<PhotoPreview[]>([]);
  readonly mainIndex = signal(0);

  readonly form = this.fb.nonNullable.group({
    make: ['', Validators.required],
    model: ['', Validators.required],
    manufacturingYear: [2021, [Validators.required, Validators.min(1886), Validators.max(2100)]],
    registrationNumber: ['', Validators.required],
    mileage: [40000, [Validators.required, Validators.min(0)]],
    fuelType: ['Petrol', Validators.required],
    transmission: ['Manual', Validators.required],
    color: ['White'],
    ownersCount: [1, [Validators.required, Validators.min(1)]],
    vin: [''],
    latitude: [36.8065, Validators.required],
    longitude: [10.1815, Validators.required],
    conditionNotes: [''],
    title: ['', Validators.required],
    askingPrice: [45000, [Validators.required, Validators.min(1)]],
    city: ['Tunis', Validators.required],
    contactPhone: ['', Validators.required],
    showEmail: [false],
    description: ['', Validators.required],
  });

  onCityChange(): void {
    const city = this.cities.find((c) => c.name === this.form.controls.city.value);
    if (city) {
      this.form.patchValue({ latitude: city.latitude, longitude: city.longitude });
    }
  }

  nextStep(target: number): void {
    if (target === 3 && !this.form.controls.title.value.trim()) {
      const { manufacturingYear, make, model } = this.form.getRawValue();
      if (make.trim() && model.trim()) {
        this.form.patchValue({ title: `${manufacturingYear} ${make.trim()} ${model.trim()}` });
      }
    }
    this.step.set(target);
  }

  onFilesSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const files = Array.from(input.files ?? []);
    const current = [...this.photos()];
    for (const file of files) {
      if (current.length >= 8) break;
      current.push({ file, previewUrl: URL.createObjectURL(file) });
    }
    this.photos.set(current);
    input.value = '';
  }

  removePhoto(idx: number): void {
    const list = [...this.photos()];
    URL.revokeObjectURL(list[idx].previewUrl);
    list.splice(idx, 1);
    this.photos.set(list);
    if (this.mainIndex() >= list.length) {
      this.mainIndex.set(0);
    }
  }

  submit(): void {
    if (this.form.invalid || !this.photos().length) return;
    this.submitting.set(true);
    const v = this.form.getRawValue();
    let createdListingId = 0;

    this.api.createVehicle({
      make: v.make,
      model: v.model,
      manufacturingYear: v.manufacturingYear,
      registrationNumber: v.registrationNumber,
      vin: v.vin.trim() || null,
      mileage: v.mileage,
      fuelType: v.fuelType,
      transmission: v.transmission,
      location: v.city,
      latitude: v.latitude,
      longitude: v.longitude,
      color: v.color,
      ownersCount: v.ownersCount,
      accidentFree: true,
      accidentDescription: '',
      conditionNotes: v.conditionNotes,
    }).pipe(
      switchMap((vehicle) => this.api.createListing({
        vehicleId: vehicle.id,
        askingPrice: v.askingPrice,
        currency: 'TND',
        description: v.description,
        title: v.title,
        city: v.city,
        contactPhone: v.contactPhone,
        showEmail: v.showEmail,
      })),
      tap((listing) => { createdListingId = listing.id; }),
      switchMap((listing) => from(this.photos().map((p, idx) => ({ p, idx }))).pipe(
        concatMap(({ p, idx }) => this.api.uploadListingImage(listing.id, p.file, idx === this.mainIndex())),
        last()
      ))
    ).subscribe({
      next: () => {
        this.submitting.set(false);
        this.toast.success('Your car is now live on AutoInspect!');
        void this.router.navigate(['/cars', createdListingId]);
      },
      error: () => this.submitting.set(false),
    });
  }
}
