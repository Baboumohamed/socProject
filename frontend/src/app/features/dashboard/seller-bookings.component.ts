import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { Booking } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { ToastService } from '../../core/services/toast.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-seller-bookings',
  standalone: true,
  imports: [DatePipe, LoadingComponent, StatusBadgeComponent],
  template: `
    <div class="stack">
      <h2>Inspection Requests on My Listings</h2>
      @if (loading()) {
        <app-loading label="Loading seller bookings…" />
      } @else if (!bookings().length) {
        <div class="empty-state">No inspection bookings on your listings yet.</div>
      } @else {
        @for (b of bookings(); track b.id) {
          <article class="card row-between">
            <div>
              <strong>#{{ b.id }} {{ b.make }} {{ b.model }}</strong>
              <div class="muted">{{ b.garageName }} · {{ b.preferredAt | date:'medium' }}</div>
            </div>
            <div class="row-actions">
              <app-status-badge [status]="b.status" />
              @if (b.status === 'PENDING_SELLER_CONFIRMATION') {
                <button class="primary-button" type="button" (click)="confirm(b.id)">Confirm</button>
                <button class="danger-button" type="button" (click)="reject(b.id)">Reject</button>
              }
            </div>
          </article>
        }
      }
    </div>
  `,
})
export class SellerBookingsComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  readonly loading = signal(true);
  readonly bookings = signal<Booking[]>([]);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.getSellerBookings().subscribe({
      next: (list) => {
        this.bookings.set(list);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  confirm(id: number): void {
    this.api.confirmSellerBooking(id).subscribe({
      next: () => {
        this.toast.success('Inspection confirmed.');
        this.load();
      },
    });
  }

  reject(id: number): void {
    this.api.rejectSellerBooking(id).subscribe({
      next: () => {
        this.toast.success('Inspection rejected.');
        this.load();
      },
    });
  }
}
