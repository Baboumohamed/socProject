import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { GarageAvailabilityException, GarageScheduleSlot } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { ToastService } from '../../core/services/toast.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';

@Component({
  selector: 'app-garage-availability',
  standalone: true,
  imports: [ReactiveFormsModule, LoadingComponent],
  template: `
    <div class="stack">
      <h2>Weekly Availability &amp; Exceptions</h2>
      @if (loading()) {
        <app-loading label="Loading schedule…" />
      } @else {
        <form [formGroup]="schedForm" (ngSubmit)="saveSchedule()" class="card form-grid">
          <label class="field">Start time (Mon–Sat)<input formControlName="startTime" type="time"></label>
          <label class="field">End time (Mon–Sat)<input formControlName="endTime" type="time"></label>
          <label class="field">Slot duration (min)<input formControlName="slotDurationMinutes" type="number" min="15" max="240"></label>
          <div style="display:flex;align-items:end">
            <button class="primary-button" type="submit" [disabled]="schedForm.invalid">Save weekly schedule</button>
          </div>
        </form>

        <form [formGroup]="exForm" (ngSubmit)="addException()" class="card form-grid">
          <label class="field">Exception date<input formControlName="exceptionDate" type="date"></label>
          <label class="field">Reason<input formControlName="reason" placeholder="Holiday / maintenance"></label>
          <div class="full-width">
            <button class="secondary-button" type="submit" [disabled]="exForm.invalid">Mark date closed</button>
          </div>
        </form>

        <h3>Current Schedule</h3>
        @if (!schedule().length) {
          <div class="empty-state">Default Mon–Sat 08:00–17:00 schedule active.</div>
        } @else {
          @for (s of schedule(); track s.dayOfWeek) {
            <div class="card row-between">
              <strong>Day {{ s.dayOfWeek }}</strong>
              <span class="muted">{{ s.startTime }} – {{ s.endTime }} ({{ s.slotDurationMinutes }} min) · {{ s.active ? 'Open' : 'Closed' }}</span>
            </div>
          }
        }

        <h3>Closed Exceptions</h3>
        @for (ex of exceptions(); track ex.id) {
          <div class="card row-between">
            <div>
              <strong>{{ ex.exceptionDate }}</strong>
              <span class="muted"> · {{ ex.reason || 'Closed' }}</span>
            </div>
            <button class="text-button text-danger" type="button" (click)="removeException(ex.id)">Remove</button>
          </div>
        }
      }
    </div>
  `,
})
export class GarageAvailabilityComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  private readonly fb = inject(FormBuilder);

  readonly loading = signal(true);
  readonly schedule = signal<GarageScheduleSlot[]>([]);
  readonly exceptions = signal<GarageAvailabilityException[]>([]);

  readonly schedForm = this.fb.nonNullable.group({
    startTime: ['08:00', Validators.required],
    endTime: ['17:00', Validators.required],
    slotDurationMinutes: [60, [Validators.required, Validators.min(15), Validators.max(240)]],
  });

  readonly exForm = this.fb.nonNullable.group({
    exceptionDate: ['', Validators.required],
    reason: [''],
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    forkJoin({
      schedule: this.api.getGarageSchedule(),
      exceptions: this.api.getGarageExceptions(),
    }).subscribe({
      next: ({ schedule, exceptions }) => {
        this.schedule.set(schedule);
        this.exceptions.set(exceptions);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  saveSchedule(): void {
    const { startTime, endTime, slotDurationMinutes } = this.schedForm.getRawValue();
    const slots: GarageScheduleSlot[] = [1, 2, 3, 4, 5, 6].map((dayOfWeek) => ({
      dayOfWeek,
      startTime,
      endTime,
      slotDurationMinutes: Number(slotDurationMinutes),
      active: true,
    }));
    this.api.updateGarageSchedule(slots).subscribe({
      next: (saved) => {
        this.schedule.set(saved);
        this.toast.success('Weekly availability updated.');
      },
    });
  }

  addException(): void {
    const { exceptionDate, reason } = this.exForm.getRawValue();
    this.api.addGarageException({ exceptionDate, closed: true, reason }).subscribe({
      next: () => {
        this.toast.success('Closed exception added.');
        this.exForm.reset();
        this.load();
      },
    });
  }

  removeException(id: number): void {
    this.api.deleteGarageException(id).subscribe({
      next: () => {
        this.toast.success('Exception removed.');
        this.load();
      },
    });
  }
}

