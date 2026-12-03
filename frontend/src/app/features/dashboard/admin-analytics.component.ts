import { Component, OnInit, inject, signal } from '@angular/core';
import { AdminAnalytics } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { BarChartComponent } from '../../shared/components/bar-chart/bar-chart.component';
import { LoadingComponent } from '../../shared/components/loading/loading.component';

@Component({
  selector: 'app-admin-analytics',
  standalone: true,
  imports: [LoadingComponent, BarChartComponent],
  template: `
    <div class="stack">
      <h2>Platform Analytics</h2>
      @if (loading()) {
        <app-loading label="Computing analytics…" />
      } @else {
        @if (analytics(); as a) {
        <div class="card-grid">
          <div class="card">
            <span class="eyebrow">Totals</span>
            <h3 style="margin-bottom:6px">{{ a.totalBookings }} Bookings</h3>
            <p class="muted">{{ a.totalUsers }} users · {{ a.totalGarages }} garages · {{ a.totalVehicles }} vehicles · {{ a.submittedReports }} reports · ★ {{ a.averageRating }}</p>
          </div>
          <div class="card">
            <span class="eyebrow">Users by Role</span>
            <app-bar-chart title="Users by role" [data]="a.usersByRole" />
          </div>
          <div class="card">
            <span class="eyebrow">Bookings by Status</span>
            <app-bar-chart title="Bookings by status" [data]="a.bookingsByStatus" />
          </div>
          <div class="card">
            <span class="eyebrow">Reports by Verdict</span>
            <app-bar-chart title="Reports by verdict" [data]="a.reportsByVerdict" />
          </div>
        </div>
        }
      }
    </div>
  `,
})
export class AdminAnalyticsComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly loading = signal(true);
  readonly analytics = signal<AdminAnalytics | null>(null);

  ngOnInit(): void {
    this.api.getAdminAnalytics().subscribe({
      next: (data) => {
        this.analytics.set(data);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }
}

