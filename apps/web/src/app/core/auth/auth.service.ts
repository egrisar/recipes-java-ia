import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, catchError, map, of, tap } from 'rxjs';

export interface AuthTokens {
  accessToken: string;
  refreshToken: string | null;
  expiresInSeconds: number;
}

export interface Me {
  id: string;
  email: string;
  emailVerified: boolean;
  role: string;
}

const AUTH = '/api/v1/auth';

/**
 * Session côté Web. L'access token reste en mémoire ; le refresh token est dans un cookie
 * HttpOnly, géré par le navigateur, et n'est jamais lu par le code.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly token = signal<string | null>(null);

  readonly isAuthenticated = computed(() => this.token() !== null);

  getAccessToken(): string | null {
    return this.token();
  }

  register(email: string, password: string): Observable<void> {
    return this.http.post<void>(`${AUTH}/register`, { email, password }).pipe(map(() => undefined));
  }

  verifyEmail(email: string, code: string): Observable<void> {
    return this.http.post<void>(`${AUTH}/verify-email`, { email, code }).pipe(map(() => undefined));
  }

  resendVerification(email: string): Observable<void> {
    return this.http.post<void>(`${AUTH}/resend-verification`, { email }).pipe(map(() => undefined));
  }

  login(email: string, password: string): Observable<void> {
    return this.http.post<AuthTokens>(`${AUTH}/login`, { email, password, client: 'WEB' }).pipe(
      tap((tokens) => this.token.set(tokens.accessToken)),
      map(() => undefined),
    );
  }

  restoreAccount(email: string, password: string): Observable<void> {
    return this.http.post<void>(`${AUTH}/restore-account`, { email, password }).pipe(map(() => undefined));
  }

  forgotPassword(email: string): Observable<void> {
    return this.http.post<void>(`${AUTH}/forgot-password`, { email }).pipe(map(() => undefined));
  }

  resetPassword(token: string, newPassword: string): Observable<void> {
    return this.http.post<void>(`${AUTH}/reset-password`, { token, newPassword }).pipe(map(() => undefined));
  }

  me(): Observable<Me> {
    return this.http.get<Me>('/api/v1/users/me');
  }

  /** Renouvelle l'access token à partir du cookie. Retourne false si la session n'existe plus. */
  refresh(): Observable<boolean> {
    return this.http.post<AuthTokens>(`${AUTH}/refresh`, {}).pipe(
      tap((tokens) => this.token.set(tokens.accessToken)),
      map(() => true),
      catchError(() => {
        this.token.set(null);
        return of(false);
      }),
    );
  }

  /** Vérifie qu'une session existe, en la renouvelant si besoin (au chargement d'une page protégée). */
  ensureSession(): Observable<boolean> {
    return this.token() ? of(true) : this.refresh();
  }

  logout(): Observable<void> {
    return this.http.post<void>(`${AUTH}/logout`, {}).pipe(
      tap(() => this.token.set(null)),
      map(() => undefined),
      catchError(() => {
        this.token.set(null);
        return of(undefined);
      }),
    );
  }
}
