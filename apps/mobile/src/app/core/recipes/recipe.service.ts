import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { resolveApiBaseUrl } from '../config/api-base';
import {
  CategoryItem,
  RecipeRequest,
  RecipeResponse,
  RecipeSummary,
  ReferenceItem,
} from './recipe.models';

/**
 * Accès aux recettes et aux référentiels depuis l'application Android.
 * Les chemins sont préfixés par l'adresse de l'API (pas de proxy sur le téléphone).
 */
@Injectable({ providedIn: 'root' })
export class RecipeService {
  private readonly http = inject(HttpClient);

  private url(path: string): string {
    return `${resolveApiBaseUrl()}${path}`;
  }

  categories(): Observable<CategoryItem[]> {
    return this.http.get<CategoryItem[]>(this.url('/api/v1/categories'));
  }

  ingredients(query = '', limit = 100): Observable<ReferenceItem[]> {
    return this.http.get<ReferenceItem[]>(this.url('/api/v1/ingredients'), {
      params: new HttpParams({ fromObject: { q: query, limit } }),
    });
  }

  createIngredient(name: string): Observable<ReferenceItem> {
    return this.http.post<ReferenceItem>(this.url('/api/v1/ingredients'), { name });
  }

  units(): Observable<ReferenceItem[]> {
    return this.http.get<ReferenceItem[]>(this.url('/api/v1/units'));
  }

  mine(): Observable<RecipeSummary[]> {
    return this.http.get<RecipeSummary[]>(this.url('/api/v1/recipes/mine'));
  }

  get(id: string): Observable<RecipeResponse> {
    return this.http.get<RecipeResponse>(this.url(`/api/v1/recipes/${id}`));
  }

  create(body: RecipeRequest): Observable<RecipeResponse> {
    return this.http.post<RecipeResponse>(this.url('/api/v1/recipes'), body);
  }

  update(id: string, body: RecipeRequest): Observable<RecipeResponse> {
    return this.http.put<RecipeResponse>(this.url(`/api/v1/recipes/${id}`), body);
  }

  remove(id: string): Observable<void> {
    return this.http.delete<void>(this.url(`/api/v1/recipes/${id}`));
  }

  uploadPhoto(id: string, file: File): Observable<void> {
    const form = new FormData();
    form.append('file', file);
    return this.http.put<void>(this.url(`/api/v1/recipes/${id}/photo`), form);
  }

  /** Export PDF de ma recette, en blob (le jeton d'authentification doit être envoyé). */
  pdf(id: string): Observable<Blob> {
    return this.http.get(this.url(`/api/v1/recipes/${id}/pdf`), { responseType: 'blob' });
  }

  /** Photo récupérée en blob : le jeton d'authentification doit être envoyé. */
  photo(id: string, size: 'thumb' | 'full'): Observable<Blob> {
    return this.http.get(this.url(`/api/v1/recipes/${id}/photo`), {
      params: new HttpParams({ fromObject: { size } }),
      responseType: 'blob',
    });
  }
}
