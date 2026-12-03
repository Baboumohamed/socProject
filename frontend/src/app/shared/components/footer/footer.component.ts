import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-footer',
  standalone: true,
  imports: [RouterLink],
  template: `
    <footer class="footer">
      <span class="brand"><strong>autoinspect</strong> — Independent pre-purchase vehicle inspections</span>
      <nav class="links" aria-label="Footer navigation">
        <a routerLink="/">Browse cars</a>
        <a routerLink="/garages">Verified garages</a>
        <a routerLink="/how-it-works">How it works</a>
        <a routerLink="/book">Book inspection</a>
      </nav>
    </footer>
  `,
  styles: [`
    .footer {
      margin-top: auto;
      padding: 22px 5%;
      border-top: 1px solid var(--line);
      display: flex;
      align-items: center;
      justify-content: space-between;
      flex-wrap: wrap;
      gap: 12px;
      font-size: 11px;
      color: var(--muted);
    }
    .links { display: flex; align-items: center; flex-wrap: wrap; gap: 18px; }
    .links a:hover { color: var(--accent); text-decoration: underline; }
  `],
})
export class FooterComponent {}
