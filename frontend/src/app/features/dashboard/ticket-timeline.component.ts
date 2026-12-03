import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Booking } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-ticket-timeline',
  standalone: true,
  imports: [DatePipe, RouterLink, LoadingComponent, StatusBadgeComponent],
  template: `
    <div class="stack">
      <a class="text-button" routerLink="/dashboard/tickets">← Back to tickets</a>
      @if (loading()) {
        <app-loading label="Loading ticket timeline…" />
      } @else if (!ticket()) {
        <div class="empty-state">Inspection ticket not found.</div>
      } @else {
        @if (ticket(); as t) {
        <div class="card stack">
          <div class="row-between">
            <div>
              <p class="eyebrow">Inspection Ticket #{{ t.id }}</p>
              <h2>{{ t.make }} {{ t.model }} — {{ t.packageName }}</h2>
            </div>
            <app-status-badge [status]="t.status" />
          </div>
          <p class="muted">Garage: {{ t.garageName }} · Scheduled: {{ t.preferredAt | date:'medium' }}</p>

          <div class="timeline">
            @for (step of steps; track step.key) {
              <div class="step" [class.done]="isReached(t.status, step.order)" [class.current]="t.status === step.key">
                <span class="dot"></span>
                <div>
                  <strong>{{ step.label }}</strong>
                  <div class="muted">{{ step.desc }}</div>
                </div>
              </div>
            }
          </div>

          @if (t.status === 'COMPLETED') {
            <div>
              <a class="primary-button" [routerLink]="['/report', t.id]">Open certified report &amp; PDF →</a>
            </div>
          }
        </div>
        }
      }
    </div>
  `,
  styles: [`
    .timeline { display: grid; gap: 12px; margin-top: 8px; }
    .step { display: flex; gap: 12px; align-items: flex-start; opacity: .45; }
    .step.done, .step.current { opacity: 1; }
    .dot { width: 12px; height: 12px; margin-top: 4px; border-radius: 50%; background: var(--line); flex: 0 0 auto; }
    .step.done .dot { background: var(--accent); }
    .step.current .dot { background: var(--lime); box-shadow: 0 0 0 3px rgba(136,174,69,.35); }
  `],
})
export class TicketTimelineComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly id = input.required<string>();
  readonly loading = signal(true);
  readonly ticket = signal<Booking | null>(null);

  readonly steps = [
    { key: 'PENDING_SELLER_CONFIRMATION', order: 1, label: 'Seller Confirmation', desc: 'Waiting for seller visit confirmation (if enabled).' },
    { key: 'PENDING_ASSIGNMENT', order: 2, label: 'Queued at Garage', desc: 'Awaiting garage acceptance or mechanic assignment.' },
    { key: 'SCHEDULED', order: 3, label: 'Scheduled', desc: 'Time slot confirmed by verified garage.' },
    { key: 'IN_PROGRESS', order: 4, label: 'Inspection In Progress', desc: 'Garage is executing the 13-category diagnostic.' },
    { key: 'COMPLETED', order: 5, label: 'Report Submitted', desc: 'Immutable report and PDF available.' },
  ];

  private readonly orderMap: Record<string, number> = {
    CREATED: 1,
    PENDING_SELLER_CONFIRMATION: 1,
    PENDING_ASSIGNMENT: 2,
    ASSIGNED: 2,
    ACCEPTED: 2,
    SCHEDULED: 3,
    IN_PROGRESS: 4,
    COMPLETED: 5,
  };

  ngOnInit(): void {
    this.api.getBookingById(Number(this.id())).subscribe({
      next: (b) => {
        this.ticket.set(b);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  isReached(currentStatus: string, stepOrder: number): boolean {
    return (this.orderMap[currentStatus] ?? 0) >= stepOrder;
  }
}

