import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { GarageReviewsResponse, NearbyGarage } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';
import { ModalComponent } from '../../shared/components/modal/modal.component';

@Component({
  selector: 'app-garages-page',
  standalone: true,
  imports: [ReactiveFormsModule, DatePipe, LoadingComponent, ModalComponent],
  template: `
    <div class="page-container">
      <p class="eyebrow">Independent network</p>
      <h2>Find a verified garage nearby.</h2>

      <form [formGroup]="form" (ngSubmit)="search()" class="card form-grid" style="margin:20px 0">
        <label class="field">Latitude<input formControlName="latitude" type="number" step="any"></label>
        <label class="field">Longitude<input formControlName="longitude" type="number" step="any"></label>
        <label class="field">Radius (km)<input formControlName="radiusKm" type="number" min="1" max="200"></label>
        <div style="display:flex;align-items:end">
          <button class="primary-button" type="submit" [disabled]="form.invalid">Search garages</button>
        </div>
      </form>

      @if (loading()) {
        <app-loading label="Searching verified garages…" />
      } @else {
        <div class="results-grid">
          <div class="stack">
            @if (!garages().length) {
              <div class="empty-state">No approved garages found within this radius.</div>
            }
            @for (g of garages(); track g.id) {
              <article class="card stack">
                <div class="row-between">
                  <strong>{{ g.name }}</strong>
                  <span class="muted">{{ g.distanceKm.toFixed(1) }} km</span>
                </div>
                <small class="muted">{{ g.address }} · {{ g.phone }}</small>
                @if (g.servicesOffered) {
                  <small class="muted">{{ g.servicesOffered }}</small>
                }
                <div class="row-between">
                  <small class="muted">
                    {{ g.reviewCount ? ('★ ' + (g.averageRating ?? 0).toFixed(1) + ' (' + g.reviewCount + ' reviews)') : 'No reviews yet' }}
                  </small>
                  <button class="text-button" type="button" (click)="openReviews(g)">Read reviews</button>
                </div>
              </article>
            }
          </div>
          <iframe class="map" title="Map of verified garages" [src]="mapUrl()"></iframe>
        </div>
      }

      <app-modal [open]="!!reviewsData()" [title]="reviewGarageName() + ' — Reviews'" (closed)="reviewsData.set(null)">
        @if (reviewsData(); as data) {
          <div class="stack">
            <p class="muted">Average rating: ★ {{ data.averageRating }} ({{ data.totalReviews }} reviews)</p>
            @if (!data.reviews.length) {
              <div class="empty-state">No reviews submitted yet.</div>
            }
            @for (r of data.reviews; track r.id) {
              <div class="card">
                <div class="row-between">
                  <strong>{{ r.buyerName }}</strong>
                  <span>{{ '★'.repeat(r.rating) }}</span>
                </div>
                <p style="margin:6px 0 4px">{{ r.comment || 'No comment' }}</p>
                <small class="muted">{{ r.createdAt | date:'mediumDate' }}</small>
              </div>
            }
          </div>
        }
      </app-modal>
    </div>
  `,
  styles: [`
    .results-grid { display: grid; grid-template-columns: .9fr 1.1fr; gap: 18px; align-items: start; }
    .map { width: 100%; min-height: 360px; border: 1px solid var(--line); border-radius: 12px; }
    @media (max-width: 780px) { .results-grid { grid-template-columns: 1fr; } }
  `],
})
export class GaragesPage implements OnInit {
  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);
  private readonly sanitizer = inject(DomSanitizer);

  readonly loading = signal(true);
  readonly garages = signal<NearbyGarage[]>([]);
  readonly reviewsData = signal<GarageReviewsResponse | null>(null);
  readonly reviewGarageName = signal('');
  readonly mapUrl = signal<SafeResourceUrl>(this.buildMapUrl(36.8, 10.18));

  readonly form = this.fb.nonNullable.group({
    latitude: [36.8, [Validators.required, Validators.min(-90), Validators.max(90)]],
    longitude: [10.18, [Validators.required, Validators.min(-180), Validators.max(180)]],
    radiusKm: [50, [Validators.required, Validators.min(1), Validators.max(200)]],
  });

  ngOnInit(): void {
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
