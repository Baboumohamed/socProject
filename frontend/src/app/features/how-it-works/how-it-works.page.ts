import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-how-it-works-page',
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="page-container">
      <p class="eyebrow">A better kind of test drive</p>
      <h2>One more look. <span>A lot more clarity.</span></h2>
      <div class="steps">
        <article class="card">
          <span class="eyebrow">01 / Start</span>
          <h3>Choose vehicle &amp; live slot</h3>
          <p class="muted">Select your own vehicle or any marketplace listing, pick an inspection package, and reserve an open slot at a SOAP-verified garage.</p>
        </article>
        <article class="card">
          <span class="eyebrow">02 / Inspect</span>
          <h3>13-category certified checklist</h3>
          <p class="muted">The garage inspects engine, transmission, brakes, suspension, tires, electricals, lighting, chassis, interior, exhaust, HVAC, leaks, and road test.</p>
        </article>
        <article class="card">
          <span class="eyebrow">03 / Decide</span>
          <h3>Immutable report &amp; PDF</h3>
          <p class="muted">Receive real-time SSE notifications when the report is submitted, download the certified PDF, and leave a verified rating.</p>
        </article>
      </div>
      <div style="margin-top:28px">
        <a class="primary-button" routerLink="/book">Book an inspection now →</a>
      </div>
    </div>
  `,
  styles: [`
    h2 span { color: var(--muted); }
    .steps { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; margin-top: 24px; }
    @media (max-width: 780px) { .steps { grid-template-columns: 1fr; } }
  `],
})
export class HowItWorksPage {}
