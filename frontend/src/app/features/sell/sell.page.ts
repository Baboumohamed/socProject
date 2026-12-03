import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { concatMap, from, last, switchMap, tap } from 'rxjs';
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
    <div class="page-container" style="max-width:780px">
      <p class="eyebrow">Seller · Step {{ step() }} of 4</p>
      <h2>Publish your car for sale</h2>

      <div class="step-tabs">
        @for (label of ['1. Vehicle', '2. Condition', '3. Listing & Contact', '4. Photos']; track label; let i = $index) {
          <button type="button" class="tab" [class.active]="step() === i + 1" (click)="step.set(i + 1)">{{ label }}</button>
        }
      </div>

      <form [formGroup]="form" (ngSubmit)="submit()" class="card stack">
        @if (step() === 1) {
          <div class="form-grid">
            <label class="field">Make<input formControlName="make" placeholder="e.g. Toyota"></label>
            <label class="field">Model<input formControlName="model" placeholder="e.g. Corolla"></label>
            <label class="field">Year<input formControlName="manufacturingYear" type="number"></label>
            <label class="field">Registration #<input formControlName="registrationNumber" placeholder="e.g. 220-TN-1042"></label>
            <label class="field">Mileage (km)<input formControlName="mileage" type="number" min="0"></label>
            <label class="field">Fuel
              <select formControlName="fuelType">
                <option value="Petrol">Petrol</option>
                <option value="Diesel">Diesel</option>
                <option value="Hybrid">Hybrid</option>
                <option value="Electric">Electric</option>
              </select>
            </label>
            <label class="field">Transmission
              <select formControlName="transmission">
                <option value="Manual">Manual</option>
                <option value="Automatic">Automatic</option>
              </select>
            </label>
            <label class="field">Color<input formControlName="color" placeholder="e.g. Pearl White"></label>
            <label class="field">Number of owners<input formControlName="ownersCount" type="number" min="1" max="20"></label>
            <label class="field">VIN (optional, 17 chars)<input formControlName="vin" maxlength="17"></label>
            <label class="field">Latitude<input formControlName="latitude" type="number" step="any"></label>
            <label class="field">Longitude<input formControlName="longitude" type="number" step="any"></label>
          </div>
          <div class="row-between">
            <span></span>
            <button class="primary-button" type="button" (click)="step.set(2)">Next: Condition →</button>
          </div>
        }

        @if (step() === 2) {
          <div class="stack">
            <label class="field">Accident history
              <select formControlName="accidentFree">
                <option [ngValue]="true">No accident (clean history)</option>
                <option [ngValue]="false">Accidented (disclose details)</option>
              </select>
            </label>
            @if (!form.controls.accidentFree.value) {
              <label class="field">Accident description
                <textarea formControlName="accidentDescription" placeholder="Describe what happened and repairs done"></textarea>
              </label>
            }
            <label class="field">Condition notes
              <textarea formControlName="conditionNotes" placeholder="Service history, tires, recent maintenance"></textarea>
            </label>
            <div class="row-between">
              <button class="secondary-button" type="button" (click)="step.set(1)">← Back</button>
              <button class="primary-button" type="button" (click)="step.set(3)">Next: Listing →</button>
            </div>
          </div>
        }

        @if (step() === 3) {
          <div class="form-grid">
            <label class="field full-width">Listing title<input formControlName="title" placeholder="e.g. 2021 Toyota Corolla Hybrid — First Owner"></label>
            <label class="field">Asking price (TND)<input formControlName="askingPrice" type="number" step="0.01" min="1"></label>
            <label class="field">City<input formControlName="city" placeholder="e.g. Tunis"></label>
            <label class="field">Contact phone<input formControlName="contactPhone" placeholder="+216 ..."></label>
            <label class="full-width" style="display:flex;align-items:center;gap:8px;font-size:12px">
              <input type="checkbox" formControlName="showEmail">
              Share my email publicly on this listing
            </label>
            <label class="field full-width">Description
              <textarea formControlName="description" placeholder="Tell buyers about the car"></textarea>
            </label>
          </div>
          <div class="row-between">
            <button class="secondary-button" type="button" (click)="step.set(2)">← Back</button>
            <button class="primary-button" type="button" (click)="step.set(4)">Next: Photos →</button>
          </div>
        }

        @if (step() === 4) {
          <div class="stack">
            <p class="muted">Upload 1 to 8 photos (JPEG, PNG, or WebP, max 5 MB each). Pick the main thumbnail.</p>
            <input type="file" multiple accept="image/jpeg,image/png,image/webp" (change)="onFilesSelected($event)" />
            <div class="photo-grid">
              @for (p of photos(); track p.previewUrl; let idx = $index) {
                <div class="photo-card card">
                  <img [src]="p.previewUrl" alt="Preview" />
                  <div class="row-between" style="margin-top:6px">
                    <button type="button" class="text-button" (click)="mainIndex.set(idx)">
                      {{ mainIndex() === idx ? '★ Main photo' : 'Set as main' }}
                    </button>
                    <button type="button" class="text-button text-danger" (click)="removePhoto(idx)">Remove</button>
                  </div>
                </div>
              }
            </div>
            <div class="row-between">
              <button class="secondary-button" type="button" (click)="step.set(3)">← Back</button>
              <button class="primary-button" type="submit" [disabled]="form.invalid || !photos().length || submitting()">
                {{ submitting() ? 'Publishing…' : 'Publish listing →' }}
              </button>
            </div>
          </div>
        }
      </form>
    </div>
  `,
  styles: [`
    .step-tabs { display: flex; gap: 8px; flex-wrap: wrap; margin: 16px 0; }
    .tab { padding: 7px 12px; border-radius: 999px; border: 1px solid var(--line); background: var(--surface); color: var(--muted); font-size: 11px; font-weight: 600; cursor: pointer; }
    .tab.active { background: var(--ink); color: var(--paper); border-color: var(--ink); }
    .photo-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(160px, 1fr)); gap: 10px; }
    .photo-card { padding: 8px; }
    .photo-card img { width: 100%; aspect-ratio: 16/10; object-fit: cover; border-radius: 6px; display: block; }
  `],
})
export class SellPage {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);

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
    latitude: [36.8, Validators.required],
    longitude: [10.18, Validators.required],
    accidentFree: [true],
    accidentDescription: [''],
    conditionNotes: [''],
    title: ['', Validators.required],
    askingPrice: [45000, [Validators.required, Validators.min(1)]],
    city: ['Tunis', Validators.required],
    contactPhone: ['', Validators.required],
    showEmail: [false],
    description: ['', Validators.required],
  });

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
      accidentFree: v.accidentFree,
      accidentDescription: v.accidentDescription,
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

