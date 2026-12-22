import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ApiService } from './api.service';

describe('ApiService', () => {
  let service: ApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('appelle GET /api/v1/ping dans le navigateur', () => {
    let received: string | undefined;
    service.ping().subscribe((response) => (received = response.message));

    const request = http.expectOne('/api/v1/ping');
    expect(request.request.method).toBe('GET');
    request.flush({ message: 'pong' });

    expect(received).toBe('pong');
  });
});
