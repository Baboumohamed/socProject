import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { forkJoin } from 'rxjs';
import { AvailableSlot, InspectionPackage, Listing, NearbyGarage, Vehicle } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { AuthService } from '../../core/services/auth.service';
import { ToastService } from '../../core/services/toast.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';

@Component({
  selector: 'app-book-page',
  standalone: true,
  imports: [ReactiveFormsModule, LoadingComponent],
  template: `
    <div class="page-container">
      <p class="eyebrow">Book an inspection</p>
      <h2>Schedule with a verified garage.</h2>

      @if (auth.role() !== 'BUYER') {
        <div class="empty-state" style="margin-top:20px">
          Only Buyer accounts can submit inspection bookings (current role: {{ auth.role() }}).
        </div>
      } @else if (loading()) {
        <app-loading label="Loading vehicles, packages, and verified garages…" />
      } @else {
        <form [formGroup]="form" (ngSubmit)="submit()" class="card form-grid" style="margin-top:20px;max-width:740px">
          <label class="field full-width">Vehicle or Marketplace Listing
            <select formControlName="target">
              <option value="">-- Select target --</option>
              @for (v of vehicles(); track v.id) {
                <option [value]="'vehicle:' + v.id">My vehicle — {{ v.manufacturingYear }} {{ v.make }} {{ v.model }} ({{ v.registrationNumber }})</option>
              }
              @for (l of listings(); track l.id) {
                <option [value]="'listing:' + l.id">Listing #{{ l.id }} — {{ l.year }} {{ l.make }} {{ l.model }} ({{ l.askingPrice }} {{ l.currency }})</option>
              }
            </select>
          </label>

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

          <label class="full-width" style="display:flex;align-items:center;gap:8px;font-size:12px">
            <input type="checkbox" formControlName="useOrchestrator">
            Use resilient orchestrator workflow (with Idempotency-Key &amp; compensation)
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
  readonly vehicles = signal<Vehicle[]>([]);
  readonly listings = signal<Listing[]>([]);
  readonly packages = signal<InspectionPackage[]>([]);
  readonly garages = signal<NearbyGarage[]>([]);
  readonly openSlots = signal<AvailableSlot[]>([]);

  private readonly tomorrow = new Date(Date.now() + 86400000).toISOString().slice(0, 10);

  readonly form = this.fb.nonNullable.group({
    target: ['', Validators.required],
    packageId: [0, [Validators.required, Validators.min(1)]],
    garageId: [0, [Validators.required, Validators.min(1)]],
    date: [this.tomorrow, Validators.required],
    slotStart: ['', Validators.required],
    useOrchestrator: [true],
  });

  ngOnInit(): void {
    if (this.auth.role() !== 'BUYER') {
      this.loading.set(false);
      return;
    }
    const queryListingId = this.route.snapshot.queryParamMap.get('listingId');
    forkJoin({
      vehicles: this.api.getVehicles(),
      listings: this.api.getListings(),
      packages: this.api.getPackages(),
      garages: this.api.getNearbyGarages(36.8, 10.18, 200),
    }).subscribe({
      next: ({ vehicles, listings, packages, garages }) => {
        this.vehicles.set(vehicles);
        this.listings.set(listings);
        this.packages.set(packages);
        this.garages.set(garages);
        if (queryListingId) {
          this.form.patchValue({ target: `listing:${queryListingId}` });
        } else if (vehicles.length) {
          this.form.patchValue({ target: `vehicle:${vehicles[0].id}` });
        } else if (listings.length) {
          this.form.patchValue({ target: `listing:${listings[0].id}` });
        }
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
    const { target, packageId, garageId, slotStart, useOrchestrator } = this.form.getRawValue();
    const [kind, idStr] = target.split(':');
    const payload = {
      vehicleId: kind === 'vehicle' ? Number(idStr) : null,
      listingId: kind === 'listing' ? Number(idStr) : null,
      packageId: Number(packageId),
      garageId: Number(garageId),
      preferredAt: slotStart,
    };
    this.submitting.set(true);
    const idem = `ui-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`;
    this.api.createBooking(payload, useOrchestrator, idem).subscribe({
      next: () => {
        this.submitting.set(false);
        this.toast.success('Inspection booking submitted!');
        void this.router.navigateByUrl('/dashboard/tickets');
      },
      error: () => this.submitting.set(false),
    });
  }
}

