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
    <div class="page-container report-wrap">
      @if (loading()) {
        <app-loading label="Loading inspection report…" />
      } @else if (!report()) {
        <div class="empty-state">Inspection report not found or still being prepared by the garage.</div>
      } @else {
        @if (report(); as r) {
          <div class="card stack">
            <div class="row-between">
              <div>
                <p class="eyebrow">Certified Inspection Report</p>
                <h1>{{ r.garageName }}</h1>
                <p class="muted" style="margin:0">
                  Checked by {{ r.inspectorName || 'Certified Mechanic' }} · {{ r.submittedAt | date:'medium' }}
                </p>
              </div>
              <div class="row-actions">
                <app-status-badge [status]="r.overallVerdict" />
                <app-status-badge [status]="r.status" />
                <button class="primary-button" type="button" (click)="downloadPdf(r.ticketId)">Download PDF</button>
              </div>
            </div>

            <div class="summary-grid">
              <div class="summary-box">
                <span class="muted">Mechanic's Summary</span>
                <p>{{ r.summary || 'No summary provided.' }}</p>
              </div>
              <div class="summary-box">
                <span class="muted">Issues Found</span>
                <p>{{ r.defectsSummary || 'No defects noted.' }}</p>
              </div>
              <div class="summary-box">
                <span class="muted">Safety Notes</span>
                <p>{{ r.safetyConcerns || 'No safety concerns reported.' }}</p>
              </div>
              <div class="summary-box">
                <span class="muted">Recommended Next Steps</span>
                <p>{{ r.recommendations || 'No extra recommendations.' }}</p>
              </div>
            </div>

            <div>
              <h3 style="margin-bottom:12px">13-Point Checkup Results</h3>
              <div class="findings-list">
                @for (f of r.findings; track f.categoryCode) {
                  <div class="finding-row row-between">
                    <div>
                      <strong>{{ f.categoryLabel || f.categoryCode }}</strong>
                      <div class="muted">{{ f.observations || f.description || 'Checked — no extra notes.' }}</div>
                    </div>
                    <app-status-badge [status]="f.conditionRating" />
                  </div>
                }
              </div>
            </div>

            @if (r.amendments.length) {
              <div>
                <h3 style="margin-bottom:10px">Report Updates</h3>
                <div class="stack">
                  @for (a of r.amendments; track a.id) {
                    <div class="summary-box">
                      <strong>{{ a.previousVerdict }} → {{ a.newVerdict }}</strong>
                      <p class="muted" style="margin-top:4px">{{ a.reason }} — {{ a.changesSummary }}</p>
                    </div>
                  }
                </div>
              </div>
            }
          </div>
        }
      }
    </div>
  `,
  styles: [`
    .report-wrap { max-width: 900px; }
    .report-wrap h1 { margin: 0 0 4px; font-size: clamp(24px, 3vw, 32px); }
    .summary-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; }
    .summary-box { padding: 16px; border-radius: 14px; background: var(--paper); border: 1px solid var(--line); }
    .summary-box span { font-size: 12px; font-weight: 600; display: block; margin-bottom: 4px; }
    .summary-box p { margin: 0; font-size: 14px; line-height: 1.5; }
    .findings-list { display: grid; gap: 10px; }
    .finding-row { padding: 14px 16px; border-radius: 14px; background: var(--paper); border: 1px solid var(--line); }
    @media (max-width: 720px) { .summary-grid { grid-template-columns: 1fr; } }
  `],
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
