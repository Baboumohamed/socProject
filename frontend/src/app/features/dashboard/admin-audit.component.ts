import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { AuditLogEntry } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-admin-audit',
  standalone: true,
  imports: [DatePipe, ReactiveFormsModule, LoadingComponent, StatusBadgeComponent],
  template: `
    <div class="stack">
      <div class="row-between">
        <h2>Audit Logs</h2>
        <button class="primary-button" type="button" (click)="exportCsv()">Export CSV</button>
      </div>

      <form [formGroup]="form" (ngSubmit)="load()" class="card row-between">
        <label class="field" style="flex:1">Filter by action<input formControlName="action" placeholder="e.g. BOOKING_CREATED"></label>
        <button class="secondary-button" type="submit">Filter</button>
      </form>

      @if (loading()) {
        <app-loading label="Loading audit logs…" />
      } @else if (!logs().length) {
        <div class="empty-state">No audit log entries match your filter.</div>
      } @else {
        @for (row of logs(); track row.id) {
          <div class="card row-between">
            <div>
              <strong>{{ row.action }} — {{ row.entityType }}#{{ row.entityId }}</strong>
              <div class="muted">{{ row.actorEmail || 'system' }} · {{ row.createdAt | date:'medium' }}{{ row.details ? ' · ' + row.details : '' }}</div>
            </div>
            <app-status-badge [status]="row.actorRole || 'SYSTEM'" />
          </div>
        }
      }
    </div>
  `,
})
export class AdminAuditComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);

  readonly loading = signal(true);
  readonly logs = signal<AuditLogEntry[]>([]);
  readonly form = this.fb.nonNullable.group({ action: [''] });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.getAdminAuditLogs(this.form.getRawValue().action).subscribe({
      next: (page) => {
        this.logs.set(page.content ?? []);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  exportCsv(): void {
    this.api.exportAuditLogsCsv().subscribe((blob) => {
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = 'audit-logs.csv';
      a.click();
      URL.revokeObjectURL(url);
    });
  }
}

