import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-footer',
  standalone: true,
  imports: [RouterLink],
  template: `
    <footer class="footer">
      <div class="footer-inner">
        <div class="footer-brand">
          <a class="brand" routerLink="/">
            <span class="brand-mark" aria-hidden="true">
              <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
                <path d="M12 2L4 6v6c0 5 3.4 9.4 8 10.6 4.6-1.2 8-5.6 8-10.6V6l-8-4z"/><path d="M9 12l2 2 4-4"/>
              </svg>
            </span>
            CarPlace
          </a>
          <p>Trusted car checks before you buy. Independent inspections for Tunisia’s used-car market.</p>
        </div>

        <nav class="col" aria-label="Marketplace">
          <h4>Marketplace</h4>
          <a routerLink="/">Browse cars</a>
          <a routerLink="/garages">Find a garage</a>
          <a routerLink="/how-it-works">How it works</a>
        </nav>

        <nav class="col" aria-label="Get started">
          <h4>Get started</h4>
          <a routerLink="/sell">Sell a car</a>
          <a routerLink="/register">Create an account</a>
          <a routerLink="/login">Sign in</a>
        </nav>
      </div>

      <div class="footer-bottom">
        <span>© {{ year }} CarPlace. All rights reserved.</span>
        <span>Independent inspections. Better decisions.</span>
      </div>
    </footer>
  `,
  styles: [`
    .footer { margin-top: clamp(24px, 4vw, 56px); border-top: 1px solid var(--line); background: var(--surface); }
    .footer-inner {
      max-width: 1320px; margin: 0 auto; padding: clamp(40px, 5vw, 64px) clamp(20px, 4vw, 48px) 32px;
      display: grid; grid-template-columns: 1.6fr 1fr 1fr; gap: 40px;
    }
    .brand { display: inline-flex; align-items: center; gap: 11px; color: var(--ink); font-size: 18px; font-weight: 650; letter-spacing: -0.025em; }
    .brand-mark {
      display: grid; width: 34px; height: 34px; place-items: center; border-radius: 10px; color: var(--accent-foreground);
      background: linear-gradient(145deg, var(--accent-2), var(--accent));
    }
    .footer-brand p { max-width: 340px; margin: 16px 0 0; color: var(--muted); font-size: 15px; line-height: 1.6; }
    .col { display: grid; align-content: start; gap: 12px; }
    .col h4 { margin: 0 0 4px; color: var(--ink); font-size: 14px; font-weight: 600; }
    .col a { width: fit-content; color: var(--muted); font-size: 15px; transition: color .2s var(--ease); }
    .col a:hover { color: var(--accent); }
    .footer-bottom {
      display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 8px 24px;
      max-width: 1320px; margin: 0 auto; padding: 22px clamp(20px, 4vw, 48px) 32px; border-top: 1px solid var(--line);
      color: var(--muted); font-size: 14px;
    }
    @media (max-width: 760px) { .footer-inner { grid-template-columns: 1fr 1fr; } .footer-brand { grid-column: 1 / -1; } }
  `],
})
export class FooterComponent {
  readonly year = new Date().getFullYear();
}
