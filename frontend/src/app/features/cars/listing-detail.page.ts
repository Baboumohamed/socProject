import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, inject, input, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { PublicListingDetail } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { AuthService } from '../../core/services/auth.service';
import { ToastService } from '../../core/services/toast.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-listing-detail-page',
  standalone: true,
  imports: [DatePipe, DecimalPipe, RouterLink, LoadingComponent, StatusBadgeComponent],
  template: `
    <div class="page-container">
      <a class="text-button" routerLink="/">← Back to marketplace</a>

      @if (loading()) {
        <app-loading label="Loading vehicle details…" />
      } @else if (!detail()) {
        <div class="empty-state" style="margin-top:16px">Listing not found or no longer available.</div>
      } @else {
        @if (detail(); as car) {
          <div class="detail-grid" style="margin-top:16px">
            <div class="stack">
              <div class="main-photo card">
                @if (activeImage()) {
                  <img [src]="activeImage()" [alt]="car.title" />
                } @else {
                  <div class="placeholder">No photos uploaded</div>
                }
              </div>
              @if (car.images.length > 1) {
                <div class="thumbs">
                  @for (img of car.images; track img.id) {
                    <button type="button" class="thumb-btn" [class.active]="activeImage() === img.url" (click)="activeImage.set(img.url)">
                      <img [src]="img.url" [alt]="car.title + ' thumbnail'" loading="lazy" />
                    </button>
                  }
                </div>
              }

              <div class="card stack">
                <h3>Description</h3>
                <p style="margin:0;line-height:1.6">{{ car.description }}</p>
              </div>
            </div>

            <div class="stack">
              <div class="card stack">
                <div class="row-between">
                  <app-status-badge [status]="car.accidentFree ? 'No accident' : 'Accidented'" />
                  @if (car.inspectedByAutoInspect && car.latestReportTicketId) {
                    <a class="inspected-badge" [routerLink]="['/report', car.latestReportTicketId]">✓ Inspected by AutoInspect</a>
                  }
                </div>
                <h1 style="margin:0;font-size:26px">{{ car.title }}</h1>
                <div class="price">{{ car.askingPrice | number:'1.0-0' }} {{ car.currency }}</div>
                <div class="muted">{{ car.city }} · Listed {{ car.createdAt | date:'mediumDate' }}</div>

                <div class="row-actions" style="margin-top:8px">
                  @if (car.contactPhone) {
                    <a class="secondary-button" [href]="'tel:' + car.contactPhone">Call seller ({{ car.contactPhone }})</a>
                  }
                  <button class="primary-button" type="button" (click)="requestInspection(car)">
                    Request a garage inspection →
                  </button>
                </div>
              </div>

              <div class="card stack">
                <h3>Seller Contact</h3>
                <p class="muted" style="margin:0">Contact the seller directly to arrange a visit.</p>
                <div><strong>Name:</strong> {{ car.sellerName }}</div>
                @if (car.contactPhone) {
                  <div><strong>Phone:</strong> <a class="text-button" [href]="'tel:' + car.contactPhone">{{ car.contactPhone }}</a></div>
                }
                @if (car.contactEmail) {
                  <div><strong>Email:</strong> <a class="text-button" [href]="'mailto:' + car.contactEmail">{{ car.contactEmail }}</a></div>
                }
              </div>

              <div class="card">
                <h3 style="margin-bottom:12px">Vehicle Characteristics</h3>
                <dl class="specs">
                  <dt>Make / Model</dt><dd>{{ car.make }} {{ car.model }}</dd>
                  <dt>Year</dt><dd>{{ car.year }}</dd>
                  <dt>Mileage</dt><dd>{{ car.mileage | number:'1.0-0' }} km</dd>
                  <dt>Fuel</dt><dd>{{ car.fuelType }}</dd>
                  <dt>Transmission</dt><dd>{{ car.transmission }}</dd>
                  <dt>Color</dt><dd>{{ car.color || 'Not specified' }}</dd>
                  <dt>Owners</dt><dd>{{ car.ownersCount }}</dd>
                  <dt>Accident history</dt>
                  <dd>{{ car.accidentFree ? 'No' : 'Yes' }}{{ car.accidentDescription ? ' — ' + car.accidentDescription : '' }}</dd>
                  @if (car.conditionNotes) {
                    <dt>Condition notes</dt><dd>{{ car.conditionNotes }}</dd>
                  }
                  @if (car.vin) {
                    <dt>VIN</dt><dd>{{ car.vin }}</dd>
                  }
                  <dt>City</dt><dd>{{ car.city }}</dd>
                </dl>
              </div>
            </div>
          </div>
        }
      }
    </div>
  `,
  styles: [`
    .detail-grid { display: grid; grid-template-columns: 1.05fr .95fr; gap: 22px; align-items: start; }
    .main-photo { padding: 0; overflow: hidden; aspect-ratio: 16/10; }
    .main-photo img { width: 100%; height: 100%; object-fit: cover; display: block; }
    .placeholder { width: 100%; height: 100%; display: grid; place-items: center; color: var(--muted); }
    .thumbs { display: flex; gap: 8px; flex-wrap: wrap; }
    .thumb-btn { padding: 0; border: 2px solid transparent; border-radius: 8px; overflow: hidden; width: 78px; height: 54px; cursor: pointer; background: var(--surface); }
    .thumb-btn.active { border-color: var(--accent); }
    .thumb-btn img { width: 100%; height: 100%; object-fit: cover; display: block; }
    .price { font-size: 24px; font-weight: 800; }
    .inspected-badge { padding: 4px 10px; border-radius: 999px; font-size: 11px; font-weight: 700; background: #e9f5d8; color: #365314; }
    .specs { display: grid; grid-template-columns: 140px 1fr; gap: 8px 12px; margin: 0; font-size: 12px; }
    dt { color: var(--muted); font-weight: 600; }
    dd { margin: 0; }
    @media (max-width: 820px) { .detail-grid { grid-template-columns: 1fr; } }
  `],
})
export class ListingDetailPage implements OnInit {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly toast = inject(ToastService);
  private readonly router = inject(Router);

  readonly id = input.required<string>();
  readonly loading = signal(true);
  readonly detail = signal<PublicListingDetail | null>(null);
  readonly activeImage = signal<string | null>(null);

  ngOnInit(): void {
    this.api.getPublicListingDetail(Number(this.id())).subscribe({
      next: (d) => {
        this.detail.set(d);
        const main = d.images.find((i) => i.main) ?? d.images[0];
        this.activeImage.set(main ? main.url : null);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  requestInspection(car: PublicListingDetail): void {
    if (!this.auth.isAuthenticated()) {
      this.toast.info('Create an account or sign in to request an inspection');
      void this.router.navigate(['/login'], { queryParams: { returnUrl: `/book?listingId=${car.id}` } });
      return;
    }
    if (this.auth.role() === 'BUYER') {
      void this.router.navigate(['/book'], { queryParams: { listingId: car.id } });
      return;
    }
    this.toast.error('Only Buyer accounts can book an inspection (sellers cannot inspect their own car).');
  }
}

