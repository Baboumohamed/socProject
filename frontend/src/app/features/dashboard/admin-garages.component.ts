import { Component, OnInit, inject, signal } from '@angular/core';
import { GarageProfile } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { ToastService } from '../../core/services/toast.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-admin-garages',
  standalone: true,
  imports: [LoadingComponent, StatusBadgeComponent],
  template: `
    <div class="stack">
      <h2>Garage Verification Management</h2>
      @if (loading()) {
        <app-loading label="Loading garages…" />
      } @else if (!garages().length) {
        <div class="empty-state">No garage applications found.</div>
      } @else {
        @for (g of garages(); track g.id) {
          <article class="card row-between">
            <div>
              <strong>{{ g.name }}</strong>
              <div class="muted">{{ g.address }} · {{ g.phone }}</div>
            </div>
            <div class="row-actions">
              <app-status-badge [status]="g.status" />
              @if (g.status === 'PENDING') {
                <button class="primary-button" type="button" (click)="setStatus(g.id, 'APPROVED')">Approve</button>
                <button class="danger-button" type="button" (click)="setStatus(g.id, 'REJECTED')">Reject</button>
              } @else if (g.status === 'APPROVED') {
                <button class="danger-button" type="button" (click)="setStatus(g.id, 'SUSPENDED')">Suspend</button>
              } @else if (g.status === 'SUSPENDED') {
                <button class="primary-button" type="button" (click)="setStatus(g.id, 'APPROVED')">Reactivate</button>
              }
            </div>
          </article>
        }
      }
    </div>
  `,
})
export class AdminGaragesComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);

  readonly loading = signal(true);
  readonly garages = signal<GarageProfile[]>([]);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.getAdminGarages().subscribe({
      next: (list) => {
        this.garages.set(list);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  setStatus(id: number, status: string): void {
    this.api.updateGarageStatus(id, status, `Admin transitioned to ${status}`).subscribe({
      next: () => {
        this.toast.success(`Garage #${id} -> ${status}`);
        this.load();
      },
    });
  }
}

