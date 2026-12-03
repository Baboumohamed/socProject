import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { TUNISIA_CITIES } from '../../core/data/tunisia-cities';
import { GarageReviewsResponse, NearbyGarage } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { ToastService } from '../../core/services/toast.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';
import { ModalComponent } from '../../shared/components/modal/modal.component';

@Component({
  selector: 'app-garages-page',
  standalone: true,
  imports: [ReactiveFormsModule, DatePipe, LoadingComponent, ModalComponent],
  template: `
    <div class="page-container garages-page">
      <section class="page-head">
        <p class="eyebrow">Verified Inspection Network</p>
        <h1>Find a trusted garage near you.</h1>
        <p class="muted lead">
          Every garage below is checked and approved to carry out independent 13-point car inspections.
        </p>
      </section>

      <form [formGroup]="form" (ngSubmit)="search()" class="card filter-bar">
        <label class="field">City
          <select formControlName="city" (change)="onCityChange()">
            @for (c of cities; track c.name) {
              <option [value]="c.name">{{ c.name }}</option>
            }
          </select>
        </label>

        <label class="field">Search radius
          <select formControlName="radiusKm" (change)="search()">
            <option [ngValue]="15">Within 15 km</option>
            <option [ngValue]="30">Within 30 km</option>
            <option [ngValue]="60">Within 60 km</option>
            <option [ngValue]="200">All Tunisia (200 km)</option>
          </select>
        </label>

        <div class="bar-actions">
          <button class="secondary-button" type="button" (click)="useMyLocation()" [disabled]="locating()">
            {{ locating() ? 'Locating…' : 'Use my location' }}
          </button>
          <button class="primary-button" type="submit" [disabled]="form.invalid">Find garages</button>
        </div>
      </form>

      @if (loading()) {
        <app-loading label="Searching verified garages nearby…" />
      } @else {
        <div class="results-grid">
          <div class="stack">
            @if (!garages().length) {
              <div class="empty-state">
                <p style="margin-bottom:10px">No verified garages found within {{ form.controls.radiusKm.value }} km of {{ activeAreaLabel() }}.</p>
                <button class="secondary-button" type="button" (click)="expandSearch()">Search all Tunisia</button>
              </div>
            }
            @for (g of garages(); track g.id) {
              <article class="card garage-card">
                <div class="row-between">
                  <div>
                    <h3>{{ g.name }}</h3>
                    <div class="muted">{{ g.address }}</div>
                  </div>
                  <span class="distance-pill">{{ g.distanceKm.toFixed(1) }} km away</span>
                </div>

                @if (g.servicesOffered) {
                  <p class="services">{{ g.servicesOffered }}</p>
                }

                <div class="row-between garage-foot">
                  <div class="row-actions">
                    <span class="rating-pill">
                      @if (g.reviewCount) {
                        ★ {{ (g.averageRating ?? 0).toFixed(1) }} ({{ g.reviewCount }})
                      } @else {
                        New garage
                      }
                    </span>
                    <a class="text-button" [href]="'tel:' + g.phone">{{ g.phone }}</a>
                  </div>
                  <button class="secondary-button small-btn" type="button" (click)="openReviews(g)">Reviews</button>
                </div>
              </article>
            }
          </div>

          <div class="map-wrap card">
            <iframe class="map" title="Map of verified garages" [src]="mapUrl()"></iframe>
          </div>
        </div>
      }

      <app-modal [open]="!!reviewsData()" [title]="reviewGarageName() + ' — Customer Reviews'" (closed)="reviewsData.set(null)">
        @if (reviewsData(); as data) {
          <div class="stack">
            <p class="muted">
              Average score: <strong>★ {{ data.averageRating }}</strong> from {{ data.totalReviews }}
              {{ data.totalReviews === 1 ? 'review' : 'reviews' }}
            </p>
            @if (!data.reviews.length) {
              <div class="empty-state">No customer reviews yet.</div>
            }
            @for (r of data.reviews; track r.id) {
              <div class="review-item">
                <div class="row-between">
                  <strong>{{ r.buyerName }}</strong>
                  <span class="stars">{{ '★'.repeat(r.rating) }}</span>
                </div>
                <p style="margin:6px 0 4px">{{ r.comment || 'No written comment.' }}</p>
                <small class="muted">{{ r.createdAt | date:'mediumDate' }}</small>
              </div>
            }
          </div>
        }
      </app-modal>
    </div>
  `,
  styles: [`
    .garages-page { display: grid; gap: 22px; }
    .page-head h1 { font-size: clamp(28px, 4vw, 40px); margin: 0 0 8px; }
    .lead { max-width: 580px; margin: 0; font-size: 15.5px; }

    .filter-bar {
      display: grid;
      grid-template-columns: 1fr 1fr auto;
      gap: 14px;
      align-items: end;
      padding: 20px;
    }
    .bar-actions { display: flex; gap: 10px; flex-wrap: wrap; }

    .results-grid { display: grid; grid-template-columns: .95fr 1.05fr; gap: 20px; align-items: start; }
    .garage-card { display: grid; gap: 12px; padding: 20px; }
    .garage-card h3 { margin: 0 0 3px; font-size: 17px; }
    .distance-pill {
      padding: 5px 11px;
      border-radius: 999px;
      background: var(--accent-soft);
      color: var(--accent);
      font-size: 12px;
      font-weight: 600;
      white-space: nowrap;
    }
    .services { margin: 0; font-size: 13.5px; color: var(--muted); }
    .garage-foot { padding-top: 6px; border-top: 1px solid var(--line); }
    .rating-pill { font-size: 13px; font-weight: 600; color: var(--ink); }
    .small-btn { min-height: 34px; padding: 0 14px; font-size: 12.5px; }

    .map-wrap { padding: 6px; overflow: hidden; }
    .map { width: 100%; min-height: 440px; border: 0; border-radius: 16px; display: block; }

    .review-item { padding: 14px; border-radius: 14px; background: var(--paper); border: 1px solid var(--line); }
    .stars { color: var(--warn); font-size: 14px; }

    @media (max-width: 820px) {
      .filter-bar { grid-template-columns: 1fr; }
      .results-grid { grid-template-columns: 1fr; }
    }
  `],
})
export class GaragesPage implements OnInit {
  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);
  private readonly sanitizer = inject(DomSanitizer);
  private readonly toast = inject(ToastService);

  readonly cities = TUNISIA_CITIES;
  readonly loading = signal(true);
  readonly locating = signal(false);
  readonly garages = signal<NearbyGarage[]>([]);
  readonly reviewsData = signal<GarageReviewsResponse | null>(null);
  readonly reviewGarageName = signal('');
  readonly activeAreaLabel = signal('Tunis');
  readonly mapUrl = signal<SafeResourceUrl>(this.buildMapUrl(36.8065, 10.1815));

  readonly form = this.fb.nonNullable.group({
    city: ['Tunis', Validators.required],
    latitude: [36.8065, [Validators.required, Validators.min(-90), Validators.max(90)]],
    longitude: [10.1815, [Validators.required, Validators.min(-180), Validators.max(180)]],
    radiusKm: [60, [Validators.required, Validators.min(1), Validators.max(200)]],
  });

  ngOnInit(): void {
    this.search();
  }

  onCityChange(): void {
    const city = this.cities.find((c) => c.name === this.form.controls.city.value);
    if (!city) return;
    this.activeAreaLabel.set(city.name);
    this.form.patchValue({ latitude: city.latitude, longitude: city.longitude });
    this.search();
  }

  useMyLocation(): void {
    if (!navigator.geolocation) {
      this.toast.error('Location is not supported by your browser. Please pick a city instead.');
      return;
    }
    this.locating.set(true);
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        this.locating.set(false);
        this.activeAreaLabel.set('your location');
        this.form.patchValue({
          latitude: Number(pos.coords.latitude.toFixed(5)),
          longitude: Number(pos.coords.longitude.toFixed(5)),
        });
        this.search();
      },
      () => {
        this.locating.set(false);
        this.toast.info('Could not access your location. Showing garages by selected city.');
      },
      { timeout: 6000 }
    );
  }

  expandSearch(): void {
    this.form.patchValue({ radiusKm: 200 });
    this.search();
  }

  search(): void {
    const { latitude, longitude, radiusKm } = this.form.getRawValue();
    this.loading.set(true);
    this.mapUrl.set(this.buildMapUrl(latitude, longitude));
    this.api.getNearbyGarages(latitude, longitude, radiusKm).subscribe({
      next: (list) => {
        this.garages.set(list);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  openReviews(g: NearbyGarage): void {
    this.reviewGarageName.set(g.name);
    this.api.getGarageReviews(g.id).subscribe({
      next: (res) => this.reviewsData.set(res),
    });
  }

  private buildMapUrl(lat: number, lon: number): SafeResourceUrl {
    const d = 0.08;
    const raw = `https://www.openstreetmap.org/export/embed.html?bbox=${lon - d},${lat - d},${lon + d},${lat + d}&layer=mapnik&marker=${lat},${lon}`;
    return this.sanitizer.bypassSecurityTrustResourceUrl(raw);
  }
}
