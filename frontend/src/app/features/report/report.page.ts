import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, input, signal } from '@angular/core';
import { InspectionReport } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-report-page',
  standalone: true,
  imports: [DatePipe, LoadingComponent, StatusBadgeComponent],
  template: `
    <div class="page-container">
      @if (loading()) {
        <app-loading label="Loading inspection report…" />
      } @else if (!report()) {
        <div class="empty-state">Inspection report not found or not submitted yet.</div>
      } @else {
        @if (report(); as r) {
        <div class="card stack">
          <div class="row-between">
            <div>
              <p class="eyebrow">Certified Inspection Report #{{ r.id }}</p>
              <h2>Ticket #{{ r.ticketId }} — {{ r.garageName }}</h2>
            </div>
            <div class="row-actions">
              <app-status-badge [status]="r.overallVerdict" />
              <app-status-badge [status]="r.status" />
              <button class="primary-button" type="button" (click)="downloadPdf(r.ticketId)">Download PDF</button>
            </div>
          </div>
          <p class="muted">Inspector: {{ r.inspectorName || 'N/A' }} · Submitted: {{ r.submittedAt | date:'medium' }}</p>
          <p><strong>Summary:</strong> {{ r.summary || 'N/A' }}</p>
          <p><strong>Defects:</strong> {{ r.defectsSummary || 'None' }}</p>
          <p><strong>Safety concerns:</strong> {{ r.safetyConcerns || 'None' }}</p>
          <p><strong>Recommendations:</strong> {{ r.recommendations || 'None' }}</p>

          <h3>13-Category Findings</h3>
          <div class="stack">
            @for (f of r.findings; track f.categoryCode) {
              <div class="card row-between">
                <div>
                  <strong>{{ f.categoryLabel || f.categoryCode }}</strong>
                  <div class="muted">{{ f.observations || f.description || 'No notes' }}</div>
                </div>
                <app-status-badge [status]="f.conditionRating" />
              </div>
            }
          </div>

          @if (r.amendments.length) {
            <h3>Amendments</h3>
            @for (a of r.amendments; track a.id) {
              <div class="card">
                <strong>{{ a.previousVerdict }} → {{ a.newVerdict }}</strong> ({{ a.amendedByEmail }})
                <p class="muted">{{ a.reason }} — {{ a.changesSummary }}</p>
              </div>
            }
          }
        </div>
        }
      }
    </div>
  `,
})
export class ReportPage implements OnInit {
  private readonly api = inject(ApiService);
  readonly id = input.required<string>();

  readonly loading = signal(true);
  readonly report = signal<InspectionReport | null>(null);

  ngOnInit(): void {
    this.api.getReportByTicket(Number(this.id())).subscribe({
      next: (r) => {
        this.report.set(r);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  downloadPdf(ticketId: number): void {
    this.api.downloadReportPdf(ticketId).subscribe({
      next: (blob) => {
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `inspection-report-${ticketId}.pdf`;
        a.click();
        URL.revokeObjectURL(url);
      },
    });
  }
}
