import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { RecipeService } from './recipe.service';

describe('RecipeService (Android)', () => {
  let service: RecipeService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(RecipeService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('lit la liste de mes recettes depuis l\'adresse de l\'API', () => {
    let received: unknown[] = [];
    service.mine().subscribe((list) => (received = list));

    const request = http.expectOne('/api/v1/recipes/mine');
    expect(request.request.method).toBe('GET');
    request.flush([{ id: 'x', name: 'Soupe', difficulty: 'EASY', servings: 2, updatedAt: '' }]);

    expect(received.length).toBe(1);
  });

  it('demande la photo en blob', () => {
    service.photo('abc', 'full').subscribe();
    const request = http.expectOne((r) => r.url === '/api/v1/recipes/abc/photo');
    expect(request.request.responseType).toBe('blob');
    request.flush(new Blob(['x'], { type: 'image/jpeg' }));
  });
});
