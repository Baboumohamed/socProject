import { DecimalPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { Inquiry, Listing } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { ToastService } from '../../core/services/toast.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';
import { ModalComponent } from '../../shared/components/modal/modal.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-seller-listings',
  standalone: true,
  imports: [DecimalPipe, ReactiveFormsModule, RouterLink, LoadingComponent, ModalComponent, StatusBadgeComponent],
  template: `
    <div class="stack">
      <div class="row-between">
        <h2>My Marketplace Listings</h2>
        <a class="primary-button" routerLink="/sell">+ Publish new car</a>
      </div>

      @if (loading()) {
        <app-loading label="Loading your listings…" />
      } @else if (!listings().length) {
        <div class="empty-state">No listings published yet. Click "+ Publish new car" to get started.</div>
      } @else {
        @for (l of listings(); track l.id) {
          <article class="card row-between">
            <div>
              <a class="text-button" [routerLink]="['/cars', l.id]" style="padding:0;font-size:13px">
                {{ l.title || (l.year + ' ' + l.make + ' ' + l.model) }}
              </a>
              <div class="muted">{{ l.askingPrice | number:'1.0-0' }} {{ l.currency }} · {{ l.city || l.location }}</div>
            </div>
            <div class="row-actions">
              <app-status-badge [status]="l.status" />
              @if (l.status === 'AVAILABLE' || l.status === 'RESERVED') {
                <button class="text-button" type="button" (click)="openEdit(l)">Edit</button>
                <button class="text-button" type="button" (click)="markSold(l.id)">Mark sold</button>
                <button class="text-button text-danger" type="button" (click)="remove(l.id)">Delete</button>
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

      <app-modal [open]="!!editing()" title="Edit Listing" (closed)="editing.set(null)">
        <form [formGroup]="editForm" (ngSubmit)="saveEdit()" class="form-stack">
          <label class="field">Title<input formControlName="title"></label>
          <label class="field">Asking price (TND)<input formControlName="askingPrice" type="number" step="0.01" min="1"></label>
          <label class="field">City<input formControlName="city"></label>
          <label class="field">Contact phone<input formControlName="contactPhone"></label>
          <label style="display:flex;align-items:center;gap:8px;font-size:12px">
            <input type="checkbox" formControlName="showEmail"> Show email publicly
          </label>
          <label class="field">Description<textarea formControlName="description"></textarea></label>
          <button class="primary-button" type="submit" [disabled]="editForm.invalid">Save changes</button>
        </form>
      </app-modal>
    </div>
  `,
})
export class SellerListingsComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  private readonly fb = inject(FormBuilder);

  readonly loading = signal(true);
  readonly listings = signal<Listing[]>([]);
  readonly inquiries = signal<Inquiry[]>([]);
  readonly editing = signal<Listing | null>(null);

  readonly editForm = this.fb.nonNullable.group({
    title: ['', Validators.required],
    askingPrice: [1, [Validators.required, Validators.min(1)]],
    city: ['', Validators.required],
    contactPhone: [''],
    showEmail: [false],
    description: ['', Validators.required],
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    forkJoin({
      listings: this.api.getSellerListings(),
      inquiries: this.api.getSellerInquiries(),
    }).subscribe({
      next: ({ listings, inquiries }) => {
        this.listings.set(listings);
        this.inquiries.set(inquiries);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  openEdit(l: Listing): void {
    this.editing.set(l);
    this.editForm.patchValue({
      title: l.title || `${l.year} ${l.make} ${l.model}`,
      askingPrice: l.askingPrice,
      city: l.city || l.location,
      contactPhone: l.contactPhone || '',
      showEmail: !!l.showEmail,
      description: l.description,
    });
  }

  saveEdit(): void {
    const target = this.editing();
    if (!target || this.editForm.invalid) return;
    const val = this.editForm.getRawValue();
    this.api.updateListing(target.id, { ...val, currency: target.currency }).subscribe({
      next: () => {
        this.toast.success('Listing updated.');
        this.editing.set(null);
        this.load();
      },
    });
  }

  markSold(id: number): void {
    this.api.updateListingStatus(id, 'SOLD').subscribe({
      next: () => {
        this.toast.success('Listing marked as SOLD.');
        this.load();
      },
    });
  }

  remove(id: number): void {
    this.api.deleteListing(id).subscribe({
      next: () => {
        this.toast.success('Listing removed.');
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
