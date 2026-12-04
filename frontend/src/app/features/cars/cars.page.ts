import { DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { PublicListingSummary } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { AuthService } from '../../core/services/auth.service';
import { ToastService } from '../../core/services/toast.service';
import { RevealDirective } from '../../shared/directives/reveal.directive';

@Component({
  selector: 'app-cars-page',
  standalone: true,
  imports: [DecimalPipe, ReactiveFormsModule, RouterLink, RevealDirective],
  template: `
    <div class="home">
      <!-- ───────── Hero ───────── -->
      <section class="hero" aria-labelledby="marketplace-title">
        <div class="hero-glow" aria-hidden="true"></div>

        <div class="hero-copy">
          <p class="eyebrow-pill"><span class="live-dot"></span> Trusted car marketplace <i>·</i> Tunisia</p>
          <h1 id="marketplace-title">Find your next car.<span>Know its true condition.</span></h1>
          <p class="hero-sub">
            Browse cars from local sellers, then book a certified mechanic near you to check the car before you pay.
          </p>
        </div>
      </section>

      <!-- ───────── Listings ───────── -->
      <section id="listings-section" class="results-section" aria-labelledby="results-title">
        <div class="section-head" appReveal>
          <div>
            <p class="kicker">The collection</p>
            <h2 id="results-title">Good cars. Clear details.</h2>
            <p class="section-sub">Find the right fit, then get it checked before you commit.</p>
          </div>
          @if (!loading() && !error()) {
            <div class="results-count"><strong>{{ filteredListings().length | number:'1.0-0' }}</strong><span>cars to explore</span></div>
          }
        </div>

        <div class="collection-layout">
          <aside class="filters-panel" aria-label="Search and filter car listings">
            <div class="panel-head">
              <h3>Search &amp; Filter</h3>
              <button class="text-button" type="button" (click)="reset()">Clear all</button>
            </div>

            <div class="search-input-wrap">
              <svg class="search-icon" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" aria-hidden="true">
                <circle cx="11" cy="11" r="7.5"/><path d="m16.5 16.5 4 4"/>
              </svg>
              <input
                type="search"
                [value]="quickQuery()"
                (input)="quickQuery.set($any($event.target).value)"
                placeholder="Try “Toyota in Tunis”"
                aria-label="Search cars by brand, model, or city"
              />
              @if (quickQuery()) {
                <button class="clear-x" type="button" (click)="quickQuery.set('')" aria-label="Clear search">×</button>
              }
            </div>

            <div class="filter-group">
              <span class="filter-label">Fuel</span>
              <div class="fuel-pills" role="group" aria-label="Filter by fuel type">
                @for (fuel of fuelOptions; track fuel.value) {
                  <button
                    type="button"
                    class="pill-chip"
                    [class.active]="selectedFuel() === fuel.value"
                    [attr.aria-pressed]="selectedFuel() === fuel.value"
                    (click)="selectFuel(fuel.value)"
                  >{{ fuel.label }}</button>
                }
              </div>
            </div>

            <form [formGroup]="searchForm" (ngSubmit)="search()" class="vertical-filters">
              <label class="field">Brand
                <input formControlName="make" placeholder="e.g. Toyota">
              </label>
              <label class="field">Model
                <input formControlName="model" placeholder="e.g. Corolla">
              </label>
              <label class="field">City
                <input formControlName="city" placeholder="e.g. Tunis">
              </label>
              <label class="field">Gearbox
                <select formControlName="transmission">
                  <option value="">Any gearbox</option>
                  <option value="Automatic">Automatic</option>
                  <option value="Manual">Manual</option>
                </select>
              </label>
              <label class="field">Max budget (TND)
                <input formControlName="maxPrice" type="number" min="0" placeholder="e.g. 60000">
              </label>
              <label class="field">Max mileage (km)
                <input formControlName="maxMileage" type="number" min="0" placeholder="e.g. 120000">
              </label>
              <button class="primary-button filter-submit" type="submit">Show matching cars <span aria-hidden="true">→</span></button>
            </form>
          </aside>

          <div class="collection-results">
            @if (loading()) {
              <div class="listing-grid" aria-busy="true" aria-label="Finding available cars">
                @for (n of skeletons; track n) {
                  <div class="car-card skeleton-card" aria-hidden="true"><div class="thumb-wrap skeleton"></div><div class="car-body"><div class="sk-line w70"></div><div class="sk-line w40"></div></div></div>
                }
              </div>
            } @else if (error()) {
              <div class="empty-state">
                <p>{{ error() }}</p>
                <button class="primary-button" type="button" (click)="search()">Try again</button>
              </div>
            } @else if (!filteredListings().length) {
              <div class="empty-state">
                <p>No cars match your search right now.</p>
                <button class="secondary-button" type="button" (click)="reset()">Show all cars</button>
              </div>
            } @else {
              <div class="listing-grid">
                @for (item of filteredListings(); track item.id; let i = $index) {
                  <a class="car-card" [routerLink]="['/cars', item.id]" [appReveal]="(i % 3) * 90">
                    <div class="thumb-wrap">
                      @if (item.mainImageUrl) {
                        <img [src]="item.mainImageUrl" [alt]="item.title" loading="lazy" />
                      } @else {
                        <div class="placeholder">Photo coming soon</div>
                      }
                      <span class="year-chip">{{ item.year }} <i>·</i> {{ item.fuelType }}</span>
                      @if (item.accidentFree) {
                        <span class="ok-chip">
                          <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M5 12.5l4.5 4.5L19 7.5"/></svg>
                          Accident-free
                        </span>
                      }
                    </div>
                    <div class="car-body">
                      <h3>{{ item.title }}</h3>
                      <p class="car-location">
                        <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 21s7-6.2 7-11.5A7 7 0 0 0 5 9.5C5 14.8 12 21 12 21z"/><circle cx="12" cy="9.5" r="2.5"/></svg>
                        {{ item.city }}
                      </p>
                      <div class="car-specs">
                        <span><svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" aria-hidden="true"><path d="M4.9 19.1A10 10 0 1 1 19.1 19.1"/><path d="M12 13l4-4"/></svg>{{ item.mileage | number:'1.0-0' }} km</span>
                        <span><svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" aria-hidden="true"><circle cx="12" cy="12" r="3"/><path d="M12 2v3M12 19v3M2 12h3M19 12h3M4.9 4.9l2.1 2.1M17 17l2.1 2.1M4.9 19.1L7 17M17 7l2.1-2.1"/></svg>{{ item.transmission }}</span>
                      </div>
                      <div class="card-footer">
                        <div class="price">{{ item.askingPrice | number:'1.0-0' }} <span>{{ item.currency }}</span></div>
                        <span class="card-cta">Inspect first <span aria-hidden="true">→</span></span>
                      </div>
                    </div>
                  </a>
                }
              </div>
            }
          </div>
        </div>
      </section>

      <!-- ───────── How it works ───────── -->
      <section class="steps-section" aria-labelledby="steps-title">
        <div class="section-head" appReveal>
          <div>
            <p class="kicker">A smarter way to buy</p>
            <h2 id="steps-title">Three steps. No guesswork.</h2>
          </div>
          <a class="hero-link" routerLink="/how-it-works">See the full process <span aria-hidden="true">→</span></a>
        </div>
        <div class="steps">
          <article class="step" appReveal>
            <span class="step-num" aria-hidden="true">01</span>
            <span class="step-icon"><svg viewBox="0 0 24 24" width="26" height="26" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M5 16l1.5-5.5A2 2 0 0 1 8.4 9h7.2a2 2 0 0 1 1.9 1.5L19 16"/><path d="M3 16h18v3a1 1 0 0 1-1 1h-1a1 1 0 0 1-1-1v-1H6v1a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1z"/><circle cx="7.5" cy="13" r=".6"/><circle cx="16.5" cy="13" r=".6"/></svg></span>
            <h3>Pick a car you like</h3>
            <p>Compare photos, price, mileage, and city at a glance.</p>
          </article>
          <article class="step" [appReveal]="120">
            <span class="step-num" aria-hidden="true">02</span>
            <span class="step-icon"><svg viewBox="0 0 24 24" width="26" height="26" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M14.7 6.3a4 4 0 0 0-5.4 5.1L3.5 17.2a1.8 1.8 0 0 0 2.6 2.6l5.8-5.8a4 4 0 0 0 5.1-5.4l-2.5 2.5-2-.5-.5-2z"/></svg></span>
            <h3>Book a local mechanic</h3>
            <p>Choose a verified garage and a time slot in two clicks.</p>
          </article>
          <article class="step" [appReveal]="240">
            <span class="step-num" aria-hidden="true">03</span>
            <span class="step-icon"><svg viewBox="0 0 24 24" width="26" height="26" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 2L4 6v6c0 5 3.4 9.4 8 10.6 4.6-1.2 8-5.6 8-10.6V6l-8-4z"/><path d="M9 12l2 2 4-4"/></svg></span>
            <h3>Buy with peace of mind</h3>
            <p>Get a clear 13-point report and PDF before making an offer.</p>
          </article>
        </div>
      </section>

      <!-- ───────── 13-point spotlight ───────── -->
      <section class="spotlight" aria-labelledby="spot-title" appReveal>
        <div class="spot-copy">
          <p class="kicker light">The 13-point report</p>
          <h2 id="spot-title">Every car, <em>checked like it matters.</em></h2>
          <p>An independent mechanic goes through thirteen areas of the car and writes it up as a clear report you can read in minutes and keep as a PDF. You see what is good, what needs attention, and what to negotiate.</p>
          <a class="btn-light" routerLink="/how-it-works">See how it works <span aria-hidden="true">→</span></a>
        </div>
        <ul class="checks">
          @for (c of checks; track c; let i = $index) {
            <li><span class="tick"><svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M5 12.5l4.5 4.5L19 7.5"/></svg></span>{{ c }}</li>
          }
        </ul>
      </section>

      <!-- ───────── CTA cards ───────── -->
      <section class="cta-grid" aria-label="Get started">
        <article class="cta-card cta-sell" appReveal>
          <p class="kicker light">For sellers</p>
          <h2>Selling your car?</h2>
          <p>List it with photos and full details. Buyers see a car they can verify, and serious offers come faster.</p>
          <button class="btn-light" type="button" (click)="goSell()">Sell your car <span aria-hidden="true">→</span></button>
        </article>
        <article class="cta-card cta-garage" [appReveal]="120">
          <p class="kicker">For buyers</p>
          <h2>Find a garage near you.</h2>
          <p>Browse verified garages, read reviews from real buyers, and book an inspection slot in two clicks.</p>
          <a class="primary-button btn-lg" routerLink="/garages">Browse garages <span aria-hidden="true">→</span></a>
        </article>
      </section>
    </div>
  `,
  styles: [`
    :host { display: block; overflow-x: clip; }
    .home {
      position: relative;
      isolation: isolate;
      display: grid;
      grid-template-columns: minmax(0, 1fr);
      gap: clamp(44px, 5.5vw, 72px);
      width: 100%;
      padding: 0 clamp(16px, 2vw, 28px) clamp(72px, 9vw, 120px);
      color: var(--ink);
    }
    .hero, .steps-section, .spotlight, .cta-grid { width: min(100%, 1320px); margin-inline: auto; }

    /* ── Shared bits ── */
    .live-dot { width: 8px; height: 8px; background: var(--accent); box-shadow: 0 0 0 4px var(--accent-soft); }
    .kicker { margin: 0 0 12px; color: var(--accent); font-size: 14px; font-weight: 600; letter-spacing: .02em; }
    .kicker.light { color: var(--accent-2); }
    .section-head { display: flex; align-items: flex-end; justify-content: space-between; flex-wrap: wrap; gap: 20px 32px; margin-bottom: clamp(28px, 4vw, 48px); }
    .section-head h2 { margin: 0; font-size: clamp(34px, 5vw, 56px); line-height: 1.05; letter-spacing: -0.04em; font-weight: 700; }
    .section-sub { margin: 14px 0 0; max-width: 520px; color: var(--muted); font-size: 19px; line-height: 1.5; }
    .btn-lg { min-height: 52px; padding: 0 28px; font-size: 16px; }
    .btn-light {
      display: inline-flex; align-items: center; gap: 8px; min-height: 52px; padding: 0 28px;
      border: 0; border-radius: 999px; background: #fff; color: #0b1411; font: inherit; font-size: 16px; font-weight: 600;
      cursor: pointer; transition: transform .2s var(--ease), box-shadow .2s var(--ease);
    }
    .btn-light:hover { transform: translateY(-2px); box-shadow: 0 12px 28px rgba(0, 0, 0, .28); }
    .hero-link { display: inline-flex; align-items: center; gap: 6px; color: var(--accent); font-size: 16px; font-weight: 500; }
    .hero-link span { transition: transform .2s var(--ease); }
    .hero-link:hover span { transform: translateX(4px); }

    /* ── Hero ── */
    .hero { position: relative; display: flex; flex-direction: column; align-items: center; min-width: 0; padding-top: clamp(32px, 4.5vw, 56px); }
    .hero-glow {
      position: absolute; z-index: -1; top: -140px; left: 50%; width: 100vw; height: 760px; transform: translateX(-50%); pointer-events: none; filter: blur(24px);
      background:
        radial-gradient(46% 52% at 28% 30%, var(--accent-soft), transparent 72%),
        radial-gradient(40% 46% at 76% 22%, var(--glow-2), transparent 72%);
      -webkit-mask-image: linear-gradient(#000 55%, transparent);
      mask-image: linear-gradient(#000 55%, transparent);
    }
    .hero-copy { display: grid; justify-items: center; text-align: center; }
    .eyebrow-pill {
      display: inline-flex; align-items: center; gap: 10px; margin: 0 0 28px; padding: 8px 16px 8px 14px;
      border-radius: 999px; background: var(--glass); border: 1px solid var(--line); box-shadow: var(--shadow-sm);
      backdrop-filter: blur(16px); -webkit-backdrop-filter: blur(16px);
      color: var(--ink); font-size: 14px; font-weight: 500;
    }
    .eyebrow-pill i { opacity: .4; font-style: normal; }
    .hero h1 {
      margin: 0; font-size: clamp(42px, 7.6vw, 88px); line-height: 1.01; letter-spacing: -0.045em; font-weight: 700; text-wrap: balance;
    }
    .hero h1 span {
      display: block; padding-bottom: .1em; margin-top: .04em;
      background: linear-gradient(95deg, var(--accent) 10%, var(--accent-2) 90%);
      -webkit-background-clip: text; background-clip: text; -webkit-text-fill-color: transparent; color: transparent;
    }
    .hero-sub { max-width: 600px; margin: 20px 0 0; color: var(--muted); font-size: clamp(17px, 2vw, 20px); line-height: 1.5; text-wrap: pretty; }

    /* ── Vertical search & filter panel + collection layout ── */
    .collection-layout { display: grid; grid-template-columns: 270px minmax(0, 1fr); gap: 24px; align-items: start; }
    .collection-results { min-width: 0; }
    .filters-panel {
      position: sticky; top: 84px; display: grid; gap: 18px; padding: 20px;
      border-radius: var(--radius-xl); background: var(--surface); box-shadow: var(--shadow-sm), 0 0 0 1px var(--line);
    }
    .panel-head { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
    .panel-head h3 { margin: 0; font-size: 17px; font-weight: 650; letter-spacing: -0.02em; }
    .search-input-wrap { position: relative; display: flex; align-items: center; }
    .search-icon { position: absolute; left: 14px; color: var(--muted); pointer-events: none; }
    .search-input-wrap input {
      width: 100%; height: 44px; padding: 0 36px 0 40px; border: 0; border-radius: 12px; outline: none;
      background: var(--paper); color: var(--ink); font: inherit; font-size: 14px; transition: box-shadow .2s var(--ease), background .2s;
    }
    .search-input-wrap input::placeholder { color: var(--muted); }
    .search-input-wrap input:focus { background: var(--surface); box-shadow: 0 0 0 2px var(--accent), 0 0 0 5px var(--accent-soft); }
    .clear-x { position: absolute; right: 10px; width: 24px; height: 24px; border: 0; border-radius: 50%; background: var(--surface-subtle); color: var(--ink); font-size: 16px; line-height: 1; cursor: pointer; }
    .filter-group { display: grid; gap: 8px; }
    .filter-label { color: var(--muted); font-size: 12px; font-weight: 600; letter-spacing: .06em; text-transform: uppercase; }
    .fuel-pills { display: flex; flex-wrap: wrap; gap: 6px; }
    .pill-chip {
      height: 32px; padding: 0 12px; border: 0; border-radius: 999px; background: var(--paper); color: var(--ink);
      font: inherit; font-size: 13px; font-weight: 500; cursor: pointer; transition: background .2s var(--ease), color .2s, transform .2s var(--ease);
    }
    .pill-chip:hover { background: var(--surface-subtle); }
    .pill-chip:active { transform: scale(.96); }
    .pill-chip.active { background: var(--accent); color: var(--accent-foreground); }
    .vertical-filters { display: grid; gap: 12px; padding-top: 14px; border-top: 1px solid var(--line); }
    .filter-submit { width: 100%; margin-top: 4px; }

    .skeleton {
      background: linear-gradient(100deg, var(--surface-subtle) 30%, var(--surface) 50%, var(--surface-subtle) 70%) 0 0 / 200% 100%;
      animation: shimmer 1.6s linear infinite;
    }

    /* ── Steps ── */
    .steps { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 20px; }
    .step {
      position: relative; overflow: hidden; padding: 36px 32px 40px; border-radius: var(--radius-xl); background: var(--surface);
      box-shadow: var(--shadow-sm); transition: transform .35s var(--ease), box-shadow .35s var(--ease);
    }
    .step:hover { transform: translateY(-6px); box-shadow: var(--shadow-md); }
    .step-num { position: absolute; top: 14px; right: 24px; color: var(--ink); opacity: .06; font-size: 112px; font-weight: 800; letter-spacing: -0.06em; line-height: 1; pointer-events: none; }
    .step-icon { display: grid; place-items: center; width: 56px; height: 56px; margin-bottom: 56px; border-radius: 18px; background: var(--accent-soft); color: var(--accent); }
    .step h3 { margin: 0 0 10px; font-size: 24px; letter-spacing: -0.03em; font-weight: 650; }
    .step p { margin: 0; color: var(--muted); font-size: 17px; line-height: 1.5; }

    /* ── Listings ── */
    .results-count { display: grid; gap: 2px; padding-left: 24px; border-left: 1px solid var(--line-strong); }
    .results-count strong { font-size: 36px; font-weight: 700; letter-spacing: -0.04em; line-height: 1; }
    .results-count span { color: var(--muted); font-size: 14px; }
    .listing-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 22px; }
    .car-card {
      display: flex; flex-direction: column; overflow: hidden; border-radius: var(--radius-xl); background: var(--surface);
      box-shadow: var(--shadow-sm); transition: transform .4s var(--ease), box-shadow .4s var(--ease);
    }
    .car-card:hover { transform: translateY(-8px); box-shadow: var(--shadow-lg); }
    .thumb-wrap { position: relative; aspect-ratio: 4 / 3; overflow: hidden; background: var(--surface-subtle); }
    .thumb-wrap img { width: 100%; height: 100%; object-fit: cover; transition: transform .9s var(--ease); }
    .car-card:hover .thumb-wrap img { transform: scale(1.06); }
    .placeholder { display: grid; place-items: center; height: 100%; color: var(--muted); font-size: 15px; }
    .year-chip, .ok-chip {
      position: absolute; display: inline-flex; align-items: center; gap: 6px; padding: 7px 12px; border-radius: 999px;
      background: var(--glass); color: var(--ink); border: 1px solid var(--glass-line); font-size: 13px; font-weight: 600;
      backdrop-filter: blur(16px) saturate(180%); -webkit-backdrop-filter: blur(16px) saturate(180%);
    }
    .year-chip { top: 14px; left: 14px; }
    .year-chip i { opacity: .45; font-style: normal; }
    .ok-chip { bottom: 14px; left: 14px; color: var(--success); }
    .car-body { display: flex; flex: 1; flex-direction: column; gap: 6px; padding: 22px 24px 24px; }
    .car-body h3 { margin: 0; font-size: 21px; font-weight: 650; letter-spacing: -0.028em; line-height: 1.2; }
    .car-location { display: inline-flex; align-items: center; gap: 6px; margin: 0; color: var(--muted); font-size: 15px; }
    .car-specs { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 10px; }
    .car-specs span { display: inline-flex; align-items: center; gap: 7px; padding: 7px 12px; border-radius: 999px; background: var(--paper); color: var(--ink); font-size: 14px; font-weight: 500; }
    .car-specs svg { color: var(--muted); }
    .card-footer { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-top: auto; padding-top: 22px; }
    .price { font-size: 26px; font-weight: 700; letter-spacing: -0.035em; }
    .price span { color: var(--muted); font-size: 14px; font-weight: 600; letter-spacing: 0; }
    .card-cta { display: inline-flex; align-items: center; gap: 6px; color: var(--accent); font-size: 15px; font-weight: 600; }
    .card-cta span { transition: transform .25s var(--ease); }
    .car-card:hover .card-cta span { transform: translateX(4px); }
    .skeleton-card { box-shadow: var(--shadow-sm); }
    .skeleton-card:hover { transform: none; box-shadow: var(--shadow-sm); }
    .sk-line { height: 16px; margin: 6px 0; border-radius: 8px; background: var(--surface-subtle); }
    .sk-line.w70 { width: 70%; } .sk-line.w40 { width: 40%; }

    /* ── 13-point spotlight ── */
    .spotlight {
      display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1.05fr); gap: clamp(32px, 5vw, 72px); align-items: center;
      padding: clamp(32px, 6vw, 80px); border-radius: clamp(28px, 4vw, 44px); color: #f5f5f7;
      background:
        radial-gradient(70% 100% at 0% 0%, rgba(63, 182, 139, .30), transparent 60%),
        radial-gradient(60% 80% at 100% 100%, rgba(63, 130, 182, .16), transparent 60%),
        linear-gradient(160deg, #0f1c17, #040706);
      border: 1px solid rgba(255, 255, 255, .06); box-shadow: var(--shadow-lg);
    }
    .spot-copy h2 { margin: 0 0 20px; font-size: clamp(34px, 4.6vw, 56px); line-height: 1.04; letter-spacing: -0.04em; font-weight: 700; text-wrap: balance; }
    .spot-copy h2 em { font-style: normal; background: linear-gradient(95deg, #7ae0b6, #c8f5df); -webkit-background-clip: text; background-clip: text; -webkit-text-fill-color: transparent; color: transparent; }
    .spot-copy p { margin: 0 0 32px; max-width: 480px; color: rgba(245, 245, 247, .72); font-size: 18px; line-height: 1.6; }
    .checks { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; margin: 0; padding: 0; list-style: none; }
    .checks li {
      display: flex; align-items: center; gap: 12px; padding: 14px 16px; border-radius: 16px; font-size: 15px; font-weight: 500;
      background: rgba(255, 255, 255, .06); border: 1px solid rgba(255, 255, 255, .08); transition: background .25s var(--ease), transform .25s var(--ease);
    }
    .checks li:hover { background: rgba(255, 255, 255, .11); transform: translateX(3px); }
    .checks li:last-child { grid-column: 1 / -1; background: rgba(63, 182, 139, .16); border-color: rgba(122, 224, 182, .3); }
    .tick { display: grid; flex: none; place-items: center; width: 24px; height: 24px; border-radius: 50%; background: #7ae0b6; color: #06241a; }

    /* ── CTA cards ── */
    .cta-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 24px; }
    .cta-card { display: flex; flex-direction: column; align-items: flex-start; min-height: 360px; padding: clamp(28px, 4vw, 52px); border-radius: clamp(28px, 3.4vw, 40px); }
    .cta-card h2 { margin: 0 0 14px; font-size: clamp(30px, 3.6vw, 44px); line-height: 1.06; letter-spacing: -0.04em; font-weight: 700; }
    .cta-card p:not(.kicker) { max-width: 420px; margin: 0 0 auto; padding-bottom: 36px; font-size: 18px; line-height: 1.55; }
    .cta-sell { color: #fff; background: radial-gradient(90% 90% at 100% 0%, #2fae83 0%, transparent 60%), linear-gradient(150deg, #176e50, #0a3b2a); }
    .cta-sell p:not(.kicker) { color: rgba(255, 255, 255, .82); }
    .cta-sell .kicker { color: rgba(255, 255, 255, .78); }
    .cta-garage { background: var(--surface); box-shadow: var(--shadow-sm), 0 0 0 1px var(--line); }
    .cta-garage p:not(.kicker) { color: var(--muted); }

    /* ── Responsive ── */
    @media (max-width: 1180px) {
      .listing-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
    }
    @media (max-width: 1040px) {
      .collection-layout { grid-template-columns: 1fr; }
      .filters-panel { position: static; }
      .spotlight { grid-template-columns: 1fr; }
      .steps { grid-template-columns: 1fr; }
      .step-icon { margin-bottom: 28px; }
    }
    @media (max-width: 760px) {
      .cta-grid { grid-template-columns: 1fr; }
      .cta-card { min-height: 300px; }
      .listing-grid { grid-template-columns: 1fr; gap: 20px; }
      .checks { grid-template-columns: 1fr; }
      .results-count { padding-left: 0; border-left: 0; }
    }
  `],
})
export class CarsPage implements OnInit {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly toast = inject(ToastService);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);

  readonly loading = signal(true);
  readonly error = signal('');
  readonly listings = signal<PublicListingSummary[]>([]);
  readonly quickQuery = signal('');
  readonly selectedFuel = signal('');
  readonly skeletons = [1, 2, 3, 4, 5, 6];

  /** The 13 report categories (mirrors the backend InspectionCategory labels). */
  readonly checks = [
    'Engine & Drivetrain', 'Transmission & Clutch', 'Braking System', 'Suspension & Steering',
    'Tires & Wheels', 'Electrical & Battery', 'Lights & Signals', 'Body, Frame & Rust',
    'Interior & Controls', 'Exhaust & Emissions', 'Cooling & HVAC', 'Fluids & Leaks', 'Road Test & Safety',
  ];

  readonly fuelOptions = [
    { label: 'All fuels', value: '' },
    { label: 'Petrol', value: 'Petrol' },
    { label: 'Diesel', value: 'Diesel' },
    { label: 'Hybrid', value: 'Hybrid' },
    { label: 'Electric', value: 'Electric' },
  ];

  readonly filteredListings = computed(() => {
    const q = this.quickQuery().trim().toLowerCase();
    const fuel = this.selectedFuel().toLowerCase();
    return this.listings().filter((item) => {
      if (fuel && item.fuelType.toLowerCase() !== fuel) {
        return false;
      }
      if (!q) return true;
      const haystack = `${item.title} ${item.make} ${item.model} ${item.city} ${item.fuelType} ${item.transmission} ${item.year}`.toLowerCase();
      return haystack.includes(q);
    });
  });

  readonly searchForm = this.fb.nonNullable.group({
    make: [''],
    model: [''],
    city: [''],
    transmission: [''],
    maxPrice: [''],
    maxMileage: [''],
  });

  ngOnInit(): void {
    this.search();
  }

  selectFuel(fuel: string): void {
    this.selectedFuel.set(fuel);
  }

  search(): void {
    this.loading.set(true);
    this.error.set('');
    this.api.getPublicListings({
      ...this.searchForm.getRawValue(),
      fuelType: this.selectedFuel(),
    }).subscribe({
      next: (page) => {
        this.listings.set(page.content ?? []);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Could not load cars right now. Please try again in a moment.');
        this.loading.set(false);
      },
    });
  }

  reset(): void {
    this.quickQuery.set('');
    this.selectedFuel.set('');
    this.searchForm.reset();
    this.search();
  }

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
