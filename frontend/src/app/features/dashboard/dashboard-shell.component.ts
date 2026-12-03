import { Component, OnInit, computed, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { NotificationBellComponent } from '../../shared/components/notification-bell/notification-bell.component';

interface NavLink {
  label: string;
  path: string;
}

@Component({
  selector: 'app-dashboard-shell',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, NotificationBellComponent],
  template: `
    <div class="dash-layout page-container">
      <aside class="sidebar card">
        <div class="row-between">
          <div style="min-width:0">
            <p class="eyebrow" style="margin-bottom:2px">{{ roleLabel() }}</p>
            <strong class="user-email">{{ auth.user()?.email }}</strong>
          </div>
          <app-notification-bell />
        </div>
        <nav class="side-nav">
          @for (item of links(); track item.path) {
            <a [routerLink]="item.path" routerLinkActive="active">{{ item.label }}</a>
          }
        </nav>
      </aside>
      <section class="dash-main">
        <router-outlet />
      </section>
    </div>
  `,
  styles: [`
    .dash-layout { display: grid; grid-template-columns: 250px 1fr; gap: 24px; align-items: start; }
    .sidebar { display: grid; gap: 18px; padding: 20px; }
    .user-email { font-size: 13px; display: block; overflow: hidden; text-overflow: ellipsis; }
    .side-nav { display: grid; gap: 4px; }
    .side-nav a {
      padding: 10px 14px;
      border-radius: 12px;
      font-size: 14px;
      font-weight: 500;
      color: var(--muted);
      transition: background .15s ease, color .15s ease;
    }
    .side-nav a:hover { background: var(--paper); color: var(--ink); }
    .side-nav a.active { background: var(--accent-soft); color: var(--accent); font-weight: 600; }
    @media (max-width: 820px) { .dash-layout { grid-template-columns: 1fr; } }
  `],
})
export class DashboardShellComponent implements OnInit {
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly roleLabel = computed(() => {
    switch (this.auth.role()) {
      case 'BUYER': return 'Buyer Account';
      case 'SELLER': return 'Seller Account';
      case 'GARAGE': return 'Garage Partner';
      case 'ADMIN': return 'Administrator';
      default: return 'Account';
    }
  });

  readonly links = computed<NavLink[]>(() => {
    switch (this.auth.role()) {
      case 'BUYER':
        return [
          { label: 'My Inspections', path: '/dashboard/tickets' },
          { label: 'My Vehicles', path: '/dashboard/vehicles' },
          { label: 'Inspection Reports', path: '/dashboard/reports' },
          { label: 'My Reviews', path: '/dashboard/reviews' },
        ];
      case 'SELLER':
        return [
          { label: 'My Car Listings', path: '/dashboard/listings' },
          { label: 'Inspection Requests', path: '/dashboard/bookings' },
          { label: 'My Vehicles', path: '/dashboard/vehicles' },
        ];
      case 'GARAGE':
        return [
          { label: 'Garage Profile', path: '/dashboard/profile' },
          { label: 'Working Hours', path: '/dashboard/availability' },
          { label: 'Inspection Jobs', path: '/dashboard/tickets' },
          { label: 'Documents', path: '/dashboard/documents' },
        ];
      case 'ADMIN':
        return [
          { label: 'Garages', path: '/dashboard/garages' },
          { label: 'Users', path: '/dashboard/users' },
          { label: 'Packages', path: '/dashboard/packages' },
          { label: 'Analytics', path: '/dashboard/analytics' },
          { label: 'Audit Logs', path: '/dashboard/audit' },
        ];
      default:
        return [];
    }
  });

  ngOnInit(): void {
    if (this.router.url === '/dashboard') {
      const first = this.links()[0];
      if (first) void this.router.navigateByUrl(first.path);
    }
  }
}
