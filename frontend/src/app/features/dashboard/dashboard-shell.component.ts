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
          <div>
            <p class="eyebrow" style="margin-bottom:4px">{{ auth.role() }}</p>
            <strong style="font-size:12px">{{ auth.user()?.email }}</strong>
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
    .dash-layout { display: grid; grid-template-columns: 240px 1fr; gap: 22px; align-items: start; }
    .sidebar { display: grid; gap: 16px; }
    .side-nav { display: grid; gap: 6px; }
    .side-nav a { padding: 9px 12px; border-radius: 8px; font-size: 12px; font-weight: 500; color: var(--muted); }
    .side-nav a.active, .side-nav a:hover { background: var(--surface); color: var(--accent); font-weight: 600; }
    @media (max-width: 820px) { .dash-layout { grid-template-columns: 1fr; } }
  `],
})
export class DashboardShellComponent implements OnInit {
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly links = computed<NavLink[]>(() => {
    switch (this.auth.role()) {
      case 'BUYER':
        return [
          { label: 'My Tickets', path: '/dashboard/tickets' },
          { label: 'My Vehicles', path: '/dashboard/vehicles' },
          { label: 'Reports', path: '/dashboard/reports' },
          { label: 'Reviews', path: '/dashboard/reviews' },
        ];
      case 'SELLER':
        return [
          { label: 'My Listings', path: '/dashboard/listings' },
          { label: 'Inspection Bookings', path: '/dashboard/bookings' },
          { label: 'My Vehicles', path: '/dashboard/vehicles' },
        ];
      case 'GARAGE':
        return [
          { label: 'Garage Profile', path: '/dashboard/profile' },
          { label: 'Availability', path: '/dashboard/availability' },
          { label: 'Inspection Tickets', path: '/dashboard/tickets' },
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

