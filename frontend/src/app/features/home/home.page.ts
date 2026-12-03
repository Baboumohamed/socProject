import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-home-page',
  standalone: true,
  imports: [RouterLink],
  template: `
    <section class="hero page-container">
      <div>
        <p class="eyebrow"><span class="live-dot"></span> A clearer way to buy used</p>
        <h1>Love the car.<br><span>Know the facts.</span></h1>
        <p class="lead">A second opinion from a qualified independent garage can make all the difference. Inspect any vehicle or marketplace listing with a certified 13-point checklist.</p>
        <div class="row-actions">
          <a class="primary-button" routerLink="/book">Start an inspection →</a>
          <a class="secondary-button" routerLink="/cars">Browse marketplace</a>
        </div>
      </div>
      <div class="hero-art">
        <svg viewBox="0 0 760 340" fill="none" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
          <path d="M92 229h40l38-70c10-18 25-29 46-33l130-25c22-4 42-1 60 10l111 68 87 17c27 5 43 23 43 49v24H92v-40Z" fill="#222624"/>
          <path d="m222 149 131-25c17-3 32-1 45 7l76 47H186l25-45c3-5 7-8 11-9Z" fill="#d9e1d7"/>
          <path d="m370 127 21 4c4 1 8 3 12 5l77 47H356l14-56Z" fill="#c1d0c3"/>
          <path d="M184 194h414" stroke="#626b63" stroke-width="3"/>
          <path d="M115 226h54m407 0h50" stroke="#c3e66b" stroke-width="9" stroke-linecap="round"/>
          <circle cx="221" cy="266" r="44" fill="#121513"/><circle cx="221" cy="266" r="21" fill="#d3d8d1"/>
          <circle cx="543" cy="266" r="44" fill="#121513"/><circle cx="543" cy="266" r="21" fill="#d3d8d1"/>
        </svg>
      </div>
    </section>

    <section class="strip">
      <div><span class="num">01</span><div><strong>People, not guesswork</strong><small>Qualified independent professionals</small></div></div>
      <div><span class="num">02</span><div><strong>Clarity, not pressure</strong><small>13-category immutable inspection reports</small></div></div>
      <div><span class="num">03</span><div><strong>Your decision, always</strong><small>Verified garages &amp; instant PDF export</small></div></div>
    </section>
  `,
  styles: [`
    .hero { display: grid; grid-template-columns: 1fr 1fr; align-items: center; gap: 36px; padding-top: 56px; padding-bottom: 56px; }
    h1 { font-size: clamp(42px, 5vw, 68px); line-height: 1.04; letter-spacing: -2.4px; margin-bottom: 18px; }
    h1 span { color: var(--muted); }
    .lead { max-width: 440px; color: var(--muted); font-size: 14px; line-height: 1.75; margin-bottom: 24px; }
    .hero-art svg { width: 100%; height: auto; filter: drop-shadow(0 18px 14px rgba(0,0,0,.15)); }
    .strip { display: grid; grid-template-columns: repeat(3, 1fr); gap: 20px; padding: 26px 5%; border-top: 1px solid var(--line); border-bottom: 1px solid var(--line); background: var(--surface-soft); }
    .strip > div { display: flex; justify-content: center; align-items: center; gap: 12px; }
    .num { color: var(--accent); font-weight: 700; font-size: 12px; }
    .strip strong, .strip small { display: block; }
    .strip strong { font-size: 12px; }
    .strip small { color: var(--muted); font-size: 11px; }
    @media (max-width: 780px) { .hero, .strip { grid-template-columns: 1fr; } }
  `],
})
export class HomePage {}
