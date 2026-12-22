import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, catchError, from, map, of, switchMap, tap } from 'rxjs';
import { resolveApiBaseUrl } from '../config/api-base';
import { TOKEN_STORE } from './token-store';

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

/**
 * Session Android. L'access token reste en mémoire ; le refresh token est dans le stockage
 * sécurisé et n'est envoyé qu'à l'endpoint de renouvellement.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly store = inject(TOKEN_STORE);
  private readonly token = signal<string | null>(null);

  readonly isAuthenticated = computed(() => this.token() !== null);

  private url(path: string): string {
    return `${resolveApiBaseUrl()}${path}`;
  }

  getAccessToken(): string | null {
    return this.token();
  }

  register(email: string, password: string): Observable<void> {
    return this.http.post<void>(this.url('/api/v1/auth/register'), { email, password }).pipe(map(() => undefined));
  }

  verifyEmail(email: string, code: string): Observable<void> {
    return this.http.post<void>(this.url('/api/v1/auth/verify-email'), { email, code }).pipe(map(() => undefined));
  }

  resendVerification(email: string): Observable<void> {
    return this.http
      .post<void>(this.url('/api/v1/auth/resend-verification'), { email })
      .pipe(map(() => undefined));
  }

  login(email: string, password: string): Observable<void> {
    return this.http
      .post<AuthTokens>(this.url('/api/v1/auth/login'), { email, password, client: 'MOBILE' })
      .pipe(switchMap((tokens) => this.keep(tokens)), map(() => undefined));
  }

  restoreAccount(email: string, password: string): Observable<void> {
    return this.http
      .post<void>(this.url('/api/v1/auth/restore-account'), { email, password })
      .pipe(map(() => undefined));
  }

  forgotPassword(email: string): Observable<void> {
    return this.http.post<void>(this.url('/api/v1/auth/forgot-password'), { email }).pipe(map(() => undefined));
  }

  me(): Observable<Me> {
    return this.http.get<Me>(this.url('/api/v1/users/me'));
  }

  /** Renouvelle la session à partir du refresh token stocké. Faux si aucune session n'est valide. */
  refresh(): Observable<boolean> {
    return from(this.store.getRefreshToken()).pipe(
      switchMap((stored) => {
        if (!stored) {
          return of(false);
        }
        return this.http
          .post<AuthTokens>(this.url('/api/v1/auth/refresh'), { refreshToken: stored })
          .pipe(
            switchMap((tokens) => this.keep(tokens)),
            map(() => true),
            catchError(() => this.forget().pipe(map(() => false))),
          );
      }),
    );
  }

  /** Vérifie qu'une session existe, en la renouvelant si besoin (au lancement, sur une page protégée). */
  ensureSession(): Observable<boolean> {
    return this.token() ? of(true) : this.refresh();
  }

  logout(): Observable<void> {
    return from(this.store.getRefreshToken()).pipe(
      switchMap((stored) =>
        this.http
          .post<void>(this.url('/api/v1/auth/logout'), { refreshToken: stored })
          .pipe(catchError(() => of(undefined))),
      ),
      switchMap(() => this.forget()),
      map(() => undefined),
    );
  }

  private keep(tokens: AuthTokens): Observable<void> {
    this.token.set(tokens.accessToken);
    return tokens.refreshToken ? from(this.store.setRefreshToken(tokens.refreshToken)) : of(undefined);
  }

  private forget(): Observable<void> {
    this.token.set(null);
    return from(this.store.clear());
  }
}
