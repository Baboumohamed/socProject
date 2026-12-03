import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-forbidden-page',
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="page-container" style="text-align:center;padding-top:70px">
      <p class="eyebrow">403 · Not Allowed</p>
      <h2>You don't have access to this page.</h2>
      <p class="muted">Please sign in with an account that has the required role, or return to the marketplace.</p>
      <div class="row-actions" style="justify-content:center;margin-top:16px">
        <a class="primary-button" routerLink="/">Browse marketplace</a>
        <a class="secondary-button" routerLink="/dashboard">Go to my dashboard</a>
      </div>
    </div>
  `,
})
export class ForbiddenPage {}

