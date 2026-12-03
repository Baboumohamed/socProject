import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Listing } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { AuthService } from '../../core/services/auth.service';
import { ToastService } from '../../core/services/toast.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';
import { ModalComponent } from '../../shared/components/modal/modal.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-cars-page',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, LoadingComponent, ModalComponent, StatusBadgeComponent],
  template: `
    <div class="page-container">
      <p class="eyebrow">Marketplace</p>
      <h2>Find your next car.</h2>

      <form [formGroup]="searchForm" (ngSubmit)="search()" class="card form-grid" style="margin: 20px 0">
        <label class="field">Make<input formControlName="make" placeholder="e.g. Toyota"></label>
        <label class="field">Model<input formControlName="model" placeholder="e.g. Corolla"></label>
        <label class="field">Location<input formControlName="location" placeholder="Tunis"></label>
        <label class="field">Fuel type
          <select formControlName="fuelType">
            <option value="">Any</option>
            <option value="Petrol">Petrol</option>
            <option value="Diesel">Diesel</option>
            <option value="Hybrid">Hybrid</option>
            <option value="Electric">Electric</option>
          </select>
        </label>
        <label class="field">Max price<input formControlName="maxPrice" type="number" min="0"></label>
        <label class="field">Max mileage (km)<input formControlName="maxMileage" type="number" min="0"></label>
        <div class="full-width row-actions">
          <button class="primary-button" type="submit">Search listings</button>
          <button class="secondary-button" type="button" (click)="reset()">Reset</button>
        </div>
      </form>

      @if (loading()) {
        <app-loading label="Loading available vehicles…" />
      } @else if (error()) {
        <div class="empty-state">{{ error() }}</div>
      } @else if (!listings().length) {
        <div class="empty-state">No cars match your filters right now.</div>
      } @else {
        <div class="card-grid">
          @for (item of listings(); track item.id) {
            <article class="card stack">
              <div class="row-between">
                <h3>{{ item.year }} {{ item.make }} {{ item.model }}</h3>
                <app-status-badge [status]="item.status" />
              </div>
              <p class="muted">{{ item.mileage.toLocaleString() }} km · {{ item.fuelType }} · {{ item.transmission }} · {{ item.location }}</p>
              <p>{{ item.description }}</p>
              <div class="row-between">
                <strong>{{ item.askingPrice }} {{ item.currency }}</strong>
                <div class="row-actions">
                  <button class="text-button" type="button" (click)="selected.set(item)">Details</button>
                  <a class="primary-button" [routerLink]="['/book']" [queryParams]="{ listingId: item.id }">Inspect this car</a>
                </div>
              </div>
            </article>
          }
        </div>
      }

      <app-modal [open]="!!selected()" [title]="selected() ? selected()!.year + ' ' + selected()!.make + ' ' + selected()!.model : ''" (closed)="selected.set(null)">
        @if (selected(); as car) {
          <div class="stack">
            <p><strong>Price:</strong> {{ car.askingPrice }} {{ car.currency }}</p>
            <p><strong>Specs:</strong> {{ car.mileage.toLocaleString() }} km · {{ car.fuelType }} · {{ car.transmission }}</p>
            <p><strong>Location:</strong> {{ car.location }}</p>
            <p>{{ car.description }}</p>
            @if (car.additionalInfo) {
              <p class="muted">{{ car.additionalInfo }}</p>
            }
            <div class="row-actions">
              <a class="primary-button" [routerLink]="['/book']" [queryParams]="{ listingId: car.id }">Inspect this car →</a>
              <button class="secondary-button" type="button" (click)="contactSeller(car)">Contact seller</button>
            </div>
          </div>
        }
      </app-modal>
    </div>
  `,
})
export class CarsPage implements OnInit {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly toast = inject(ToastService);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);

  readonly loading = signal(true);
  readonly error = signal('');
  readonly listings = signal<Listing[]>([]);
  readonly selected = signal<Listing | null>(null);

  readonly searchForm = this.fb.nonNullable.group({
    make: [''],
    model: [''],
    location: [''],
    fuelType: [''],
    maxPrice: [''],
    maxMileage: [''],
  });

  ngOnInit(): void {
    this.loadAll();
  }

  loadAll(): void {
    this.loading.set(true);
    this.error.set('');
    this.api.getListings().subscribe({
      next: (data) => {
        this.listings.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Could not load marketplace listings.');
        this.loading.set(false);
      },
    });
  }

  search(): void {
    this.loading.set(true);
    this.error.set('');
    this.api.searchListings(this.searchForm.getRawValue()).subscribe({
      next: (page) => {
        this.listings.set(page.content ?? []);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Search failed.');
        this.loading.set(false);
      },
    });
  }

  reset(): void {
    this.searchForm.reset();
    this.loadAll();
  }

  contactSeller(car: Listing): void {
    if (!this.auth.isAuthenticated()) {
      void this.router.navigate(['/login'], { queryParams: { returnUrl: '/cars' } });
      return;
    }
    if (this.auth.role() !== 'BUYER') {
      this.toast.error('Only Buyer accounts can send purchase inquiries.');
      return;
    }
    this.api.createInquiry(car.id, `Interested in ${car.year} ${car.make} ${car.model}. Is it available for inspection?`).subscribe({
      next: () => {
        this.toast.success('Inquiry sent to seller.');
        this.selected.set(null);
      },
    });
  }
}

