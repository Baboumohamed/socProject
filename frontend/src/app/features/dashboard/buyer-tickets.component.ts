import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Booking, Inquiry } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { ToastService } from '../../core/services/toast.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-buyer-tickets',
  standalone: true,
  imports: [DatePipe, RouterLink, LoadingComponent, StatusBadgeComponent],
  template: `
    <div class="stack">
      <div class="row-between">
        <h2>My Inspection Bookings</h2>
        <a class="primary-button" routerLink="/">Browse cars to inspect</a>
      </div>

      @if (loading()) {
        <app-loading label="Loading bookings…" />
      } @else if (!bookings().length) {
        <div class="empty-state">No inspection bookings yet.</div>
      } @else {
        @for (b of bookings(); track b.id) {
          <article class="card row-between">
            <div>
              <a class="text-button" [routerLink]="['/dashboard/tickets', b.id]" style="padding:0;font-size:13px">
                #{{ b.id }} {{ b.make }} {{ b.model }} — {{ b.packageName }}
              </a>
              <div class="muted">{{ b.garageName }} · {{ b.preferredAt | date:'medium' }}</div>
            </div>
            <div class="row-actions">
              <app-status-badge [status]="b.status" />
              <a class="text-button" [routerLink]="['/dashboard/tickets', b.id]">Timeline</a>
              @if (cancellable(b.status)) {
                <button class="text-button text-danger" type="button" (click)="cancel(b.id)">Cancel</button>
              }
              @if (b.status === 'COMPLETED') {
                <a class="text-button" [routerLink]="['/report', b.id]">Report</a>
              }
            </div>
          </article>
        }
      }

      <h3>My Seller Inquiries</h3>
      @if (!inquiries().length) {
        <div class="empty-state">No purchase inquiries sent.</div>
      } @else {
        @for (inq of inquiries(); track inq.id) {
          <div class="card row-between">
            <div>
              <strong>{{ inq.make }} {{ inq.model }}</strong>
              <div class="muted">{{ inq.message }}</div>
            </div>
            <app-status-badge [status]="inq.status" />
          </div>
        }
      }
    </div>
  `,
})
export class BuyerTicketsComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);

  readonly loading = signal(true);
  readonly bookings = signal<Booking[]>([]);
  readonly inquiries = signal<Inquiry[]>([]);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.getBuyerBookings().subscribe({
      next: (list) => {
        this.bookings.set(list);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
    this.api.getBuyerInquiries().subscribe({ next: (list) => this.inquiries.set(list) });
  }

  cancellable(status: string): boolean {
    return ['CREATED', 'PENDING_SELLER_CONFIRMATION', 'PENDING_ASSIGNMENT', 'ASSIGNED', 'ACCEPTED'].includes(status);
  }

  cancel(id: number): void {
    this.api.cancelBooking(id).subscribe({
      next: () => {
        this.toast.success(`Booking #${id} cancelled.`);
        this.load();
      },
    });
  }
}
