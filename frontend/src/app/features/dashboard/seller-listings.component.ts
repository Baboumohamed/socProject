import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { Inquiry, Listing, Vehicle } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { ToastService } from '../../core/services/toast.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-seller-listings',
  standalone: true,
  imports: [ReactiveFormsModule, LoadingComponent, StatusBadgeComponent],
  template: `
    <div class="stack">
      <h2>Publish &amp; Manage Listings</h2>

      <form [formGroup]="form" (ngSubmit)="publish()" class="card form-grid">
        <label class="field full-width">Vehicle to list
          <select formControlName="vehicleId">
            @for (v of vehicles(); track v.id) {
              <option [value]="v.id">{{ v.manufacturingYear }} {{ v.make }} {{ v.model }} ({{ v.registrationNumber }})</option>
            }
          </select>
        </label>
        <label class="field">Asking price<input formControlName="askingPrice" type="number" step="0.01" min="1"></label>
        <label class="field">Currency<input formControlName="currency" maxlength="3"></label>
        <label class="field full-width">Description<textarea formControlName="description"></textarea></label>
        <div class="full-width">
          <button class="primary-button" type="submit" [disabled]="form.invalid">Publish listing</button>
        </div>
      </form>

      @if (loading()) {
        <app-loading label="Loading your listings…" />
      } @else if (!listings().length) {
        <div class="empty-state">No listings published yet.</div>
      } @else {
        @for (l of listings(); track l.id) {
          <article class="card row-between">
            <div>
              <strong>{{ l.year }} {{ l.make }} {{ l.model }} — {{ l.askingPrice }} {{ l.currency }}</strong>
              <div class="muted">{{ l.description }}</div>
            </div>
            <div class="row-actions">
              <app-status-badge [status]="l.status" />
              @if (l.status === 'AVAILABLE' || l.status === 'RESERVED') {
                <button class="text-button text-danger" type="button" (click)="withdraw(l.id)">Withdraw</button>
              }
            </div>
          </article>
        }
      }

      <h3>Buyer Inquiries</h3>
      @if (!inquiries().length) {
        <div class="empty-state">No buyer inquiries yet.</div>
      } @else {
        @for (inq of inquiries(); track inq.id) {
          <article class="card row-between">
            <div>
              <strong>{{ inq.make }} {{ inq.model }}</strong>
              <div class="muted">{{ inq.buyerEmail ? inq.buyerEmail + ': ' : '' }}{{ inq.message }}</div>
            </div>
            <div class="row-actions">
              <app-status-badge [status]="inq.status" />
              @if (inq.status === 'NEW') {
                <button class="text-button" type="button" (click)="respond(inq.id, 'ACCEPTED')">Accept</button>
                <button class="text-button text-danger" type="button" (click)="respond(inq.id, 'DECLINED')">Decline</button>
              }
            </div>
          </article>
        }
      }
    </div>
  `,
})
export class SellerListingsComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  private readonly fb = inject(FormBuilder);

  readonly loading = signal(true);
  readonly vehicles = signal<Vehicle[]>([]);
  readonly listings = signal<Listing[]>([]);
  readonly inquiries = signal<Inquiry[]>([]);

  readonly form = this.fb.nonNullable.group({
    vehicleId: [0, [Validators.required, Validators.min(1)]],
    askingPrice: [50000, [Validators.required, Validators.min(1)]],
    currency: ['TND', [Validators.required, Validators.minLength(3), Validators.maxLength(3)]],
    description: ['', Validators.required],
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    forkJoin({
      vehicles: this.api.getVehicles(),
      listings: this.api.getSellerListings(),
      inquiries: this.api.getSellerInquiries(),
    }).subscribe({
      next: ({ vehicles, listings, inquiries }) => {
        this.vehicles.set(vehicles);
        this.listings.set(listings);
        this.inquiries.set(inquiries);
        if (vehicles.length && !this.form.controls.vehicleId.value) {
          this.form.patchValue({ vehicleId: vehicles[0].id });
        }
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  publish(): void {
    if (this.form.invalid) return;
    const v = this.form.getRawValue();
    this.api.createListing({ ...v, vehicleId: Number(v.vehicleId), askingPrice: Number(v.askingPrice) }).subscribe({
      next: () => {
        this.toast.success('Listing published.');
        this.form.patchValue({ description: '' });
        this.load();
      },
    });
  }

  withdraw(id: number): void {
    this.api.updateListingStatus(id, 'WITHDRAWN').subscribe({
      next: () => {
        this.toast.success('Listing withdrawn.');
        this.load();
      },
    });
  }

  respond(id: number, status: 'ACCEPTED' | 'DECLINED'): void {
    this.api.respondSellerInquiry(id, status).subscribe({
      next: () => {
        this.toast.success(`Inquiry ${status.toLowerCase()}.`);
        this.load();
      },
    });
  }
}
