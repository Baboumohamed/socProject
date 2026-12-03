import { DecimalPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { forkJoin } from 'rxjs';
import { AvailableSlot, InspectionPackage, NearbyGarage, PublicListingDetail } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { AuthService } from '../../core/services/auth.service';
import { ToastService } from '../../core/services/toast.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';

@Component({
  selector: 'app-book-page',
  standalone: true,
  imports: [DecimalPipe, ReactiveFormsModule, LoadingComponent],
  template: `
    <div class="page-container book-wrap">
      <div>
        <p class="eyebrow">Book an Inspection</p>
        <h1>Pick a package, garage, and time.</h1>
        <p class="muted">A certified mechanic will inspect the car and send you a clear report.</p>
      </div>

      @if (auth.role() !== 'BUYER') {
        <div class="empty-state">
          Please sign in with a Buyer account to book a car inspection.
        </div>
      } @else if (loading()) {
        <app-loading label="Loading packages, garages, and available times…" />
      } @else {
        @if (listingDetail(); as car) {
          <div class="card row-between car-banner">
            <div>
              <span class="muted">Selected vehicle</span>
              <strong style="display:block;font-size:17px">{{ car.title }}</strong>
              <span class="muted">{{ car.city }} · {{ car.mileage | number:'1.0-0' }} km · {{ car.fuelType }}</span>
            </div>
            <div class="banner-price">{{ car.askingPrice | number:'1.0-0' }} {{ car.currency }}</div>
          </div>
        }

        <form [formGroup]="form" (ngSubmit)="submit()" class="stack">
          <div class="card stack">
            <h3>1. Choose an inspection package</h3>
            <div class="choice-grid">
              @for (p of packages(); track p.id) {
                <button
                  type="button"
                  class="choice-card"
                  [class.selected]="form.controls.packageId.value === p.id"
                  (click)="selectPackage(p.id)"
                >
                  <div class="row-between">
                    <strong>{{ p.name }}</strong>
                    <span class="choice-price">{{ p.price }} TND</span>
                  </div>
                  <p class="muted">{{ p.description }}</p>
                  <small class="muted">Takes about {{ p.estimatedMinutes }} min</small>
                </button>
              }
            </div>
          </div>

          <div class="card stack">
            <h3>2. Choose a verified garage</h3>
            <div class="choice-grid">
              @for (g of garages(); track g.id) {
                <button
                  type="button"
                  class="choice-card"
                  [class.selected]="form.controls.garageId.value === g.id"
                  (click)="selectGarage(g.id)"
                >
                  <div class="row-between">
                    <strong>{{ g.name }}</strong>
                    <span class="choice-meta">{{ g.distanceKm.toFixed(1) }} km</span>
                  </div>
                  <small class="muted">{{ g.address }}</small>
                  @if (g.reviewCount) {
                    <small class="muted">★ {{ (g.averageRating ?? 0).toFixed(1) }} ({{ g.reviewCount }} reviews)</small>
                  }
                </button>
              }
            </div>
          </div>

          <div class="card stack">
            <h3>3. Pick a date and time</h3>
            <div class="date-row">
              <label class="field">Preferred date
                <input type="date" formControlName="date" (change)="loadSlots()">
              </label>
            </div>

            <div>
              <span class="field-label">Available times</span>
              @if (!openSlots().length) {
                <p class="muted" style="margin-top:8px">No open time slots on this date. Try picking another day.</p>
              } @else {
                <div class="slot-pills">
                  @for (s of openSlots(); track s.start) {
                    <button
                      type="button"
                      class="slot-pill"
                      [class.selected]="form.controls.slotStart.value === s.start"
                      (click)="form.patchValue({ slotStart: s.start })"
                    >
                      {{ s.start.slice(11, 16) }} – {{ s.end.slice(11, 16) }}
                    </button>
                  }
                </div>
              }
            </div>
          </div>

          <div class="row-between">
            <span class="muted">You can track progress live in your account after booking.</span>
            <button class="primary-button" type="submit" [disabled]="form.invalid || submitting()">
              {{ submitting() ? 'Booking…' : 'Confirm inspection booking' }}
            </button>
          </div>
        </form>
      }
    </div>
  `,
  styles: [`
    .book-wrap { max-width: 840px; display: grid; gap: 20px; }
    .book-wrap h1 { font-size: clamp(26px, 3.8vw, 38px); margin: 0 0 6px; }
    .car-banner { background: var(--surface); }
    .banner-price { font-size: 20px; font-weight: 700; }

    .choice-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(240px, 1fr)); gap: 12px; }
    .choice-card {
      text-align: left;
      padding: 16px;
      border-radius: 16px;
      border: 1.5px solid var(--line-strong);
      background: var(--paper);
      color: var(--ink);
      font: inherit;
      display: grid;
      gap: 6px;
      cursor: pointer;
      transition: border-color .15s ease, background .15s ease, box-shadow .15s ease;
    }
    .choice-card p { margin: 0; font-size: 13px; }
    .choice-card:hover { border-color: var(--accent); }
    .choice-card.selected {
      border-color: var(--accent);
      background: var(--accent-soft);
      box-shadow: 0 0 0 3px var(--accent-soft);
    }
    .choice-price { font-weight: 700; color: var(--accent); font-size: 14px; }
    .choice-meta { font-size: 12.5px; color: var(--muted); font-weight: 600; }

    .date-row { max-width: 260px; }
    .field-label { font-size: 13px; font-weight: 500; color: var(--ink); display: block; margin-bottom: 10px; }
    .slot-pills { display: flex; flex-wrap: wrap; gap: 8px; }
    .slot-pill {
      padding: 9px 16px;
      border-radius: 999px;
      border: 1px solid var(--line-strong);
      background: var(--paper);
      color: var(--ink);
      font: inherit;
      font-size: 13px;
      font-weight: 500;
      cursor: pointer;
      transition: all .15s ease;
    }
    .slot-pill:hover { border-color: var(--accent); }
    .slot-pill.selected { background: var(--accent); color: var(--accent-foreground); border-color: var(--accent); }
  `],
})
export class BookPage implements OnInit {
  private readonly api = inject(ApiService);
  readonly auth = inject(AuthService);
  private readonly toast = inject(ToastService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);

  readonly loading = signal(true);
  readonly submitting = signal(false);
  readonly listingDetail = signal<PublicListingDetail | null>(null);
  readonly packages = signal<InspectionPackage[]>([]);
  readonly garages = signal<NearbyGarage[]>([]);
  readonly openSlots = signal<AvailableSlot[]>([]);

  private listingId: number | null = null;
  private vehicleId: number | null = null;
  private readonly tomorrow = new Date(Date.now() + 86400000).toISOString().slice(0, 10);

  readonly form = this.fb.nonNullable.group({
    packageId: [0, [Validators.required, Validators.min(1)]],
    garageId: [0, [Validators.required, Validators.min(1)]],
    date: [this.tomorrow, Validators.required],
    slotStart: ['', Validators.required],
  });

  ngOnInit(): void {
    const qp = this.route.snapshot.queryParamMap;
    const lid = qp.get('listingId');
    const vid = qp.get('vehicleId');
    this.listingId = lid ? Number(lid) : null;
    this.vehicleId = vid ? Number(vid) : null;

    if (!this.listingId && !this.vehicleId) {
      this.toast.info('Choose a car first');
      void this.router.navigateByUrl('/');
      return;
    }

    if (this.auth.role() !== 'BUYER') {
      this.loading.set(false);
      return;
    }

    if (this.listingId) {
      this.api.getPublicListingDetail(this.listingId).subscribe({
        next: (detail) => {
          this.listingDetail.set(detail);
          this.loadPackagesAndGarages(detail.latitude, detail.longitude);
        },
        error: () => {
          this.toast.error('Listing not found.');
          void this.router.navigateByUrl('/');
        },
      });
    } else {
      this.loadPackagesAndGarages(36.8065, 10.1815);
    }
  }

  selectPackage(id: number): void {
    this.form.patchValue({ packageId: id });
    this.loadSlots();
  }

  selectGarage(id: number): void {
    this.form.patchValue({ garageId: id });
    this.loadSlots();
  }

  private loadPackagesAndGarages(lat: number, lon: number): void {
    forkJoin({
      packages: this.api.getPackages(),
      garages: this.api.getNearbyGarages(lat, lon, 200),
    }).subscribe({
      next: ({ packages, garages }) => {
        this.packages.set(packages);
        this.garages.set(garages);
        if (packages.length) this.form.patchValue({ packageId: packages[0].id });
        if (garages.length) this.form.patchValue({ garageId: garages[0].id });
        this.loading.set(false);
        this.loadSlots();
      },
      error: () => this.loading.set(false),
    });
  }

  loadSlots(): void {
    const { garageId, packageId, date } = this.form.getRawValue();
    if (!garageId || !date) return;
    this.api.getAvailableSlots(Number(garageId), date, Number(packageId) || undefined).subscribe({
      next: (slots) => {
        const open = slots.filter((s) => s.available);
        this.openSlots.set(open);
        this.form.patchValue({ slotStart: open.length ? open[0].start : '' });
      },
    });
  }

  submit(): void {
    if (this.form.invalid) return;
    const { packageId, garageId, slotStart } = this.form.getRawValue();
    const payload = {
      vehicleId: this.listingId ? null : this.vehicleId,
      listingId: this.listingId,
      packageId: Number(packageId),
      garageId: Number(garageId),
      preferredAt: slotStart,
    };
    this.submitting.set(true);
    const idem = `ui-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`;
    this.api.createBooking(payload, true, idem).subscribe({
      next: (res) => {
        this.submitting.set(false);
        this.toast.success('Inspection booking submitted!');
        const wf = res as { referenceId?: string; id?: number };
        const ticketId = wf.referenceId ?? wf.id;
        void this.router.navigateByUrl(ticketId ? `/dashboard/tickets/${ticketId}` : '/dashboard/tickets');
      },
      error: () => this.submitting.set(false),
    });
  }
}
