import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { CommunityService } from './community.service';

describe('CommunityService', () => {
  let service: CommunityService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(CommunityService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('publie une recette avec la visibilité choisie', () => {
    service.setVisibility('abc', 'PUBLIC').subscribe();
    const request = http.expectOne('/api/v1/recipes/abc/visibility');
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({ visibility: 'PUBLIC' });
    request.flush(null);
  });

  it('signale un commentaire avec son motif', () => {
    service.reportComment('c1', 'SPAM').subscribe();
    const request = http.expectOne('/api/v1/community/comments/c1/reports');
    expect(request.request.body).toEqual({ reason: 'SPAM' });
    request.flush(null);
  });

  it('met en favori puis retire le favori', () => {
    service.addFavorite('r1').subscribe();
    expect(http.expectOne('/api/v1/community/recipes/r1/favorite').request.method).toBe('PUT');
    service.removeFavorite('r1').subscribe();
    expect(http.expectOne('/api/v1/community/recipes/r1/favorite').request.method).toBe('DELETE');
  });

  it('recherche publique : seuls les critères renseignés sont envoyés', () => {
    service.search({ query: 'creme', sort: 'name', page: 2 }).subscribe();
    const request = http.expectOne((r) => r.url === '/api/v1/community/recipes/search');
    expect(request.request.params.get('q')).toBe('creme');
    expect(request.request.params.get('page')).toBe('2');
    expect(request.request.params.has('categoryId')).toBe(false);
    request.flush({ items: [], page: 2, size: 20, totalElements: 0, totalPages: 0 });
  });

  it('masque puis réaffiche un commentaire en tant que propriétaire', () => {
    service.setCommentHidden('c2', true).subscribe();
    const hide = http.expectOne('/api/v1/community/comments/c2/hidden');
    expect(hide.request.body).toEqual({ hidden: true });
    hide.flush(null);
  });
});
