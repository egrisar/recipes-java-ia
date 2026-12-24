import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { resolveApiBaseUrl } from '../config/api-base';
import { RecipeResponse, RecipeSummary, Difficulty } from '../recipes/recipe.models';
import { SearchResponse } from '../carnet/carnet.service';

export type Visibility = 'PRIVATE' | 'UNLISTED' | 'PUBLIC';
export type ReportReason = 'SPAM' | 'OFFENSIVE' | 'OTHER';

export interface Comment {
  id: string;
  authorName: string;
  content: string;
  createdAt: string;
  updatedAt: string;
  mine: boolean;
  hideable: boolean;
  hidden: boolean;
}

export interface ProfilePublic {
  pseudo: string;
  biography: string | null;
  countryCode: string | null;
  countryName: string | null;
  hasPhoto: boolean;
}

/** Communauté : publication, lecture publique, recherche, commentaires, favoris et profils. */
@Injectable({ providedIn: 'root' })
export class CommunityService {
  private readonly http = inject(HttpClient);

  private url(path: string): string {
    return `${resolveApiBaseUrl()}${path}`;
  }

  setVisibility(recipeId: string, visibility: Visibility): Observable<void> {
    return this.http.put<void>(this.url(`/api/v1/recipes/${recipeId}/visibility`), { visibility });
  }

  readPublic(recipeId: string): Observable<RecipeResponse> {
    return this.http.get<RecipeResponse>(this.url(`/api/v1/community/recipes/${recipeId}`));
  }

  search(criteria: {
    query?: string;
    categoryId?: number | null;
    difficulty?: Difficulty | null;
    sort?: string;
    page?: number;
  }): Observable<SearchResponse> {
    let params = new HttpParams().set('page', criteria.page ?? 0).set('size', 20);
    if (criteria.query?.trim()) params = params.set('q', criteria.query.trim());
    if (criteria.categoryId) params = params.set('categoryId', criteria.categoryId);
    if (criteria.difficulty) params = params.set('difficulty', criteria.difficulty);
    if (criteria.sort) params = params.set('sort', criteria.sort);
    return this.http.get<SearchResponse>(this.url('/api/v1/community/recipes/search'), { params });
  }

  comments(recipeId: string): Observable<Comment[]> {
    return this.http.get<Comment[]>(this.url(`/api/v1/community/recipes/${recipeId}/comments`));
  }

  addComment(recipeId: string, content: string): Observable<Comment> {
    return this.http.post<Comment>(this.url(`/api/v1/community/recipes/${recipeId}/comments`), { content });
  }

  editComment(commentId: string, content: string): Observable<Comment> {
    return this.http.put<Comment>(this.url(`/api/v1/community/comments/${commentId}`), { content });
  }

  deleteComment(commentId: string): Observable<void> {
    return this.http.delete<void>(this.url(`/api/v1/community/comments/${commentId}`));
  }

  setCommentHidden(commentId: string, hidden: boolean): Observable<void> {
    return this.http.put<void>(this.url(`/api/v1/community/comments/${commentId}/hidden`), { hidden });
  }

  reportComment(commentId: string, reason: ReportReason): Observable<void> {
    return this.http.post<void>(this.url(`/api/v1/community/comments/${commentId}/reports`), { reason });
  }

  addFavorite(recipeId: string): Observable<void> {
    return this.http.put<void>(this.url(`/api/v1/community/recipes/${recipeId}/favorite`), {});
  }

  removeFavorite(recipeId: string): Observable<void> {
    return this.http.delete<void>(this.url(`/api/v1/community/recipes/${recipeId}/favorite`));
  }

  myFavorites(): Observable<RecipeSummary[]> {
    return this.http.get<RecipeSummary[]>(this.url('/api/v1/favorites'));
  }

  profile(pseudo: string): Observable<ProfilePublic> {
    return this.http.get<ProfilePublic>(this.url(`/api/v1/profiles/${pseudo}`));
  }

  profileRecipes(pseudo: string): Observable<RecipeSummary[]> {
    return this.http.get<RecipeSummary[]>(this.url(`/api/v1/profiles/${pseudo}/recipes`));
  }
}
