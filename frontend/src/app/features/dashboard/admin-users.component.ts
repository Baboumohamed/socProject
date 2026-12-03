import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { UserAccount } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { ToastService } from '../../core/services/toast.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-admin-users',
  standalone: true,
  imports: [ReactiveFormsModule, LoadingComponent, StatusBadgeComponent],
  template: `
    <div class="stack">
      <h2>User Accounts</h2>
      <form [formGroup]="searchForm" (ngSubmit)="load()" class="card row-between">
        <label class="field" style="flex:1">Search email / name<input formControlName="q" placeholder="Filter users…"></label>
        <button class="primary-button" type="submit">Search</button>
      </form>

      @if (loading()) {
        <app-loading label="Loading users…" />
      } @else if (!users().length) {
        <div class="empty-state">No users found.</div>
      } @else {
        @for (u of users(); track u.id) {
          <article class="card row-between">
            <div>
              <strong>{{ u.email }}</strong>
              <div class="muted">{{ u.role }} · {{ u.fullName || 'No display name' }}</div>
            </div>
            <div class="row-actions">
              <app-status-badge [status]="u.enabled ? 'ACTIVE' : 'SUSPENDED'" />
              @if (u.role !== 'ADMIN') {
                <button class="secondary-button" type="button" (click)="toggle(u)">
                  {{ u.enabled ? 'Disable' : 'Enable' }}
                </button>
              }
            </div>
          </article>
        }
      }
    </div>
  `,
})
export class AdminUsersComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  private readonly fb = inject(FormBuilder);

  readonly loading = signal(true);
  readonly users = signal<UserAccount[]>([]);
  readonly searchForm = this.fb.nonNullable.group({ q: [''] });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.getAdminUsers(this.searchForm.getRawValue().q).subscribe({
      next: (page) => {
        this.users.set(page.content ?? []);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  toggle(u: UserAccount): void {
    this.api.toggleUserEnabled(u.id, !u.enabled).subscribe({
      next: () => {
        this.toast.success(`Updated ${u.email}.`);
        this.load();
      },
    });
  }
}

