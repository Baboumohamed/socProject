import { DecimalPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { PublicListingSummary } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { AuthService } from '../../core/services/auth.service';
import { ToastService } from '../../core/services/toast.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';

@Component({
  selector: 'app-cars-page',
  standalone: true,
  imports: [DecimalPipe, ReactiveFormsModule, RouterLink, LoadingComponent],
  template: `
    <div class="page-container">
      <section class="slim-hero row-between">
        <div>
          <p class="eyebrow"><span class="live-dot"></span> Independent Marketplace</p>
          <h1>Find your next car. <span>Inspect before you buy.</span></h1>
        </div>
        <div class="row-actions">
          <button class="primary-button" type="button" (click)="goSell()">Sell your car →</button>
          <a class="secondary-button" routerLink="/garages">Verified garages</a>
        </div>
      </section>

      <form [formGroup]="searchForm" (ngSubmit)="search()" class="card form-grid" style="margin: 20px 0">
        <label class="field">Make<input formControlName="make" placeholder="e.g. Toyota"></label>
        <label class="field">Model<input formControlName="model" placeholder="e.g. Corolla"></label>
        <label class="field">City<input formControlName="city" placeholder="e.g. Tunis"></label>
        <label class="field">Fuel type
          <select formControlName="fuelType">
            <option value="">Any fuel</option>
            <option value="Petrol">Petrol</option>
            <option value="Diesel">Diesel</option>
            <option value="Hybrid">Hybrid</option>
            <option value="Electric">Electric</option>
          </select>
        </label>
        <label class="field">Max price (TND)<input formControlName="maxPrice" type="number" min="0"></label>
        <label class="field">Max mileage (km)<input formControlName="maxMileage" type="number" min="0"></label>
        <label class="field">Accident history
          <select formControlName="accidentFree">
            <option value="">All vehicles</option>
            <option value="true">No accident only</option>
            <option value="false">Accidented only</option>
          </select>
        </label>
        <div class="row-actions" style="align-items:end">
          <button class="primary-button" type="submit">Search cars</button>
          <button class="secondary-button" type="button" (click)="reset()">Reset</button>
        </div>
      </form>

      @if (loading()) {
        <app-loading label="Loading marketplace listings…" />
      } @else if (error()) {
        <div class="empty-state">{{ error() }}</div>
      } @else if (!listings().length) {
        <div class="empty-state">No cars match your filters right now.</div>
      } @else {
        <div class="card-grid">
          @for (item of listings(); track item.id) {
            <a class="car-card card" [routerLink]="['/cars', item.id]">
              <div class="thumb-wrap">
                @if (item.mainImageUrl) {
                  <img [src]="item.mainImageUrl" [alt]="item.title" loading="lazy" />
                } @else {
                  <div class="placeholder">No photo</div>
                }
                <span class="acc-badge" [class.accidented]="!item.accidentFree">
                  {{ item.accidentFree ? 'No accident' : 'Accidented' }}
                </span>
              </div>
              <div class="stack" style="gap:6px;margin-top:12px">
                <h3 style="margin:0;font-size:16px">{{ item.title }}</h3>
                <div class="price">{{ item.askingPrice | number:'1.0-0' }} {{ item.currency }}</div>
                <div class="muted">{{ item.city }} · {{ item.mileage | number:'1.0-0' }} km · {{ item.fuelType }}</div>
              </div>
            </a>
          }
        </div>
      }
    </div>
  `,
  styles: [`
    .slim-hero { padding: 12px 0 8px; }
    .slim-hero h1 { font-size: clamp(28px, 3.6vw, 42px); letter-spacing: -1.4px; margin: 0; }
    .slim-hero h1 span { color: var(--muted); }
    .car-card { display: block; transition: transform .15s, border-color .15s; }
    .car-card:hover { transform: translateY(-2px); border-color: var(--accent); }
    .thumb-wrap { position: relative; aspect-ratio: 16/10; border-radius: 9px; overflow: hidden; background: var(--line); }
    .thumb-wrap img { width: 100%; height: 100%; object-fit: cover; display: block; }
    .placeholder { width: 100%; height: 100%; display: grid; place-items: center; color: var(--muted); font-size: 12px; }
    .acc-badge { position: absolute; top: 8px; left: 8px; padding: 4px 9px; border-radius: 999px; font-size: 10px; font-weight: 700; background: #e9f5d8; color: #365314; }
    .acc-badge.accidented { background: #fde8e5; color: #991b1b; }
    .price { font-size: 17px; font-weight: 700; color: var(--ink); }
  `],
})
export class CarsPage implements OnInit {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly toast = inject(ToastService);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);

  readonly loading = signal(true);
  readonly error = signal('');
  readonly listings = signal<PublicListingSummary[]>([]);

  readonly searchForm = this.fb.nonNullable.group({
    make: [''],
    model: [''],
    city: [''],
    fuelType: [''],
    maxPrice: [''],
    maxMileage: [''],
    accidentFree: [''],
  });

  ngOnInit(): void {
    this.search();
  }

  search(): void {
    this.loading.set(true);
    this.error.set('');
    this.api.getPublicListings(this.searchForm.getRawValue()).subscribe({
      next: (page) => {
        this.listings.set(page.content ?? []);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Could not load marketplace listings.');
        this.loading.set(false);
      },
    });
  }

  reset(): void {
    this.searchForm.reset();
    this.search();
  }

  goSell(): void {
    if (!this.auth.isAuthenticated()) {
      void this.router.navigate(['/register'], { queryParams: { role: 'SELLER', returnUrl: '/sell' } });
      return;
    }
    if (this.auth.role() === 'SELLER') {
      void this.router.navigateByUrl('/sell');
      return;
    }
    this.toast.error('A Seller account is required to publish a listing.');
  }
}
