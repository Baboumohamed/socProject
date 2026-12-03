import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';
import { ThemeService } from '../../../core/services/theme.service';
import { ToastService } from '../../../core/services/toast.service';
import { NotificationBellComponent } from '../notification-bell/notification-bell.component';

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [RouterLink, RouterLinkActive, NotificationBellComponent],
  template: `
    <header class="topbar">
      <a class="brand" routerLink="/">
        <span class="brand-mark">A</span>
        <span>autoinspect</span>
      </a>
      <nav aria-label="Main navigation">
        <a routerLink="/" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: true }">Cars</a>
        <a routerLink="/garages" routerLinkActive="active">Verified garages</a>
        <a routerLink="/how-it-works" routerLinkActive="active">How it works</a>
      </nav>
      <div class="actions">
        <button class="secondary-button" type="button" (click)="goSell()">Sell your car</button>
        <button class="icon-btn" type="button" (click)="theme.toggle()" title="Toggle theme" aria-label="Toggle theme">
          {{ theme.theme() === 'dark' ? '☀' : '◐' }}
        </button>
        @if (auth.isAuthenticated()) {
          <app-notification-bell />
          <a class="text-button" routerLink="/dashboard">Dashboard</a>
          <button class="secondary-button" type="button" (click)="auth.logout()">Logout</button>
        } @else {
          <a class="text-button" routerLink="/login">Sign in</a>
          <a class="primary-button" routerLink="/register">Get started</a>
        }
      </div>
    </header>
  `,
  styles: [`
    .topbar { height: 74px; padding: 0 5%; display: flex; align-items: center; justify-content: space-between; border-bottom: 1px solid var(--line); background: var(--surface-soft); backdrop-filter: blur(10px); position: sticky; top: 0; z-index: 400; }
    .brand { display: inline-flex; align-items: center; gap: 10px; font-size: 15px; font-weight: 700; letter-spacing: -.4px; }
    .brand-mark { display: grid; width: 27px; height: 27px; place-items: center; background: var(--ink); color: var(--lime); border-radius: 9px; font-size: 15px; }
    nav { display: flex; gap: 26px; font-size: 12px; color: var(--muted); font-weight: 500; }
    nav a.active, nav a:hover { color: var(--accent); font-weight: 600; }
    .actions { display: flex; align-items: center; gap: 10px; }
    .icon-btn { display: inline-grid; place-items: center; width: 34px; height: 34px; border: 1px solid var(--line); border-radius: 9px; background: var(--surface); color: var(--ink); cursor: pointer; }
    @media (max-width: 820px) { nav { display: none; } }
  `],
})
export class NavbarComponent {
  readonly auth = inject(AuthService);
  readonly theme = inject(ThemeService);
  private readonly router = inject(Router);
  private readonly toast = inject(ToastService);

  goSell(): void {
    if (!this.auth.isAuthenticated()) {
      void this.router.navigate(['/register'], { queryParams: { role: 'SELLER', returnUrl: '/sell' } });
      return;
    }
    if (this.auth.role() === 'SELLER') {
      void this.router.navigateByUrl('/sell');
      return;
    }
    this.toast.error('A Seller account is required to publish a listing.');
  }
}
