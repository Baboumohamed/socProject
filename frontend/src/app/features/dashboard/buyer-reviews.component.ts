import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Booking } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { ToastService } from '../../core/services/toast.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';

@Component({
  selector: 'app-buyer-reviews',
  standalone: true,
  imports: [ReactiveFormsModule, LoadingComponent],
  template: `
    <div class="stack">
      <h2>Rate Completed Inspections</h2>
      @if (loading()) {
        <app-loading label="Loading completed bookings…" />
      } @else if (!completed().length) {
        <div class="empty-state">Complete an inspection before leaving a garage review.</div>
      } @else {
        <form [formGroup]="form" (ngSubmit)="submit()" class="card form-stack">
          <label class="field">Completed Inspection
            <select formControlName="ticketId">
              @for (b of completed(); track b.id) {
                <option [value]="b.id">#{{ b.id }} {{ b.make }} {{ b.model }} ({{ b.garageName }})</option>
              }
            </select>
          </label>
          <label class="field">Rating (1–5)
            <select formControlName="rating">
              <option [value]="5">5 — Excellent</option>
              <option [value]="4">4 — Good</option>
              <option [value]="3">3 — Average</option>
              <option [value]="2">2 — Poor</option>
              <option [value]="1">1 — Very poor</option>
            </select>
          </label>
          <label class="field">Comment<textarea formControlName="comment" placeholder="Share your experience"></textarea></label>
          <button class="primary-button" type="submit" [disabled]="form.invalid">Submit review</button>
        </form>
      }
    </div>
  `,
})
export class BuyerReviewsComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  private readonly fb = inject(FormBuilder);

  readonly loading = signal(true);
  readonly completed = signal<Booking[]>([]);
  readonly form = this.fb.nonNullable.group({
    ticketId: [0, [Validators.required, Validators.min(1)]],
    rating: [5, [Validators.required, Validators.min(1), Validators.max(5)]],
    comment: [''],
  });

  ngOnInit(): void {
    this.api.getBuyerBookings().subscribe({
      next: (list) => {
        const done = list.filter((b) => b.status === 'COMPLETED');
        this.completed.set(done);
        if (done.length) this.form.patchValue({ ticketId: done[0].id });
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  submit(): void {
    const { ticketId, rating, comment } = this.form.getRawValue();
    this.api.submitReview(Number(ticketId), Number(rating), comment).subscribe({
      next: () => {
        this.toast.success('Review submitted.');
        this.form.patchValue({ comment: '' });
      },
    });
  }
}

