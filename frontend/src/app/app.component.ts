import { Component, OnInit, effect, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { AuthService } from './core/services/auth.service';
import { SseService } from './core/services/sse.service';
import { FooterComponent } from './shared/components/footer/footer.component';
import { NavbarComponent } from './shared/components/navbar/navbar.component';
import { ToastComponent } from './shared/components/toast/toast.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, NavbarComponent, FooterComponent, ToastComponent],
  template: `
    <div class="shell">
      <app-navbar />
      <main class="main-content">
        <router-outlet />
      </main>
      <app-footer />
      <app-toast />
    </div>
  `,
  styles: [`
    .shell { min-height: 100vh; display: flex; flex-direction: column; }
    .main-content { flex: 1; }
  `],
})
export class AppComponent implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly sse = inject(SseService);

  constructor() {
    effect(() => {
      if (this.auth.isAuthenticated()) {
        this.sse.start();
      } else {
        this.sse.stop();
      }
    });
  }

  ngOnInit(): void {
    this.auth.tryRestoreSession().subscribe();
  }
}

