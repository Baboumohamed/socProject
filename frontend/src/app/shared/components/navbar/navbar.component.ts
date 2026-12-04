import { Component, inject, signal } from '@angular/core';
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
      <div class="topbar-inner">
        <a class="brand" routerLink="/" (click)="menuOpen.set(false)">
          <span class="brand-mark" aria-hidden="true">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M12 2L4 6v6c0 5 3.4 9.4 8 10.6 4.6-1.2 8-5.6 8-10.6V6l-8-4z"/>
              <path d="M9 12l2 2 4-4"/>
            </svg>
          </span>
          <span>CarPlace</span>
        </a>

        <nav class="desktop-nav" aria-label="Main navigation">
          <a routerLink="/" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: true }">Browse Cars</a>
          <a routerLink="/garages" routerLinkActive="active">Find a Garage</a>
          <a routerLink="/how-it-works" routerLinkActive="active">How It Works</a>
        </nav>

        <div class="actions">
          <button class="sell-pill" type="button" (click)="goSell()">Sell a Car</button>
          <button class="icon-btn" type="button" (click)="theme.toggle()" title="Switch light or dark mode" aria-label="Toggle theme">
            @if (theme.theme() === 'dark') {
              <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M6.34 17.66l-1.41 1.41M19.07 4.93l-1.41 1.41"/>
              </svg>
            } @else {
              <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/>
              </svg>
            }
          </button>

          @if (auth.isAuthenticated()) {
            <app-notification-bell />
            <a class="nav-pill" routerLink="/dashboard">My Account</a>
            <button class="text-button desktop-only" type="button" (click)="auth.logout()">Sign out</button>
          } @else {
            <a class="text-button desktop-only" routerLink="/login">Sign in</a>
            <a class="primary-button nav-cta" routerLink="/register">Get started</a>
          }

          <button class="icon-btn mobile-toggle" type="button" (click)="menuOpen.set(!menuOpen())" aria-label="Toggle menu">
            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              @if (menuOpen()) {
                <path d="M18 6L6 18M6 6l12 12"/>
              } @else {
                <path d="M4 7h16M4 12h16M4 17h16"/>
              }
            </svg>
          </button>
        </div>
      </div>

      @if (menuOpen()) {
        <div class="mobile-drawer">
          <a routerLink="/" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: true }" (click)="menuOpen.set(false)">Browse Cars</a>
          <a routerLink="/garages" routerLinkActive="active" (click)="menuOpen.set(false)">Find a Garage</a>
          <a routerLink="/how-it-works" routerLinkActive="active" (click)="menuOpen.set(false)">How It Works</a>
          <button class="drawer-btn" type="button" (click)="goSell(); menuOpen.set(false)">Sell a Car</button>
          @if (auth.isAuthenticated()) {
            <a routerLink="/dashboard" (click)="menuOpen.set(false)">My Account</a>
            <button class="drawer-btn danger" type="button" (click)="auth.logout(); menuOpen.set(false)">Sign out</button>
          } @else {
            <a routerLink="/login" (click)="menuOpen.set(false)">Sign in</a>
          }
        </div>
      }
    </header>
  `,
  styles: [`
    .topbar {
      position: sticky;
      top: 0;
      z-index: 400;
      border-bottom: 1px solid var(--line);
      background: var(--surface-soft);
      backdrop-filter: saturate(180%) blur(20px);
      -webkit-backdrop-filter: saturate(180%) blur(20px);
    }
    .topbar-inner {
      width: 100%;
      height: 64px;
      padding: 0 clamp(16px, 2vw, 28px);
      display: grid;
      grid-template-columns: 1fr auto 1fr;
      align-items: center;
      gap: 16px;
    }
    .brand {
      justify-self: start;
      display: inline-flex;
      align-items: center;
      gap: 11px;
      font-size: 17px;
      font-weight: 600;
      letter-spacing: -0.025em;
      color: var(--ink);
    }
    .brand-mark {
      display: grid;
      width: 34px;
      height: 34px;
      place-items: center;
      background: linear-gradient(145deg, var(--accent-2), var(--accent));
      color: var(--accent-foreground);
      border-radius: 10px;
      box-shadow: 0 4px 12px color-mix(in srgb, var(--accent) 35%, transparent);
    }
    .desktop-nav {
      display: flex;
      align-items: center;
      gap: 2px;
      padding: 4px;
      border-radius: 999px;
      background: var(--surface-subtle);
      font-size: 14px;
      color: var(--muted);
      font-weight: 500;
    }
    .desktop-nav a {
      position: relative;
      padding: 8px 18px;
      border-radius: 999px;
      transition: color .2s var(--ease), background .2s var(--ease), box-shadow .2s var(--ease);
    }
    .desktop-nav a:hover { color: var(--ink); }
    .desktop-nav a.active {
      background: var(--surface);
      color: var(--ink);
      font-weight: 600;
      box-shadow: var(--shadow-sm);
    }
    .actions {
      justify-self: end;
      display: flex;
      align-items: center;
      gap: 12px;
    }
    .sell-pill, .nav-pill {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      height: 40px;
      padding: 0 16px;
      border-radius: 999px;
      border: 1px solid var(--line-strong);
      background: var(--surface);
      color: var(--ink);
      font-size: 14px;
      font-weight: 500;
      cursor: pointer;
      transition: background .15s ease;
    }
    .sell-pill:hover, .nav-pill:hover { background: var(--surface-subtle); }
    .nav-cta {
      min-height: 40px;
      padding: 0 19px;
      background: var(--accent);
      box-shadow: none;
      color: var(--accent-foreground);
      font-size: 14px;
    }
    .nav-cta:hover:not(:disabled) { background: var(--accent-hover); }
    .icon-btn {
      display: inline-grid;
      place-items: center;
      width: 40px;
      height: 40px;
      border: 1px solid var(--line);
      border-radius: 999px;
      background: var(--surface);
      color: var(--ink);
      cursor: pointer;
      transition: background .15s ease;
    }
    .icon-btn:hover { background: var(--surface-subtle); }
    .mobile-toggle { display: none; }
    .mobile-drawer {
      display: grid;
      gap: 4px;
      padding: 12px 24px 18px;
      border-top: 1px solid var(--line);
      background: var(--surface);
    }
    .mobile-drawer a, .drawer-btn {
      text-align: left;
      padding: 10px 12px;
      border-radius: 10px;
      border: 0;
      background: transparent;
      color: var(--ink);
      font: inherit;
      font-size: 14px;
      font-weight: 500;
      cursor: pointer;
    }
    .mobile-drawer a.active, .mobile-drawer a:hover, .drawer-btn:hover { background: var(--surface-subtle); }
    .drawer-btn.danger { color: var(--danger); }

    @media (max-width: 520px) {
      .topbar-inner { padding: 0 16px; gap: 8px; }
      .brand { gap: 8px; font-size: 16px; }
      .actions { gap: 8px; }
      .nav-cta { padding: 0 14px; }
    }
    @media (max-width: 860px) {
      .topbar-inner { display: flex; justify-content: space-between; }
      .desktop-nav, .sell-pill, .desktop-only { display: none; }
      .mobile-toggle { display: inline-grid; }
    }
  `],
})
export class NavbarComponent {
  readonly auth = inject(AuthService);
  readonly theme = inject(ThemeService);
  private readonly router = inject(Router);
  private readonly toast = inject(ToastService);
  readonly menuOpen = signal(false);

  goSell(): void {
    if (!this.auth.isAuthenticated()) {
      void this.router.navigate(['/register'], { queryParams: { returnUrl: '/sell' } });
      return;
    }
    if (this.auth.isClient()) {
      void this.router.navigateByUrl('/sell');
      return;
    }
    this.toast.error('Please sign in with a Client account to post a car for sale.');
  }
}
