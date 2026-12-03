import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

interface InspectionArea {
  code: string;
  label: string;
  detail: string;
  iconPaths: string[];
}

@Component({
  selector: 'app-how-it-works-page',
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="page-container hiw-page">
      <section class="hiw-hero card">
        <p class="eyebrow">
          <span class="live-dot" aria-hidden="true"></span>
          Independent Car Inspections
        </p>
        <h1>Know the truth about any used car <span>before you buy it.</span></h1>
        <p class="hiw-lead">
          AutoInspect connects car buyers and sellers with trusted local garages across Tunisia.
          Book a hands-on mechanic check before paying, and get a plain-English report you can rely on.
        </p>
        <div class="hiw-hero-actions">
          <a class="primary-button" routerLink="/">Browse cars for sale</a>
          <a class="secondary-button" routerLink="/garages">Find a verified garage</a>
        </div>
      </section>

      <section class="hiw-section" aria-labelledby="steps-heading">
        <div class="section-head">
          <p class="eyebrow">How It Works</p>
          <h2 id="steps-heading">Three simple steps to peace of mind</h2>
        </div>

        <div class="steps-grid">
          <article class="card step-card">
            <div class="step-top">
              <span class="step-badge">Step 1</span>
              <span class="step-icon" aria-hidden="true">
                <svg viewBox="0 0 24 24"><rect x="3" y="4" width="18" height="18" rx="2"/><path d="M16 2v4M8 2v4M3 10h18"/></svg>
              </span>
            </div>
            <h3>Pick a car &amp; time slot</h3>
            <p class="muted">
              Choose any car on the marketplace, pick an inspection level, and select a nearby garage at a time that works for you.
            </p>
          </article>

          <article class="card step-card">
            <div class="step-top">
              <span class="step-badge">Step 2</span>
              <span class="step-icon" aria-hidden="true">
                <svg viewBox="0 0 24 24"><path d="M9 11l3 3L22 4"/><path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11"/></svg>
              </span>
            </div>
            <h3>13-point mechanic checkup</h3>
            <p class="muted">
              A certified mechanic checks the engine, brakes, tires, electronics, body, and takes the car for a road test.
            </p>
          </article>

          <article class="card step-card">
            <div class="step-top">
              <span class="step-badge">Step 3</span>
              <span class="step-icon" aria-hidden="true">
                <svg viewBox="0 0 24 24"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><path d="M14 2v6h6M16 13H8M16 17H8M10 9H8"/></svg>
              </span>
            </div>
            <h3>Read your report &amp; decide</h3>
            <p class="muted">
              Follow live updates from your account. When done, download the official PDF report and decide with full confidence.
            </p>
          </article>
        </div>
      </section>

      <section class="hiw-section" aria-labelledby="categories-heading">
        <div class="section-head">
          <p class="eyebrow">What We Check</p>
          <h2 id="categories-heading">13 essential parts checked on every visit</h2>
          <p class="muted section-sub">
            Every area below receives its own clear rating and mechanic notes, so nothing stays hidden.
          </p>
        </div>

        <div class="categories-grid">
          @for (item of categories; track item.code; let i = $index) {
            <article class="card category-card">
              <div class="category-icon" aria-hidden="true">
                <svg viewBox="0 0 24 24">
                  @for (d of item.iconPaths; track d) {
                    <path [attr.d]="d" />
                  }
                </svg>
              </div>
              <div class="category-copy">
                <div class="category-title-row">
                  <span class="category-num">{{ (i + 1).toString().padStart(2, '0') }}</span>
                  <h3>{{ item.label }}</h3>
                </div>
                <p class="muted">{{ item.detail }}</p>
              </div>
            </article>
          }
        </div>
      </section>

      <section class="card hiw-cta">
        <div>
          <p class="eyebrow">Ready to start?</p>
          <h2>Buy or sell with total clarity.</h2>
          <p class="muted">Browse verified listings or find a trusted garage near you in seconds.</p>
        </div>
        <div class="hiw-cta-actions">
          <a class="primary-button" routerLink="/">Browse cars</a>
          <a class="secondary-button" routerLink="/garages">Find a garage</a>
        </div>
      </section>
    </div>
  `,
  styles: [`
    .hiw-page { display: grid; gap: 40px; }
    .hiw-hero {
      padding: 40px 36px;
      background:
        radial-gradient(640px 260px at 95% 0%, var(--accent-soft), transparent 65%),
        var(--surface);
    }
    .hiw-hero h1 {
      font-size: clamp(28px, 4vw, 44px);
      line-height: 1.12;
      max-width: 720px;
      margin: 0 0 14px;
    }
    .hiw-hero h1 span { color: var(--muted); }
    .hiw-lead {
      max-width: 640px;
      font-size: 16px;
      line-height: 1.6;
      color: var(--muted);
      margin: 0 0 24px;
    }
    .hiw-hero-actions { display: flex; flex-wrap: wrap; gap: 12px; }

    .hiw-section { display: grid; gap: 18px; }
    .section-head h2 {
      font-size: clamp(22px, 2.5vw, 28px);
      line-height: 1.25;
      margin: 0;
    }
    .section-sub { max-width: 620px; margin: 8px 0 0; }

    .steps-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 18px; }
    .step-card { display: grid; align-content: start; gap: 12px; padding: 26px; }
    .step-top { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
    .step-badge {
      font-size: 11px; font-weight: 700; letter-spacing: .04em; text-transform: uppercase;
      padding: 4px 12px; border-radius: 999px;
      background: var(--accent-soft); color: var(--accent);
    }
    .step-icon, .category-icon {
      width: 38px; height: 38px; border-radius: 12px;
      display: inline-flex; align-items: center; justify-content: center;
      background: var(--paper); border: 1px solid var(--line); color: var(--accent); flex-shrink: 0;
    }
    .step-icon svg, .category-icon svg {
      width: 18px; height: 18px; fill: none; stroke: currentColor;
      stroke-width: 1.8; stroke-linecap: round; stroke-linejoin: round;
    }
    .step-card h3 { font-size: 17px; margin: 2px 0 0; }
    .step-card p { margin: 0; line-height: 1.55; }

    .categories-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(240px, 1fr)); gap: 14px; }
    .category-card { display: flex; align-items: flex-start; gap: 12px; padding: 18px; }
    .category-copy { display: grid; gap: 4px; min-width: 0; }
    .category-title-row { display: flex; align-items: baseline; gap: 7px; }
    .category-num { font-size: 11px; font-weight: 700; color: var(--accent); }
    .category-card h3 { font-size: 14px; font-weight: 600; margin: 0; line-height: 1.3; }
    .category-card p { margin: 0; font-size: 12.5px; line-height: 1.45; }

    .hiw-cta {
      padding: 32px 36px;
      display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 20px;
      background:
        linear-gradient(120deg, var(--accent-soft), transparent 60%),
        var(--surface);
    }
    .hiw-cta h2 { font-size: clamp(22px, 2.4vw, 28px); margin: 0 0 6px; }
    .hiw-cta p:last-child { margin: 0; }
    .hiw-cta-actions { display: flex; flex-wrap: wrap; gap: 12px; }

    @media (max-width: 860px) {
      .steps-grid { grid-template-columns: 1fr; }
    }
    @media (max-width: 600px) {
      .hiw-hero, .hiw-cta { padding: 24px 20px; }
    }
  `],
})
export class HowItWorksPage {
  readonly categories: InspectionArea[] = [
    {
      code: 'ENGINE',
      label: 'Engine & Drivetrain',
      detail: 'Start-up sound, idle smoothness, belts, and computer health scan',
      iconPaths: ['M4 10h12l2 3h2v4h-3l-2 2H7l-3-3v-6z', 'M9 6h6M12 6v4'],
    },
    {
      code: 'TRANSMISSION',
      label: 'Gearbox & Clutch',
      detail: 'Smooth gear changes, clutch feel, and power delivery',
      iconPaths: ['M6 5v14M12 5v14M18 5v7', 'M6 12h12'],
    },
    {
      code: 'BRAKES',
      label: 'Brakes',
      detail: 'Brake pads, discs, fluid lines, and handbrake hold',
      iconPaths: ['M12 12m-8 0a8 8 0 1 0 16 0a8 8 0 1 0 -16 0', 'M12 12m-3 0a3 3 0 1 0 6 0a3 3 0 1 0 -6 0'],
    },
    {
      code: 'SUSPENSION',
      label: 'Suspension & Steering',
      detail: 'Shock absorbers, steering alignment, and ride comfort',
      iconPaths: ['M12 3v3M8 6h8l-6 4h6l-6 4h6l-4 4v3'],
    },
    {
      code: 'TIRES_WHEELS',
      label: 'Tires & Wheels',
      detail: 'Remaining tire tread, even wear, sidewalls, and rims',
      iconPaths: ['M12 12m-9 0a9 9 0 1 0 18 0a9 9 0 1 0 -18 0', 'M12 12m-4 0a4 4 0 1 0 8 0a4 4 0 1 0 -8 0'],
    },
    {
      code: 'ELECTRICAL',
      label: 'Battery & Electronics',
      detail: 'Battery life, charging system, sensors, and dashboard lights',
      iconPaths: ['M13 2L4 14h7l-1 8 9-12h-7l1-8z'],
    },
    {
      code: 'LIGHTING',
      label: 'Lights & Signals',
      detail: 'Headlights, brake lights, turn signals, and hazard lights',
      iconPaths: ['M9 18h6M10 21h4', 'M9 14c-1.5-1.2-2.5-3-2.5-5a5.5 5.5 0 0 1 11 0c0 2-1 3.8-2.5 5'],
    },
    {
      code: 'BODY_CHASSIS',
      label: 'Body & Underbody',
      detail: 'Panel fit, paint condition, chassis frame, and rust check',
      iconPaths: ['M12 3l7 3v5c0 4.5-3 8.5-7 10-4-1.5-7-5.5-7-10V6l7-3z'],
    },
    {
      code: 'INTERIOR',
      label: 'Interior & Controls',
      detail: 'Seats, seatbelts, windows, gauges, and cabin features',
      iconPaths: ['M4 7h16v10H4z', 'M8 17v3M16 17v3M8 11h8'],
    },
    {
      code: 'EXHAUST_EMISSIONS',
      label: 'Exhaust & Smoke',
      detail: 'Exhaust condition, smoke check, and emissions system',
      iconPaths: ['M3 14h10l3-4h5', 'M17 6c1.5 0 2 1 3 1'],
    },
    {
      code: 'COOLING_HVAC',
      label: 'Cooling & Air Conditioning',
      detail: 'Engine cooling fan, radiator, A/C cold air, and heater',
      iconPaths: ['M12 3v18M4.2 7.5l15.6 9M19.8 7.5l-15.6 9'],
    },
    {
      code: 'FLUIDS_LEAKS',
      label: 'Fluids & Leaks',
      detail: 'Oil, coolant, brake fluid levels, and under-car leaks',
      iconPaths: ['M12 3s6 6.8 6 11a6 6 0 0 1-12 0c0-4.2 6-11 6-11z'],
    },
    {
      code: 'ROAD_TEST',
      label: 'Road Test',
      detail: 'Real driving test for acceleration, braking, noise, and handling',
      iconPaths: ['M4 19L9 5M20 19L15 5M12 8v2M12 13v3'],
    },
  ];
}
