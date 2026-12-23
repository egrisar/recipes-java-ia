import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { MemoryTokenStore, TOKEN_STORE } from './token-store';
import { AuthService } from './auth.service';

describe('AuthService (Android)', () => {
  let service: AuthService;
  let http: HttpTestingController;
  let store: MemoryTokenStore;

  beforeEach(() => {
    store = new MemoryTokenStore();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), { provide: TOKEN_STORE, useValue: store }],
    });
    service = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('connexion mobile : envoie client=MOBILE et stocke le refresh token', async () => {
    service.login('a@b.test', 'mot-de-passe-long-1').subscribe();

    const request = http.expectOne('/api/v1/auth/login');
    expect(request.request.body.client).toBe('MOBILE');
    request.flush({ accessToken: 'acces-1', refreshToken: 'refresh-1', expiresInSeconds: 900 });
    await Promise.resolve();

    expect(service.getAccessToken()).toBe('acces-1');
    expect(await store.getRefreshToken()).toBe('refresh-1');
  });

  it('renouvellement : envoie le refresh token stocké et remplace le stock', async () => {
    await store.setRefreshToken('refresh-1');
    let renewed: boolean | undefined;
    service.refresh().subscribe((result) => (renewed = result));
    await new Promise((resolve) => setTimeout(resolve));

    const request = http.expectOne('/api/v1/auth/refresh');
    expect(request.request.body).toEqual({ refreshToken: 'refresh-1' });
    request.flush({ accessToken: 'acces-2', refreshToken: 'refresh-2', expiresInSeconds: 900 });
    await new Promise((resolve) => setTimeout(resolve));

    expect(renewed).toBe(true);
    expect(await store.getRefreshToken()).toBe('refresh-2');
  });

  it('sans refresh token stocké, la session est absente sans appel réseau', async () => {
    let active: boolean | undefined;
    service.ensureSession().subscribe((result) => (active = result));
    await new Promise((resolve) => setTimeout(resolve));
    expect(active).toBe(false);
    http.expectNone('/api/v1/auth/refresh');
  });

  it('déconnexion : envoie le refresh token et efface le stock', async () => {
    await store.setRefreshToken('refresh-1');
    service.logout().subscribe();
    await new Promise((resolve) => setTimeout(resolve));

    const request = http.expectOne('/api/v1/auth/logout');
    expect(request.request.body).toEqual({ refreshToken: 'refresh-1' });
    request.flush(null);
    await new Promise((resolve) => setTimeout(resolve));

    expect(await store.getRefreshToken()).toBeNull();
    expect(service.getAccessToken()).toBeNull();
  });
});
