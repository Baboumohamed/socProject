import { Component, computed, input } from '@angular/core';

const FRIENDLY_LABELS: Record<string, string> = {
  AVAILABLE: 'Available',
  RESERVED: 'Reserved',
  SOLD: 'Sold',
  WITHDRAWN: 'Removed',
  PASS: 'Recommended',
  PASS_WITH_ADVISORIES: 'Passed with notes',
  FAIL: 'Needs major repair',
  GOOD: 'Good condition',
  FAIR: 'Fair condition',
  POOR: 'Needs attention',
  CRITICAL: 'Urgent issue',
  NOT_APPLICABLE: 'Not applicable',
  PENDING_CONFIRMATION: 'Waiting for seller',
  CONFIRMED: 'Confirmed',
  ASSIGNED: 'Mechanic assigned',
  SCHEDULED: 'Scheduled',
  IN_PROGRESS: 'Inspection in progress',
  COMPLETED: 'Completed',
  CANCELLED: 'Cancelled',
  APPROVED: 'Verified',
  PENDING: 'Under review',
  REJECTED: 'Declined',
  SUSPENDED: 'Paused',
  DRAFT: 'Draft',
  SUBMITTED: 'Official Report',
  NEW: 'New',
  ACCEPTED: 'Accepted',
  DECLINED: 'Declined',
};

@Component({
  selector: 'app-status-badge',
  standalone: true,
  template: `<span class="badge" [attr.data-status]="status()">{{ label() }}</span>`,
  styles: [`
    .badge {
      display: inline-flex;
      align-items: center;
      padding: 4px 11px;
      border-radius: 999px;
      font-size: 11.5px;
      font-weight: 600;
      letter-spacing: -0.01em;
      background: var(--success-soft);
      color: var(--success);
    }
    .badge[data-status="REJECTED"],
    .badge[data-status="CANCELLED"],
    .badge[data-status="SUSPENDED"],
    .badge[data-status="FAIL"],
    .badge[data-status="CRITICAL"],
    .badge[data-status="DECLINED"] {
      background: var(--danger-soft);
      color: var(--danger);
    }
    .badge[data-status="IN_PROGRESS"],
    .badge[data-status="SCHEDULED"],
    .badge[data-status="PASS_WITH_ADVISORIES"],
    .badge[data-status="PENDING"],
    .badge[data-status="PENDING_CONFIRMATION"],
    .badge[data-status="FAIR"],
    .badge[data-status="POOR"],
    .badge[data-status="RESERVED"] {
      background: var(--warn-soft);
      color: var(--warn);
    }
    .badge[data-status="SOLD"],
    .badge[data-status="WITHDRAWN"],
    .badge[data-status="NOT_APPLICABLE"],
    .badge[data-status="DRAFT"] {
      background: var(--surface-subtle);
      color: var(--muted);
    }
  `],
})
export class StatusBadgeComponent {
  readonly status = input.required<string>();
  readonly label = computed(() => FRIENDLY_LABELS[this.status()] ?? this.status());
}
