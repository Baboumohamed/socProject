import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, inject, input, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { PublicListingDetail } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { AuthService } from '../../core/services/auth.service';
import { ToastService } from '../../core/services/toast.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';

@Component({
  selector: 'app-listing-detail-page',
  standalone: true,
  imports: [DatePipe, DecimalPipe, RouterLink, LoadingComponent],
  template: `
    <div class="page-container">
      <a class="back-link" routerLink="/">‹ Back to all cars</a>

      @if (loading()) {
        <app-loading label="Loading car details…" />
      } @else if (!detail()) {
        <div class="empty-state" style="margin-top:20px">
          This car is no longer listed or could not be found.
        </div>
      } @else {
        @if (detail(); as car) {
          <div class="detail-grid">
            <div class="stack">
              <div class="main-photo">
                @if (activeImage()) {
                  <img [src]="activeImage()" [alt]="car.title" />
                } @else {
                  <div class="placeholder">No photos uploaded</div>
                }
              </div>

              @if (car.images.length > 1) {
                <div class="thumbs">
                  @for (img of car.images; track img.id) {
                    <button
                      type="button"
                      class="thumb-btn"
                      [class.active]="activeImage() === img.url"
                      (click)="activeImage.set(img.url)"
                      aria-label="View photo"
                    >
                      <img [src]="img.url" [alt]="car.title + ' photo'" loading="lazy" />
                    </button>
                  }
                </div>
              }

              <div class="card stack">
                <h3>About this car</h3>
                <p class="description">{{ car.description }}</p>
                @if (car.conditionNotes) {
                  <div class="notes-box">
                    <strong>Seller's maintenance notes</strong>
                    <p>{{ car.conditionNotes }}</p>
                  </div>
                }
              </div>
            </div>

            <div class="stack">
              <div class="card stack summary-card">
                @if (car.inspectedByAutoInspect && car.latestReportTicketId) {
                  <a class="inspected-badge" [routerLink]="['/report', car.latestReportTicketId]">
                    ✓ Checked by an AutoInspect mechanic — View report ›
                  </a>
                }

                <div>
                  <h1>{{ car.title }}</h1>
                  <div class="muted">{{ car.city }} · Listed {{ car.createdAt | date:'mediumDate' }}</div>
                </div>

                <div class="price">{{ car.askingPrice | number:'1.0-0' }} <span>{{ car.currency }}</span></div>

                <div class="cta-stack">
                  <button class="primary-button full-btn" type="button" (click)="requestInspection(car)">
                    Book a Mechanic Inspection
                  </button>
                  <p class="cta-hint">
                    Have a certified local garage inspect this car before you agree on a price.
                  </p>
                  @if (car.contactPhone) {
                    <a class="secondary-button full-btn" [href]="'tel:' + car.contactPhone">
                      Call seller ({{ car.contactPhone }})
                    </a>
                  }
                </div>
              </div>

              <div class="card stack">
                <h3>Key Facts</h3>
                <div class="spec-grid">
                  <div class="spec-tile">
                    <span class="spec-label">Brand &amp; Model</span>
                    <strong>{{ car.make }} {{ car.model }}</strong>
                  </div>
                  <div class="spec-tile">
                    <span class="spec-label">Year</span>
                    <strong>{{ car.year }}</strong>
                  </div>
                  <div class="spec-tile">
                    <span class="spec-label">Distance Driven</span>
                    <strong>{{ car.mileage | number:'1.0-0' }} km</strong>
                  </div>
                  <div class="spec-tile">
                    <span class="spec-label">Fuel</span>
                    <strong>{{ car.fuelType }}</strong>
                  </div>
                  <div class="spec-tile">
                    <span class="spec-label">Gearbox</span>
                    <strong>{{ car.transmission }}</strong>
                  </div>
                  <div class="spec-tile">
                    <span class="spec-label">Color</span>
                    <strong>{{ car.color || 'Not specified' }}</strong>
                  </div>
                  <div class="spec-tile">
                    <span class="spec-label">Previous Owners</span>
                    <strong>{{ car.ownersCount }}</strong>
                  </div>
                  <div class="spec-tile">
                    <span class="spec-label">City</span>
                    <strong>{{ car.city }}</strong>
                  </div>
                </div>
                @if (car.vin) {
                  <div class="vin-line">
                    <span class="muted">Vehicle ID (VIN):</span>
                    <code>{{ car.vin }}</code>
                  </div>
                }
              </div>

              <div class="card stack">
                <h3>Seller Contact</h3>
                <p class="muted" style="margin:0">Reach out directly to see the car in person.</p>
                <div class="contact-list">
                  <div><span class="muted">Seller:</span> <strong>{{ car.sellerName }}</strong></div>
                  @if (car.contactPhone) {
                    <div>
                      <span class="muted">Phone:</span>
                      <a class="text-button" [href]="'tel:' + car.contactPhone">{{ car.contactPhone }}</a>
                    </div>
                  }
                  @if (car.contactEmail) {
                    <div>
                      <span class="muted">Email:</span>
                      <a class="text-button" [href]="'mailto:' + car.contactEmail">{{ car.contactEmail }}</a>
                    </div>
                  }
                </div>
              </div>
            </div>
          </div>
        }
      }
    </div>
  `,
  styles: [`
    .back-link {
      display: inline-flex;
      align-items: center;
      gap: 4px;
      color: var(--accent);
      font-size: 14px;
      font-weight: 500;
      margin-bottom: 18px;
    }
    .back-link:hover { text-decoration: underline; }

    .detail-grid {
      display: grid;
      grid-template-columns: 1.15fr .85fr;
      gap: 24px;
      align-items: start;
    }
    .main-photo {
      border-radius: 22px;
      overflow: hidden;
      aspect-ratio: 16 / 10;
      background: var(--surface-subtle);
      border: 1px solid var(--line);
      box-shadow: var(--shadow-sm);
    }
    .main-photo img { width: 100%; height: 100%; object-fit: cover; display: block; }
    .placeholder { width: 100%; height: 100%; display: grid; place-items: center; color: var(--muted); }

    .thumbs { display: flex; gap: 10px; flex-wrap: wrap; }
    .thumb-btn {
      padding: 0;
      border: 2px solid transparent;
      border-radius: 12px;
      overflow: hidden;
      width: 84px;
      height: 58px;
      cursor: pointer;
      background: var(--surface);
      transition: border-color .15s ease, transform .15s ease;
    }
    .thumb-btn:hover { transform: translateY(-1px); }
    .thumb-btn.active { border-color: var(--accent); }
    .thumb-btn img { width: 100%; height: 100%; object-fit: cover; display: block; }

    .description { margin: 0; line-height: 1.65; font-size: 15px; color: var(--ink); }
    .notes-box {
      padding: 14px 16px;
      border-radius: 14px;
      background: var(--paper);
      border: 1px solid var(--line);
      display: grid;
      gap: 4px;
    }
    .notes-box strong { font-size: 13px; }
    .notes-box p { margin: 0; font-size: 13.5px; color: var(--muted); }

    .summary-card h1 { margin: 0 0 4px; font-size: 26px; line-height: 1.2; }
    .price {
      font-size: 30px;
      font-weight: 700;
      letter-spacing: -0.03em;
      color: var(--ink);
    }
    .price span { font-size: 16px; font-weight: 500; color: var(--muted); }

    .inspected-badge {
      display: inline-flex;
      align-items: center;
      padding: 8px 14px;
      border-radius: 12px;
      font-size: 13px;
      font-weight: 600;
      background: var(--success-soft);
      color: var(--success);
    }

    .cta-stack { display: grid; gap: 10px; }
    .full-btn { width: 100%; }
    .cta-hint { margin: 0; font-size: 12.5px; color: var(--muted); text-align: center; }

    .spec-grid {
      display: grid;
      grid-template-columns: repeat(2, minmax(0, 1fr));
      gap: 10px;
    }
    .spec-tile {
      padding: 12px 14px;
      border-radius: 14px;
      background: var(--paper);
      display: grid;
      gap: 3px;
    }
    .spec-label { font-size: 12px; color: var(--muted); }
    .spec-tile strong { font-size: 14px; font-weight: 600; }

    .vin-line {
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 12.5px;
      padding-top: 4px;
    }
    .vin-line code { font-family: ui-monospace, SFMono-Regular, monospace; color: var(--ink); }

    .contact-list { display: grid; gap: 8px; font-size: 14px; }

    @media (max-width: 860px) {
      .detail-grid { grid-template-columns: 1fr; }
    }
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
      this.toast.info('Sign in or create a free Buyer account to book an inspection.');
      void this.router.navigate(['/login'], { queryParams: { returnUrl: `/book?listingId=${car.id}` } });
      return;
    }
    if (this.auth.role() === 'BUYER') {
      void this.router.navigate(['/book'], { queryParams: { listingId: car.id } });
      return;
    }
    this.toast.error('Please use a Buyer account to book an inspection.');
  }
}
