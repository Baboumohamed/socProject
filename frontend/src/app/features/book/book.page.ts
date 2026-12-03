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
    <div class="page-container">
      <p class="eyebrow">Book an inspection</p>
      <h2>Schedule with a verified garage.</h2>

      @if (auth.role() !== 'BUYER') {
        <div class="empty-state" style="margin-top:20px">
          Only Buyer accounts can submit inspection bookings (current role: {{ auth.role() }}).
        </div>
      } @else if (loading()) {
        <app-loading label="Loading car summary, packages, and verified garages…" />
      } @else {
        @if (listingDetail(); as car) {
          <div class="card row-between" style="margin:16px 0;max-width:740px">
            <div>
              <strong>{{ car.title }}</strong>
              <div class="muted">{{ car.city }} · {{ car.mileage | number:'1.0-0' }} km · {{ car.fuelType }}</div>
            </div>
            <strong>{{ car.askingPrice | number:'1.0-0' }} {{ car.currency }}</strong>
          </div>
        }

        <form [formGroup]="form" (ngSubmit)="submit()" class="card form-grid" style="margin-top:16px;max-width:740px">
          <label class="field">Inspection Package
            <select formControlName="packageId" (change)="loadSlots()">
              @for (p of packages(); track p.id) {
                <option [value]="p.id">{{ p.name }} — {{ p.price }} ({{ p.estimatedMinutes }} min)</option>
              }
            </select>
          </label>

          <label class="field">Verified Garage
            <select formControlName="garageId" (change)="loadSlots()">
              @for (g of garages(); track g.id) {
                <option [value]="g.id">{{ g.name }} ({{ g.distanceKm.toFixed(1) }} km)</option>
              }
            </select>
          </label>

          <label class="field">Inspection Date
            <input type="date" formControlName="date" (change)="loadSlots()">
          </label>

          <label class="field">Available Time Slot
            <select formControlName="slotStart">
              @if (!openSlots().length) {
                <option value="">No open slots on selected date</option>
              }
              @for (s of openSlots(); track s.start) {
                <option [value]="s.start">{{ s.start.slice(11, 16) }} – {{ s.end.slice(11, 16) }} UTC</option>
              }
            </select>
          </label>

          <div class="full-width">
            <button class="primary-button" type="submit" [disabled]="form.invalid || submitting()">
              {{ submitting() ? 'Booking…' : 'Confirm inspection booking →' }}
            </button>
          </div>
        </form>
      }
    </div>
  `,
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
      this.loadPackagesAndGarages(36.8, 10.18);
    }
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
