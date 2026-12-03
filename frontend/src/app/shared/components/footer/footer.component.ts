import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-footer',
  standalone: true,
  imports: [RouterLink],
  template: `
    <footer class="footer">
      <div class="footer-inner">
        <span class="brand"><strong>AutoInspect</strong> — Trusted car checks before you buy.</span>
        <nav class="links" aria-label="Footer navigation">
          <a routerLink="/">Browse cars</a>
          <a routerLink="/garages">Find a garage</a>
          <a routerLink="/how-it-works">How it works</a>
          <a routerLink="/sell">Sell a car</a>
        </nav>
      </div>
    </footer>
  `,
  styles: [`
    .footer {
      margin-top: auto;
      border-top: 1px solid var(--line);
      background: var(--surface);
    }
    .footer-inner {
      max-width: 1140px;
      margin: 0 auto;
      padding: 24px;
      display: flex;
      align-items: center;
      justify-content: space-between;
      flex-wrap: wrap;
      gap: 14px;
      font-size: 13px;
      color: var(--muted);
    }
    .brand strong { color: var(--ink); font-weight: 600; }
    .links { display: flex; align-items: center; flex-wrap: wrap; gap: 22px; }
    .links a:hover { color: var(--accent); text-decoration: underline; }
  `],
})
export class FooterComponent {}
