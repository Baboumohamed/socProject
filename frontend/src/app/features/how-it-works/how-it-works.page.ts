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
          Independent Pre-Purchase Inspections
        </p>
        <h1>Know what you're buying <span>before you buy it.</span></h1>
        <p class="hiw-lead">
          AutoInspect connects used-car buyers and sellers with verified independent garages across Tunisia.
          Book a comprehensive mechanical and safety inspection before agreeing on a price, and get a clear,
          objective report you can trust.
        </p>
        <div class="hiw-hero-actions">
          <a class="primary-button" routerLink="/book">Book an inspection →</a>
          <a class="secondary-button" routerLink="/garages">Explore verified garages</a>
        </div>
      </section>

      <section class="hiw-section" aria-labelledby="steps-heading">
        <div class="section-head">
          <p class="eyebrow">How it works</p>
          <h2 id="steps-heading">Three straightforward steps from listing to peace of mind</h2>
        </div>

        <div class="steps-grid">
          <article class="card step-card">
            <div class="step-top">
              <span class="step-badge">01 / Start</span>
              <span class="step-icon" aria-hidden="true">
                <svg viewBox="0 0 24 24"><rect x="3" y="4" width="18" height="18" rx="2"/><path d="M16 2v4M8 2v4M3 10h18"/></svg>
              </span>
            </div>
            <h3>Choose a car, package &amp; time slot</h3>
            <p class="muted">
              Select a car from our marketplace or add your own vehicle, pick the inspection level that fits
              your needs, and reserve an available time slot at an approved garage nearby.
            </p>
          </article>

          <article class="card step-card">
            <div class="step-top">
              <span class="step-badge">02 / Inspect</span>
              <span class="step-icon" aria-hidden="true">
                <svg viewBox="0 0 24 24"><path d="M9 11l3 3L22 4"/><path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11"/></svg>
              </span>
            </div>
            <h3>Independent 13-point checkup</h3>
            <p class="muted">
              A certified mechanic inspects the car hands-on—covering mechanical systems, safety components,
              leaks, bodywork, and a road test—recording detailed findings for every area.
            </p>
          </article>

          <article class="card step-card">
            <div class="step-top">
              <span class="step-badge">03 / Decide</span>
              <span class="step-icon" aria-hidden="true">
                <svg viewBox="0 0 24 24"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><path d="M14 2v6h6M16 13H8M16 17H8M10 9H8"/></svg>
              </span>
            </div>
            <h3>Review your report &amp; decide</h3>
            <p class="muted">
              Receive live updates as your inspection progresses. Once complete, review the overall verdict,
              identified issues, and downloadable PDF—then buy with confidence and rate the garage.
            </p>
          </article>
        </div>
      </section>

      <section class="hiw-section" aria-labelledby="categories-heading">
        <div class="section-head">
          <p class="eyebrow">13-Category Checklist</p>
          <h2 id="categories-heading">Every key system checked by an independent mechanic</h2>
          <p class="muted section-sub">
            Each inspection covers the 13 core areas below, rated individually so hidden wear or safety issues
            never catch you off guard after purchase.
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

      <section class="hiw-section" aria-labelledby="report-heading">
        <div class="section-head">
          <p class="eyebrow">Your Inspection Report</p>
          <h2 id="report-heading">Clear facts to buy fairly or walk away early</h2>
        </div>

        <div class="report-grid">
          <article class="card report-card">
            <h3>Overall condition verdict</h3>
            <p class="muted">
              A straightforward overall verdict and mechanic summary showing whether the car is ready to buy,
              needs minor attention, or carries major risks.
            </p>
          </article>

          <article class="card report-card">
            <h3>Identified issues &amp; safety notes</h3>
            <p class="muted">
              Clear highlights of defects found, safety concerns, practical recommendations, and estimated
              repair costs when work is needed.
            </p>
          </article>

          <article class="card report-card">
            <h3>Category-by-category findings</h3>
            <p class="muted">
              Individual condition ratings and written notes across all 13 inspection areas rather than a vague
              pass/fail stamp.
            </p>
          </article>

          <article class="card report-card">
            <h3>Locked record &amp; downloadable PDF</h3>
            <p class="muted">
              Submitted reports are locked against tampering and include a clean PDF copy you can download,
              save, or share during price negotiations.
            </p>
          </article>
        </div>
      </section>

      <section class="card hiw-cta">
        <div>
          <p class="eyebrow">Ready to inspect?</p>
          <h2>Get an independent check before making an offer.</h2>
          <p class="muted">Choose a verified garage and lock in an inspection slot in minutes.</p>
        </div>
        <div class="hiw-cta-actions">
          <a class="primary-button" routerLink="/book">Book an inspection now →</a>
          <a class="secondary-button" routerLink="/">Browse cars for sale</a>
        </div>
      </section>
    </div>
  `,
  styles: [`
    .hiw-page { display: grid; gap: 40px; }
    .hiw-hero {
      padding: 36px 32px;
      background:
        radial-gradient(640px 260px at 95% 0%, rgba(195, 230, 107, 0.22), transparent 65%),
        var(--surface-soft);
    }
    .hiw-hero h1 {
      font-size: clamp(1.9rem, 3.6vw, 2.75rem);
      line-height: 1.14;
      letter-spacing: -0.02em;
      max-width: 720px;
      margin: 0 0 14px;
    }
    .hiw-hero h1 span { color: var(--accent); }
    .hiw-lead {
      max-width: 660px;
      font-size: 14px;
      line-height: 1.65;
      color: var(--muted);
      margin: 0 0 24px;
    }
    .hiw-hero-actions { display: flex; flex-wrap: wrap; gap: 12px; }

    .hiw-section { display: grid; gap: 18px; }
    .section-head h2 {
      font-size: clamp(1.3rem, 2.2vw, 1.7rem);
      line-height: 1.25;
      letter-spacing: -0.015em;
      margin: 0;
    }
    .section-sub { max-width: 620px; margin: 8px 0 0; line-height: 1.55; }

    .steps-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 16px; }
    .step-card { display: grid; align-content: start; gap: 10px; padding: 24px; }
    .step-top { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
    .step-badge {
      font-size: 10px; font-weight: 700; letter-spacing: 1.2px; text-transform: uppercase;
      padding: 4px 10px; border-radius: 999px;
      background: rgba(195, 230, 107, 0.28); color: var(--ink);
    }
    .step-icon, .category-icon {
      width: 34px; height: 34px; border-radius: 9px;
      display: inline-flex; align-items: center; justify-content: center;
      border: 1px solid var(--line); background: var(--surface); color: var(--accent); flex-shrink: 0;
    }
    .step-icon svg, .category-icon svg {
      width: 17px; height: 17px; fill: none; stroke: currentColor;
      stroke-width: 1.8; stroke-linecap: round; stroke-linejoin: round;
    }
    .step-card h3 { font-size: 16px; margin: 4px 0 0; }
    .step-card p { margin: 0; line-height: 1.6; }

    .categories-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(230px, 1fr)); gap: 12px; }
    .category-card { display: flex; align-items: flex-start; gap: 12px; padding: 16px; }
    .category-copy { display: grid; gap: 4px; min-width: 0; }
    .category-title-row { display: flex; align-items: baseline; gap: 7px; }
    .category-num { font-size: 10px; font-weight: 700; color: var(--accent); letter-spacing: 0.8px; }
    .category-card h3 { font-size: 13px; font-weight: 600; margin: 0; line-height: 1.3; }
    .category-card p { margin: 0; font-size: 11px; line-height: 1.45; }

    .report-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 14px; }
    .report-card { padding: 22px; display: grid; gap: 8px; }
    .report-card h3 { font-size: 15px; margin: 0; }
    .report-card p { margin: 0; line-height: 1.6; }

    .hiw-cta {
      padding: 28px 32px;
      display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 20px;
      background:
        linear-gradient(120deg, rgba(195, 230, 107, 0.16), transparent 60%),
        var(--surface-soft);
    }
    .hiw-cta h2 { font-size: clamp(1.25rem, 2vw, 1.55rem); margin: 0 0 6px; }
    .hiw-cta p:last-child { margin: 0; }
    .hiw-cta-actions { display: flex; flex-wrap: wrap; gap: 10px; }

    @media (max-width: 860px) {
      .steps-grid { grid-template-columns: 1fr; }
      .report-grid { grid-template-columns: 1fr; }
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
      detail: 'Cold start, idle stability, belts, mounts & OBD diagnostics',
      iconPaths: ['M4 10h12l2 3h2v4h-3l-2 2H7l-3-3v-6z', 'M9 6h6M12 6v4'],
    },
    {
      code: 'TRANSMISSION',
      label: 'Transmission & Clutch',
      detail: 'Gear shifts, clutch bite point & drivetrain response',
      iconPaths: ['M6 5v14M12 5v14M18 5v7', 'M6 12h12'],
    },
    {
      code: 'BRAKES',
      label: 'Braking System',
      detail: 'Pads, discs, calipers, lines & parking brake hold',
      iconPaths: ['M12 12m-8 0a8 8 0 1 0 16 0a8 8 0 1 0 -16 0', 'M12 12m-3 0a3 3 0 1 0 6 0a3 3 0 1 0 -6 0'],
    },
    {
      code: 'SUSPENSION',
      label: 'Suspension & Steering',
      detail: 'Shocks, bushings, ball joints & steering play',
      iconPaths: ['M12 3v3M8 6h8l-6 4h6l-6 4h6l-4 4v3'],
    },
    {
      code: 'TIRES_WHEELS',
      label: 'Tires & Wheels',
      detail: 'Tread depth, uneven wear, sidewalls & rim condition',
      iconPaths: ['M12 12m-9 0a9 9 0 1 0 18 0a9 9 0 1 0 -18 0', 'M12 12m-4 0a4 4 0 1 0 8 0a4 4 0 1 0 -8 0'],
    },
    {
      code: 'ELECTRICAL',
      label: 'Electrical & Battery',
      detail: 'Battery health, alternator output, sensors & warning codes',
      iconPaths: ['M13 2L4 14h7l-1 8 9-12h-7l1-8z'],
    },
    {
      code: 'LIGHTING',
      label: 'Lights & Signals',
      detail: 'Headlights, brake lamps, indicators & hazard lighting',
      iconPaths: ['M9 18h6M10 21h4', 'M9 14c-1.5-1.2-2.5-3-2.5-5a5.5 5.5 0 0 1 11 0c0 2-1 3.8-2.5 5'],
    },
    {
      code: 'BODY_CHASSIS',
      label: 'Body, Frame & Rust',
      detail: 'Panel gaps, repaint signs, underbody frame & corrosion',
      iconPaths: ['M12 3l7 3v5c0 4.5-3 8.5-7 10-4-1.5-7-5.5-7-10V6l7-3z'],
    },
    {
      code: 'INTERIOR',
      label: 'Interior & Controls',
      detail: 'Seats, belts, cluster gauges, windows & cabin electronics',
      iconPaths: ['M4 7h16v10H4z', 'M8 17v3M16 17v3M8 11h8'],
    },
    {
      code: 'EXHAUST_EMISSIONS',
      label: 'Exhaust & Emissions',
      detail: 'Exhaust smoke, catalytic system, mufflers & hangers',
      iconPaths: ['M3 14h10l3-4h5', 'M17 6c1.5 0 2 1 3 1'],
    },
    {
      code: 'COOLING_HVAC',
      label: 'Cooling & HVAC',
      detail: 'Radiator, fans, thermostat, cabin A/C & heater output',
      iconPaths: ['M12 3v18M4.2 7.5l15.6 9M19.8 7.5l-15.6 9'],
    },
    {
      code: 'FLUIDS_LEAKS',
      label: 'Fluids & Leaks',
      detail: 'Engine oil, coolant, brake fluid & underbody seepage',
      iconPaths: ['M12 3s6 6.8 6 11a6 6 0 0 1-12 0c0-4.2 6-11 6-11z'],
    },
    {
      code: 'ROAD_TEST',
      label: 'Road Test & Safety',
      detail: 'Acceleration, braking balance, noise, vibration & tracking',
      iconPaths: ['M4 19L9 5M20 19L15 5M12 8v2M12 13v3'],
    },
  ];
}
