import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { AuthService } from './auth.service';
import { authInterceptor } from './auth.interceptor';
import { MemoryTokenStore, TOKEN_STORE } from './token-store';

describe('authInterceptor (Android)', () => {
  let http: HttpClient;
  let controller: HttpTestingController;
  let auth: AuthService;
  let store: MemoryTokenStore;

  beforeEach(() => {
    store = new MemoryTokenStore();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        { provide: TOKEN_STORE, useValue: store },
      ],
    });
    http = TestBed.inject(HttpClient);
    controller = TestBed.inject(HttpTestingController);
    auth = TestBed.inject(AuthService);
  });

  afterEach(() => controller.verify());

  function signIn(token: string): void {
    auth.login('a@b.test', 'mot-de-passe-long-1').subscribe();
    controller
      .expectOne('/api/v1/auth/login')
      .flush({ accessToken: token, refreshToken: 'refresh-1', expiresInSeconds: 900 });
  }

  const tick = () => new Promise((resolve) => setTimeout(resolve));

  it('ajoute le header Authorization aux appels de l\'API', () => {
    signIn('jeton-1');

    http.get('/api/v1/users/me').subscribe();

    const request = controller.expectOne('/api/v1/users/me');
    expect(request.request.headers.get('Authorization')).toBe('Bearer jeton-1');
    request.flush({});
  });

  it('sur 401, renouvelle avec le refresh token stocké puis rejoue la requête une seule fois', async () => {
    signIn('jeton-ancien');
    let result: unknown;
    http.get('/api/v1/users/me').subscribe((value) => (result = value));

    controller.expectOne('/api/v1/users/me').flush({}, { status: 401, statusText: 'Unauthorized' });
    await tick();

    const refresh = controller.expectOne('/api/v1/auth/refresh');
    expect(refresh.request.body).toEqual({ refreshToken: 'refresh-1' });
    refresh.flush({ accessToken: 'jeton-neuf', refreshToken: 'refresh-2', expiresInSeconds: 900 });
    await tick();

    const retry = controller.expectOne('/api/v1/users/me');
    expect(retry.request.headers.get('Authorization')).toBe('Bearer jeton-neuf');
    retry.flush({ email: 'a@b.test' });

    expect(result).toEqual({ email: 'a@b.test' });
    expect(await store.getRefreshToken()).toBe('refresh-2');
  });

  it('ne renouvelle jamais une requête d\'authentification (pas de boucle)', () => {
    http.post('/api/v1/auth/logout', {}).subscribe({ error: () => undefined });

    const request = controller.expectOne('/api/v1/auth/logout');
    expect(request.request.headers.has('Authorization')).toBe(false);
    request.flush(null);
  });
});
