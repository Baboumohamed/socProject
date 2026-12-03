import { Component, OnInit, inject, input, signal } from '@angular/core';
import { FormArray, FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { catchError, forkJoin, of } from 'rxjs';
import { ConditionRating, InspectionCategory, InspectionReport, OverallVerdict } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { ToastService } from '../../core/services/toast.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-garage-inspection',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, LoadingComponent, StatusBadgeComponent],
  template: `
    <div class="stack">
      <div class="row-between">
        <div>
          <a class="text-button" routerLink="/dashboard/tickets">← Back to tickets</a>
          <h2>13-Category Inspection Report — Ticket #{{ id() }}</h2>
        </div>
        @if (report(); as r) {
          <app-status-badge [status]="r.status" />
        }
      </div>

      @if (loading()) {
        <app-loading label="Loading 13-category checklist…" />
      } @else {
        <form [formGroup]="form" (ngSubmit)="saveDraft()" class="card stack">
          <div class="form-grid">
            <label class="field">Inspector name<input formControlName="inspectorName"></label>
            <label class="field">Overall verdict
              <select formControlName="overallVerdict">
                <option value="PASS">PASS</option>
                <option value="PASS_WITH_ADVISORIES">PASS_WITH_ADVISORIES</option>
                <option value="FAIL">FAIL</option>
              </select>
            </label>
            <label class="field full-width">Executive summary<textarea formControlName="summary"></textarea></label>
            <label class="field">Defects summary<input formControlName="defectsSummary"></label>
            <label class="field">Estimated repair cost<input formControlName="estimatedRepairCost" type="number" step="0.01" min="0"></label>
          </div>

          <h3>Checklist Findings (13 Categories)</h3>
          <div formArrayName="findings" class="stack">
            @for (ctrl of findingsArray.controls; track $index) {
              <div [formGroupName]="$index" class="check-row">
                <strong>{{ ctrl.get('categoryLabel')?.value }}</strong>
                <select formControlName="conditionRating">
                  <option value="GOOD">GOOD</option>
                  <option value="FAIR">FAIR</option>
                  <option value="POOR">POOR</option>
                  <option value="CRITICAL">CRITICAL</option>
                  <option value="NOT_APPLICABLE">NOT_APPLICABLE</option>
                </select>
                <input formControlName="observations" placeholder="Observations / measurements">
              </div>
            }
          </div>

          <div class="row-actions">
            @if (!isSubmitted()) {
              <button class="secondary-button" type="submit" [disabled]="form.invalid">Save draft</button>
              <button class="primary-button" type="button" [disabled]="form.invalid" (click)="submitImmutable()">Submit immutable report</button>
            } @else {
              <a class="primary-button" [routerLink]="['/report', id()]">View published report &amp; PDF</a>
            }
          </div>
        </form>
      }
    </div>
  `,
  styles: [`
    .check-row { display: grid; grid-template-columns: 1.3fr .8fr 1.8fr; gap: 10px; align-items: center; padding: 8px 0; border-bottom: 1px solid var(--line); font-size: 12px; }
    .check-row select, .check-row input { min-height: 36px; padding: 6px 9px; border: 1px solid var(--line); border-radius: 6px; background: var(--surface); color: var(--ink); font: inherit; }
    @media (max-width: 780px) { .check-row { grid-template-columns: 1fr; } }
  `],
})
export class GarageInspectionComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  private readonly fb = inject(FormBuilder);

  readonly id = input.required<string>();
  readonly loading = signal(true);
  readonly report = signal<InspectionReport | null>(null);
  readonly isSubmitted = signal(false);

  readonly form = this.fb.nonNullable.group({
    inspectorName: ['Lead Diagnostician', Validators.required],
    overallVerdict: ['PASS' as OverallVerdict, Validators.required],
    summary: [''],
    defectsSummary: [''],
    estimatedRepairCost: [0],
    findings: this.fb.array<FormGroup>([]),
  });

  get findingsArray(): FormArray<FormGroup> {
    return this.form.controls.findings;
  }

  ngOnInit(): void {
    const ticketId = Number(this.id());
    forkJoin({
      categories: this.api.getReportCategories(),
      existing: this.api.getReportByTicket(ticketId).pipe(catchError(() => of(null))),
    }).subscribe({
      next: ({ categories, existing }) => {
        this.buildChecklist(categories, existing);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  private buildChecklist(categories: InspectionCategory[], existing: InspectionReport | null): void {
    this.report.set(existing);
    const submitted = existing?.status === 'SUBMITTED';
    this.isSubmitted.set(submitted);

    if (existing) {
      this.form.patchValue({
        inspectorName: existing.inspectorName || 'Lead Diagnostician',
        overallVerdict: existing.overallVerdict,
        summary: existing.summary || '',
        defectsSummary: existing.defectsSummary || '',
        estimatedRepairCost: existing.estimatedRepairCost ?? 0,
      });
    }

    const byCode = new Map((existing?.findings ?? []).map((f) => [f.categoryCode, f]));
    this.findingsArray.clear();
    for (const c of categories) {
      const prev = byCode.get(c.code);
      this.findingsArray.push(this.fb.nonNullable.group({
        categoryCode: [c.code],
        categoryLabel: [c.label],
        conditionRating: [(prev?.conditionRating ?? 'GOOD') as ConditionRating, Validators.required],
        observations: [prev?.observations ?? ''],
      }));
    }
    if (submitted) {
      this.form.disable();
    }
  }

  saveDraft(): void {
    const ticketId = Number(this.id());
    this.api.saveReportDraft(ticketId, this.form.getRawValue()).subscribe({
      next: (r) => {
        this.report.set(r);
        this.toast.success('Draft saved.');
      },
    });
  }

  submitImmutable(): void {
    const ticketId = Number(this.id());
    this.api.saveReportDraft(ticketId, this.form.getRawValue()).subscribe({
      next: () => {
        this.api.submitReport(ticketId).subscribe({
          next: (submitted) => {
            this.report.set(submitted);
            this.isSubmitted.set(true);
            this.form.disable();
            this.toast.success('Inspection report submitted & locked!');
          },
        });
      },
    });
  }
}
