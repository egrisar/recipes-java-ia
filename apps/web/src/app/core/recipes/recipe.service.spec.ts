import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { RecipeService } from './recipe.service';

describe('RecipeService', () => {
  let service: RecipeService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(RecipeService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('crée une recette avec le corps attendu', () => {
    const body = {
      name: 'Soupe', description: null, servings: 2, difficulty: 'EASY' as const,
      preparationMinutes: null, cookingMinutes: null, restingMinutes: null,
      categoryIds: [2], ingredients: [{ ingredientId: 1, quantity: null, unitId: null, note: null }],
      steps: ['Chauffer'],
    };
    service.create(body).subscribe();

    const request = http.expectOne('/api/v1/recipes');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(body);
    request.flush({});
  });

  it('récupère la photo en blob avec la taille demandée', () => {
    let received: Blob | undefined;
    service.photo('abc', 'thumb').subscribe((blob) => (received = blob));

    const request = http.expectOne((r) => r.url === '/api/v1/recipes/abc/photo');
    expect(request.request.responseType).toBe('blob');
    expect(request.request.params.get('size')).toBe('thumb');
    request.flush(new Blob(['x'], { type: 'image/jpeg' }));

    expect(received?.type).toBe('image/jpeg');
  });

  it('télécharge le PDF de ma recette en blob', () => {
    service.pdf('abc').subscribe();
    const request = http.expectOne('/api/v1/recipes/abc/pdf');
    expect(request.request.responseType).toBe('blob');
    request.flush(new Blob(['%PDF'], { type: 'application/pdf' }));
  });
});
