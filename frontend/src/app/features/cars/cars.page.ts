import { DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { PublicListingSummary } from '../../core/models/api.models';
import { ApiService } from '../../core/services/api.service';
import { AuthService } from '../../core/services/auth.service';
import { ToastService } from '../../core/services/toast.service';
import { LoadingComponent } from '../../shared/components/loading/loading.component';

@Component({
  selector: 'app-cars-page',
  standalone: true,
  imports: [DecimalPipe, ReactiveFormsModule, RouterLink, LoadingComponent],
  template: `
    <div class="page-container marketplace">
      <section class="hero" aria-labelledby="marketplace-title">
        <div class="hero-copy">
          <p class="hero-kicker"><span></span> Trusted car marketplace <i>·</i> Tunisia</p>
          <h1 id="marketplace-title">Find your next car.<span>Know its true condition.</span></h1>
          <p class="hero-sub">
            Browse cars from local sellers, then book a certified mechanic near you to check the car before you pay.
          </p>
          <div class="hero-actions">
            <a class="primary-button" href="#listings-section">Browse cars <span aria-hidden="true">↗</span></a>
            <button class="hero-secondary" type="button" (click)="goSell()">Sell your car</button>
            <a class="hero-text-link" routerLink="/how-it-works">How inspections work <span aria-hidden="true">→</span></a>
          </div>
        </div>

        <section class="search-section" aria-label="Search car listings">
          <div class="search-bar">
            <div class="search-input-wrap">
              <svg class="search-icon" viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" aria-hidden="true">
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

            <button class="secondary-button filter-toggle" type="button" (click)="showMoreFilters.set(!showMoreFilters())" [attr.aria-expanded]="showMoreFilters()">
              <svg viewBox="0 0 20 20" width="17" height="17" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" aria-hidden="true">
                <path d="M3 5h14M5.5 10h9M8 15h4"/>
              </svg>
              {{ showMoreFilters() ? 'Hide filters' : 'All filters' }}
            </button>
          </div>

          <div class="search-bottom">
            <span class="filter-label">Fuel</span>
            <div class="fuel-pills" role="group" aria-label="Filter by fuel type">
              @for (fuel of fuelOptions; track fuel.value) {
                <button
                  type="button"
                  class="pill-chip"
                  [class.active]="selectedFuel() === fuel.value"
                  [attr.aria-pressed]="selectedFuel() === fuel.value"
                  (click)="selectFuel(fuel.value)"
                >
                  {{ fuel.label }}
                </button>
              }
            </div>
            <span class="search-hint">Independent inspections. Better decisions.</span>
          </div>

          @if (showMoreFilters()) {
            <form [formGroup]="searchForm" (ngSubmit)="search()" class="advanced-filters">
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
              <div class="filter-actions full-width">
                <button class="text-button" type="button" (click)="reset()">Clear all</button>
                <button class="primary-button" type="submit">Show matching cars <span aria-hidden="true">→</span></button>
              </div>
            </form>
          }
        </section>
      </section>

      <section class="confidence-strip" aria-label="How AutoInspect helps you">
        <div class="confidence-intro">
          <span class="confidence-label">A smarter way to buy</span>
          <span>Three steps. No guesswork.</span>
        </div>
        <div class="confidence-step">
          <span class="step-index">01</span>
          <div><strong>Pick a car you like</strong><p>Compare photos, price, mileage, and city at a glance.</p></div>
        </div>
        <div class="confidence-step">
          <span class="step-index">02</span>
          <div><strong>Book a local mechanic</strong><p>Choose a verified garage and a time slot in two clicks.</p></div>
        </div>
        <div class="confidence-step">
          <span class="step-index">03</span>
          <div><strong>Buy with peace of mind</strong><p>Get a clear 13-point report and PDF before making an offer.</p></div>
        </div>
      </section>

      <section id="listings-section" class="results-section" aria-labelledby="results-title">
        <div class="results-heading">
          <div>
            <p class="results-kicker">The collection</p>
            <h2 id="results-title">Good cars. Clear details.</h2>
            <p class="results-description">Find the right fit, then get it checked before you commit.</p>
          </div>
          @if (!loading() && !error()) {
            <div class="results-count"><strong>{{ filteredListings().length | number:'1.0-0' }}</strong><span>cars to explore</span></div>
          }
        </div>

        @if (loading()) {
          <app-loading label="Finding available cars…" />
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
            @for (item of filteredListings(); track item.id) {
              <a class="car-card" [routerLink]="['/cars', item.id]">
                <div class="thumb-wrap">
                  @if (item.mainImageUrl) {
                    <img [src]="item.mainImageUrl" [alt]="item.title" loading="lazy" />
                  } @else {
                    <div class="placeholder">Photo coming soon</div>
                  }
                  <span class="year-chip">{{ item.year }} <i>·</i> {{ item.fuelType }}</span>
                  <span class="image-action" aria-hidden="true">↗</span>
                </div>
                <div class="car-body">
                  <div class="car-top">
                    <div class="car-title-group">
                      <h3>{{ item.title }}</h3>
                      <span class="car-location">{{ item.city }}</span>
                    </div>
                    <div class="price">{{ item.askingPrice | number:'1.0-0' }} <span>{{ item.currency }}</span></div>
                  </div>
                  <div class="car-specs">
                    <span>{{ item.mileage | number:'1.0-0' }} km</span>
                    <span>{{ item.transmission }}</span>
                  </div>
                  <div class="card-footer"><span>View vehicle</span><span aria-hidden="true">↗</span></div>
                </div>
              </a>
            }
          </div>
        }
      </section>
    </div>
  `,
  styles: [`
    .marketplace {
      --forest: var(--accent);
      --forest-deep: var(--ink);
      --forest-line: var(--line);
      width: min(100%, 1500px);
      max-width: 1500px;
      display: grid;
      gap: clamp(36px, 4vw, 56px);
      padding: 24px clamp(20px, 4.5vw, 68px) 80px;
      color: var(--ink);
    }
    .hero {
      display: grid;
      grid-template-columns: 1fr 1fr;
      grid-template-rows: minmax(360px, 1fr) auto;
      min-height: 510px;
      overflow: hidden;
      border-radius: 4px;
      background: var(--brand-green);
      color: #fff;
    }
    .hero-copy {
      grid-area: 1 / 1;
      display: flex;
      flex-direction: column;
      align-items: flex-start;
      justify-content: center;
      padding: 48px clamp(28px, 4vw, 58px);
    }
    .hero-kicker, .results-kicker {
      display: flex;
      align-items: center;
      gap: 9px;
      margin: 0 0 26px;
      color: rgba(255,255,255,.82);
      font-size: 10px;
      font-weight: 650;
      letter-spacing: .14em;
      text-transform: uppercase;
    }
    .hero-kicker span { width: 7px; height: 7px; border-radius: 50%; background: #fff; }
    .hero-kicker i { opacity: .55; font-style: normal; }
    .hero h1 {
      max-width: 620px;
      margin: 0;
      color: #fff;
      font-family: Georgia, "Times New Roman", serif;
      font-size: clamp(43px, 4.5vw, 66px);
      font-weight: 400;
      letter-spacing: -.055em;
      line-height: .98;
    }
    .hero h1 span {
      display: block;
      margin-top: 16px;
      font-family: var(--font-ui);
      font-size: clamp(21px, 2vw, 28px);
      font-weight: 400;
      letter-spacing: -.025em;
      line-height: 1.25;
    }
    .hero-sub { max-width: 430px; margin: 23px 0 0; color: rgba(255,255,255,.8); font-size: 14px; line-height: 1.7; }
    .hero-actions { display: flex; align-items: center; flex-wrap: wrap; gap: 12px 18px; margin-top: 29px; }
    .hero .primary-button {
      min-height: 48px;
      padding: 0 20px;
      border: 1px solid var(--surface);
      border-radius: 4px;
      background: var(--surface);
      box-shadow: none;
      color: var(--ink);
      font-size: 13px;
      font-weight: 650;
    }
    .hero .primary-button:hover { background: var(--surface-subtle); }
    .hero .primary-button span { margin-left: 7px; }
    .hero-secondary {
      min-height: 46px;
      padding: 0 16px;
      border: 1px solid rgba(255,255,255,.65);
      border-radius: 4px;
      background: transparent;
      color: #fff;
      font: inherit;
      font-size: 13px;
      cursor: pointer;
      transition: background .18s ease, color .18s ease;
    }
    .hero-secondary:hover { background: var(--surface); color: var(--ink); }
    .hero-text-link { display: inline-flex; align-items: center; gap: 7px; color: #fff; font-size: 12px; }
    .hero-text-link span { transition: transform .18s ease; }
    .hero-text-link:hover span { transform: translateX(3px); }

    .search-section {
      grid-column: 1 / -1;
      grid-row: 2;
      margin: 0 16px 16px;
      padding: 16px 20px 12px;
      border: 1px solid var(--line-strong);
      background: var(--surface);
      color: var(--ink);
    }
    .search-bar { display: flex; align-items: center; gap: 10px; }
    .search-input-wrap { position: relative; display: flex; flex: 1; align-items: center; min-width: 0; margin: 0; }
    .search-icon { position: absolute; left: 13px; color: var(--forest); pointer-events: none; }
    .search-input-wrap input {
      width: 100%;
      height: 44px;
      padding: 0 40px;
      border: 1px solid var(--forest-line);
      border-radius: 3px;
      outline: none;
      background: var(--surface);
      color: var(--ink);
      font: inherit;
      font-size: 13px;
      transition: border-color .18s ease, box-shadow .18s ease;
    }
    .search-input-wrap input::placeholder { color: var(--muted); opacity: .85; }
    .search-input-wrap input:focus { border-color: var(--accent); box-shadow: 0 0 0 3px var(--accent-soft); }
    .clear-x {
      position: absolute;
      right: 8px;
      display: grid;
      width: 28px;
      height: 28px;
      place-items: center;
      border: 0;
      background: var(--surface);
      color: var(--accent);
      font-size: 20px;
      cursor: pointer;
    }
    .filter-toggle { min-height: 44px; padding: 0 14px; border-radius: 3px; border-color: var(--forest-line); color: var(--accent); }
    .search-bottom { display: flex; align-items: center; gap: 10px; padding-top: 11px; border-top: 1px solid var(--forest-line); margin-top: 11px; }
    .filter-label { color: var(--accent); font-size: 9px; font-weight: 700; letter-spacing: .12em; text-transform: uppercase; }
    .fuel-pills { display: flex; align-items: center; flex-wrap: wrap; gap: 6px; }
    .pill-chip {
      min-height: 28px;
      padding: 0 11px;
      border: 1px solid var(--forest-line);
      border-radius: 3px;
      background: var(--surface);
      color: var(--accent);
      font: inherit;
      font-size: 11px;
      cursor: pointer;
      transition: background .18s ease, color .18s ease;
    }
    .pill-chip:hover, .pill-chip.active { border-color: var(--brand-green); background: var(--brand-green); color: #fff; }
    .search-hint { margin-left: auto; color: var(--muted); font-size: 10px; }
    .advanced-filters { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 12px; margin-top: 14px; padding-top: 14px; border-top: 1px solid var(--forest-line); }
    .advanced-filters label.field { color: var(--ink); }
    .advanced-filters label.field input, .advanced-filters label.field select { border-color: var(--forest-line); border-radius: 3px; }
    .filter-actions { display: flex; align-items: center; justify-content: flex-end; gap: 12px; }
    .filter-actions .text-button { color: var(--accent); }
    .filter-actions .primary-button { min-height: 40px; border-radius: 3px; background: var(--brand-green); box-shadow: none; color: #fff; }

    .confidence-strip { display: grid; grid-template-columns: 1.05fr repeat(3, 1fr); gap: 22px; padding: 0 4px; }
    .confidence-intro { display: grid; align-content: start; gap: 5px; color: var(--ink); font-size: 14px; font-weight: 600; }
    .confidence-label { color: var(--accent); font-size: 9px; font-weight: 700; letter-spacing: .13em; text-transform: uppercase; }
    .confidence-step { display: flex; gap: 12px; padding-left: 18px; border-left: 1px solid var(--forest-line); }
    .step-index { color: var(--accent); font-size: 10px; font-weight: 700; }
    .confidence-step strong { display: block; margin: 0 0 4px; color: var(--ink); font-size: 12px; font-weight: 650; }
    .confidence-step p { max-width: 210px; margin: 0; color: var(--muted); font-size: 11px; line-height: 1.5; }

    .results-section { display: grid; gap: 22px; scroll-margin-top: 96px; }
    .results-heading { display: flex; align-items: end; justify-content: space-between; gap: 20px; }
    .results-kicker { margin: 0 0 8px; color: var(--accent); font-size: 9px; }
    .results-heading h2 { margin: 0; color: var(--ink); font-family: Georgia, "Times New Roman", serif; font-size: clamp(30px, 3.2vw, 42px); font-weight: 400; letter-spacing: -.04em; line-height: 1.08; }
    .results-description { margin: 8px 0 0; color: var(--muted); font-size: 13px; }
    .results-count { display: grid; gap: 1px; min-width: 100px; padding-left: 15px; border-left: 1px solid var(--forest-line); color: var(--muted); font-size: 10px; }
    .results-count strong { color: var(--ink); font-size: 23px; font-weight: 500; letter-spacing: -.04em; }
    .listing-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 18px; }
    .car-card { display: flex; min-width: 0; flex-direction: column; overflow: hidden; border: 1px solid var(--forest-line); background: var(--surface); color: var(--ink); transition: border-color .18s ease, transform .18s ease; }
    .car-card:hover { transform: translateY(-2px); border-color: var(--accent); }
    .thumb-wrap { position: relative; aspect-ratio: 1.48; overflow: hidden; background: var(--surface); }
    .thumb-wrap img { display: block; width: 100%; height: 100%; object-fit: cover; transition: transform .35s ease; }
    .car-card:hover .thumb-wrap img { transform: scale(1.025); }
    .placeholder { display: grid; width: 100%; height: 100%; place-items: center; color: var(--muted); font-size: 12px; }
    .year-chip { position: absolute; top: 12px; left: 12px; padding: 6px 9px; background: var(--brand-green); color: #fff; font-size: 9px; font-weight: 650; letter-spacing: .04em; }
    .year-chip i { margin: 0 2px; color: #fff; font-style: normal; }
    .image-action { position: absolute; right: 12px; bottom: 12px; display: grid; width: 32px; height: 32px; place-items: center; background: var(--surface); color: var(--accent); }
    .car-body { display: grid; gap: 11px; padding: 15px 16px 13px; }
    .car-top { display: flex; align-items: flex-start; justify-content: space-between; gap: 10px; }
    .car-title-group { min-width: 0; }
    .car-body h3 { overflow: hidden; margin: 0; color: var(--ink); font-size: 14px; font-weight: 650; letter-spacing: -.01em; line-height: 1.4; text-overflow: ellipsis; }
    .car-location { display: block; margin-top: 4px; color: var(--muted); font-size: 11px; }
    .price { flex: 0 0 auto; color: var(--ink); font-size: 15px; font-weight: 650; white-space: nowrap; }
    .price span { color: var(--muted); font-size: 9px; font-weight: 500; }
    .car-specs { display: flex; flex-wrap: wrap; gap: 7px; color: var(--muted); font-size: 10px; }
    .car-specs span + span::before { content: "/"; margin-right: 7px; }
    .card-footer { display: flex; align-items: center; justify-content: space-between; padding-top: 9px; border-top: 1px solid var(--forest-line); color: var(--accent); font-size: 10px; font-weight: 650; }
    .card-footer span:last-child { color: var(--accent); font-size: 14px; transition: transform .18s ease; }
    .car-card:hover .card-footer span:last-child { transform: translate(2px,-2px); }
    .empty-state { padding: 42px 22px; border-color: var(--forest-line); background: var(--surface); color: var(--muted); }
    .empty-state p { margin-bottom: 14px; }

    .marketplace {
      max-width: 1200px;
      gap: clamp(96px, 9vw, 120px);
      padding: 48px 24px 96px;
    }
    .hero {
      grid-template-columns: minmax(0, 1fr);
      grid-template-rows: auto auto;
      min-height: 0;
      overflow: visible;
      border-radius: 0;
      background: transparent;
      color: var(--ink);
    }
    .hero-copy {
      grid-area: 1 / 1;
      align-items: center;
      padding: 32px 24px 40px;
      text-align: center;
    }
    .hero-kicker, .results-kicker {
      justify-content: center;
      margin-bottom: 20px;
      color: var(--accent);
      font-size: 13px;
      letter-spacing: .08em;
    }
    .hero-kicker span { background: var(--accent); }
    .hero-kicker i { opacity: 1; }
    .hero h1 {
      max-width: 900px;
      color: var(--ink);
      font-family: var(--font-ui);
      font-size: clamp(48px, 6vw, 72px);
      font-weight: 700;
      letter-spacing: -.03em;
      line-height: 1.05;
    }
    .hero h1 span {
      margin-top: 0;
      color: var(--ink);
      font: inherit;
      letter-spacing: inherit;
      line-height: inherit;
    }
    .hero-sub {
      max-width: 640px;
      margin-top: 20px;
      color: var(--muted);
      font-size: 17px;
      line-height: 1.55;
    }
    .hero-actions { justify-content: center; margin-top: 24px; }
    .hero .primary-button {
      min-height: 48px;
      border: 0;
      border-radius: 999px;
      background: var(--accent);
      box-shadow: var(--shadow-sm);
      color: var(--accent-foreground);
      font-size: 15px;
    }
    .hero .primary-button:hover { background: var(--accent-hover); }
    .hero-secondary {
      min-height: 48px;
      padding: 0 20px;
      border: 0;
      border-radius: 999px;
      background: var(--surface);
      box-shadow: var(--shadow-sm);
      color: var(--ink);
      font-size: 15px;
    }
    .hero-secondary:hover { background: var(--surface-subtle); color: var(--ink); }
    .hero-text-link { color: var(--accent); font-size: 14px; }
    .search-section {
      grid-area: 2 / 1;
      z-index: 1;
      width: min(900px, calc(100% - 32px));
      margin: 0 auto;
      padding: 20px 24px 16px;
      border: 0;
      border-radius: 20px;
      background: var(--surface);
      box-shadow: var(--shadow-lg);
    }
    .search-bar { gap: 12px; }
    .search-input-wrap input {
      height: 52px;
      border: 0;
      border-radius: 999px;
      background: var(--surface-subtle);
      font-size: 15px;
    }
    .search-icon { left: 17px; }
    .search-input-wrap input::placeholder { opacity: 1; }
    .filter-toggle {
      min-height: 48px;
      padding: 0 18px;
      border: 0;
      border-radius: 999px;
      background: var(--surface-subtle);
      color: var(--ink);
      font-size: 14px;
    }
    .filter-toggle:hover:not(:disabled) { background: var(--line-strong); }
    .search-bottom {
      gap: 12px;
      padding-top: 16px;
      margin-top: 16px;
      border-color: var(--line);
    }
    .filter-label { color: var(--muted); font-size: 13px; }
    .fuel-pills { gap: 8px; }
    .pill-chip {
      min-height: 36px;
      padding: 0 16px;
      border: 0;
      border-radius: 999px;
      background: var(--surface-subtle);
      color: var(--ink);
      font-size: 13px;
    }
    .pill-chip:hover, .pill-chip.active {
      border-color: var(--accent);
      background: var(--accent);
      color: var(--accent-foreground);
    }
    .search-hint { color: var(--muted); font-size: 13px; }
    .advanced-filters { gap: 16px; }
    .advanced-filters label.field input, .advanced-filters label.field select { border-radius: 12px; }
    .filter-actions .primary-button {
      min-height: 44px;
      border-radius: 999px;
      background: var(--accent);
      color: var(--accent-foreground);
    }
    .confidence-strip { grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 20px; }
    .confidence-intro {
      grid-column: 1 / -1;
      display: flex;
      align-items: baseline;
      gap: 12px;
      color: var(--ink);
      font-size: 17px;
    }
    .confidence-label { color: var(--accent); font-size: 13px; }
    .confidence-step {
      gap: 16px;
      min-height: 150px;
      padding: 24px;
      border: 0;
      border-radius: 20px;
      background: var(--surface);
      box-shadow: var(--shadow-sm);
    }
    .step-index { color: var(--accent); font-size: 32px; font-weight: 700; line-height: 1; }
    .confidence-step strong { font-size: 17px; }
    .confidence-step p { max-width: none; color: var(--muted); font-size: 15px; }
    .results-section { gap: 28px; scroll-margin-top: 80px; }
    .results-heading h2 {
      color: var(--ink);
      font-family: var(--font-ui);
      font-size: clamp(34px, 4vw, 48px);
      font-weight: 700;
      letter-spacing: -.03em;
    }
    .results-kicker { justify-content: flex-start; margin-bottom: 8px; }
    .results-description { color: var(--muted); font-size: 15px; }
    .results-count { font-size: 13px; }
    .listing-grid { gap: 24px; }
    .car-card {
      border: 0;
      border-radius: 20px;
      background: var(--surface);
      box-shadow: var(--shadow-sm);
      transition: transform .25s ease-out, box-shadow .25s ease-out;
    }
    .car-card:hover {
      transform: translateY(-4px);
      border-color: transparent;
      box-shadow: var(--shadow-lg);
    }
    .thumb-wrap { aspect-ratio: 16 / 10; background: var(--surface-subtle); }
    .year-chip {
      padding: 7px 12px;
      border-radius: 999px;
      background: rgba(0, 0, 0, .76);
      font-size: 13px;
    }
    .image-action {
      display: grid;
      width: 40px;
      height: 40px;
      border-radius: 50%;
      opacity: 1;
    }
    .car-body { gap: 12px; padding: 20px; }
    .car-body h3 { font-size: 17px; }
    .car-location, .price span, .car-specs, .card-footer { font-size: 13px; }
    .price { font-size: 18px; }
    .card-footer { padding-top: 12px; }
    .empty-state { border: 0; border-radius: 20px; box-shadow: var(--shadow-sm); }

    @media (max-width: 980px) {
      .marketplace { gap: 80px; }
      .listing-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
      .confidence-step { min-height: 0; }
    }
    @media (max-width: 640px) {
      .marketplace { gap: 64px; padding: 24px 16px 64px; }
      .hero-copy { padding: 24px 8px 32px; }
      .hero h1 { font-size: clamp(42px, 10vw, 56px); }
      .hero-sub { font-size: 16px; }
      .search-section { width: calc(100% - 16px); margin-top: 0; padding: 16px; }
      .search-bar { gap: 8px; }
      .search-input-wrap input { height: 48px; font-size: 14px; }
      .filter-toggle { min-height: 44px; padding: 0 12px; font-size: 13px; }
      .search-bottom { gap: 8px; }
      .filter-label, .search-hint { display: none; }
      .fuel-pills { width: 100%; flex-wrap: nowrap; gap: 6px; overflow-x: auto; padding-bottom: 2px; scrollbar-width: none; }
      .fuel-pills::-webkit-scrollbar { display: none; }
      .pill-chip { min-height: 34px; padding: 0 12px; white-space: nowrap; }
      .advanced-filters { grid-template-columns: 1fr; max-height: 40vh; overflow-y: auto; }
      .filter-actions { position: sticky; bottom: 0; padding: 9px 0 2px; background: var(--surface); }
      .confidence-strip { gap: 12px; }
      .confidence-intro { display: grid; gap: 4px; }
      .confidence-step { padding: 20px; }
      .results-section { gap: 20px; }
      .results-heading { align-items: center; gap: 12px; }
      .results-heading h2 { font-size: 34px; }
      .results-description { max-width: 240px; font-size: 14px; }
      .results-count { min-width: auto; padding-left: 12px; }
      .results-count strong { font-size: 22px; }
      .listing-grid { grid-template-columns: 1fr; gap: 16px; }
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
  readonly showMoreFilters = signal(false);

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
      void this.router.navigate(['/register'], { queryParams: { role: 'SELLER', returnUrl: '/sell' } });
      return;
    }
    if (this.auth.role() === 'SELLER') {
      void this.router.navigateByUrl('/sell');
      return;
    }
    this.toast.error('Please sign in with a Seller account to post a car for sale.');
  }
}
