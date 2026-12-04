import { HttpClient, HttpContext, HttpContextToken } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, catchError, finalize, map, of, shareReplay, tap } from 'rxjs';
import { AuthResponse, UserAccount, UserRole } from '../models/api.models';

export const SILENT_AUTH_REFRESH = new HttpContextToken<boolean>(() => false);

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  private readonly _accessToken = signal<string>('');
  private readonly _user = signal<UserAccount | null>(null);
  private refreshInFlight$: Observable<string | null> | null = null;
  private initialized = false;

  readonly accessToken = this._accessToken.asReadonly();
  readonly user = this._user.asReadonly();
  readonly isAuthenticated = computed(() => !!this._accessToken() && !!this._user());
  readonly role = computed<UserRole | null>(() => this._user()?.role ?? null);
  readonly isClient = computed(() => this.role() === 'BUYER' || this.role() === 'SELLER');

  login(email: string, password: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>('/api/auth/login', { email, password }, { withCredentials: true }).pipe(
      tap((res) => {
        this._accessToken.set(res.accessToken);
        this._user.set(res.user);
        this.initialized = true;
      })
    );
  }

  register(payload: {
    email: string;
    password: string;
    role: UserRole;
    fullName?: string;
    phone?: string;
  }): Observable<UserAccount> {
    return this.http.post<UserAccount>('/api/auth/register', payload);
  }

  refresh(silent = false): Observable<string | null> {
    if (this.refreshInFlight$) {
      return this.refreshInFlight$;
    }
    const context = new HttpContext().set(SILENT_AUTH_REFRESH, silent);
    this.refreshInFlight$ = this.http
      .post<AuthResponse>('/api/auth/refresh', {}, { withCredentials: true, context })
      .pipe(
        tap((res) => {
          this._accessToken.set(res.accessToken);
          this._user.set(res.user);
        }),
        map((res) => res.accessToken),
        catchError(() => {
          this.clearSession();
          return of(null);
        }),
        finalize(() => {
          this.refreshInFlight$ = null;
        }),
        shareReplay(1)
      );
    return this.refreshInFlight$;
  }

  tryRestoreSession(): Observable<boolean> {
    if (this.isAuthenticated()) {
      return of(true);
    }
    if (this.initialized) {
      return of(false);
    }
    this.initialized = true;
    return this.refresh(true).pipe(map((token) => !!token));
  }

  logout(): void {
    this.http.post('/api/auth/logout', {}, { withCredentials: true }).pipe(catchError(() => of(null))).subscribe();
    this.clearSession();
    void this.router.navigateByUrl('/login');
  }

  clearSession(): void {
    this._accessToken.set('');
    this._user.set(null);
  }
}

