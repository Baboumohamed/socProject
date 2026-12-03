import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Booking } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-buyer-reports',
  standalone: true,
  imports: [DatePipe, RouterLink, LoadingComponent, StatusBadgeComponent],
  template: `
    <div class="stack">
      <h2>Completed Inspection Reports</h2>
      @if (loading()) {
        <app-loading label="Loading completed inspections…" />
      } @else if (!completed().length) {
        <div class="empty-state">No completed inspections yet.</div>
      } @else {
        @for (b of completed(); track b.id) {
          <article class="card row-between">
            <div>
              <strong>#{{ b.id }} {{ b.make }} {{ b.model }}</strong>
              <div class="muted">{{ b.garageName }} · {{ b.preferredAt | date:'mediumDate' }}</div>
            </div>
            <div class="row-actions">
              <app-status-badge [status]="b.status" />
              <a class="primary-button" [routerLink]="['/report', b.id]">Open report</a>
              <button class="secondary-button" type="button" (click)="download(b.id)">PDF</button>
            </div>
          </article>
        }
      }
    </div>
  `,
})
export class BuyerReportsComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly loading = signal(true);
  readonly completed = signal<Booking[]>([]);

  ngOnInit(): void {
    this.api.getBuyerBookings().subscribe({
      next: (list) => {
        this.completed.set(list.filter((b) => b.status === 'COMPLETED'));
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  download(id: number): void {
    this.api.downloadReportPdf(id).subscribe((blob) => {
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `inspection-report-${id}.pdf`;
      a.click();
      URL.revokeObjectURL(url);
    });
  }
}

