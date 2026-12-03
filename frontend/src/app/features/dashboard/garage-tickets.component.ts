import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Booking } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { ToastService } from '../../core/services/toast.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-garage-tickets',
  standalone: true,
  imports: [DatePipe, RouterLink, LoadingComponent, StatusBadgeComponent],
  template: `
    <div class="stack">
      <h2>Incoming Inspection Tickets</h2>
      @if (loading()) {
        <app-loading label="Loading garage queue…" />
      } @else if (!bookings().length) {
        <div class="empty-state">No inspection tickets assigned to your garage yet.</div>
      } @else {
        @for (b of bookings(); track b.id) {
          <article class="card row-between">
            <div>
              <strong>#{{ b.id }} {{ b.make }} {{ b.model }} — {{ b.packageName }}</strong>
              <div class="muted">{{ b.preferredAt | date:'medium' }}{{ b.mechanicName ? ' · Mechanic: ' + b.mechanicName : '' }}</div>
            </div>
            <div class="row-actions">
              <app-status-badge [status]="b.status" />
              @if (b.status === 'PENDING_ASSIGNMENT') {
                <button class="text-button" type="button" (click)="act(b, 'assign', { mechanicName: 'Lead Inspector' })">Assign</button>
                <button class="primary-button" type="button" (click)="act(b, 'accept')">Schedule</button>
                <button class="text-button text-danger" type="button" (click)="act(b, 'reject', { reason: 'Slot unavailable' })">Reject</button>
              } @else if (b.status === 'ASSIGNED' || b.status === 'ACCEPTED') {
                <button class="primary-button" type="button" (click)="act(b, 'accept')">Schedule</button>
              } @else if (b.status === 'SCHEDULED') {
                <button class="primary-button" type="button" (click)="act(b, 'start')">Start inspection</button>
              } @else if (b.status === 'IN_PROGRESS' || b.status === 'COMPLETED') {
                <a class="primary-button" [routerLink]="['/dashboard/inspection', b.id]">13-point checklist</a>
              }
            </div>
          </article>
        }
      }
    </div>
  `,
})
export class GarageTicketsComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);

  readonly loading = signal(true);
  readonly bookings = signal<Booking[]>([]);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.getGarageBookings().subscribe({
      next: (list) => {
        this.bookings.set(list);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  act(b: Booking, action: 'assign' | 'accept' | 'reject' | 'start' | 'complete', body: Record<string, unknown> = {}): void {
    this.api.garageBookingAction(b.id, action, b.version, body).subscribe({
      next: () => {
        this.toast.success(`Ticket #${b.id} updated.`);
        this.load();
      },
    });
  }
}
