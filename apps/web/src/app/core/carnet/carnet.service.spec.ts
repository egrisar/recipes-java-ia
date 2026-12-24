import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { CarnetService } from './carnet.service';

describe('CarnetService', () => {
  let service: CarnetService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(CarnetService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('envoie les critères de recherche, ingrédients répétés compris', () => {
    service.search({ query: ' creme ', categoryId: 3, ingredientIds: [1, 2], sort: 'updated', page: 1, size: 10 })
      .subscribe();

    const request = http.expectOne((r) => r.url === '/api/v1/recipes/search');
    expect(request.request.params.get('q')).toBe('creme');
    expect(request.request.params.get('categoryId')).toBe('3');
    expect(request.request.params.getAll('ingredientIds')).toEqual(['1', '2']);
    expect(request.request.params.get('sort')).toBe('updated');
    expect(request.request.params.get('page')).toBe('1');
    request.flush({ items: [], page: 1, size: 10, totalElements: 0, totalPages: 0 });
  });

  it('marque une recette préférée en PUT et la retire en DELETE', () => {
    service.setPreferred('abc', true).subscribe();
    http.expectOne('/api/v1/recipes/abc/preference').flush(null);

    service.setPreferred('abc', false).subscribe();
    http.expectOne('/api/v1/recipes/abc/preference').flush(null);
  });

  it('enregistre la note personnelle', () => {
    service.saveNote('abc', 'Moins de sucre').subscribe();
    const request = http.expectOne('/api/v1/recipes/abc/note');
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({ content: 'Moins de sucre' });
    request.flush({ content: 'Moins de sucre', updatedAt: '' });
  });
});
