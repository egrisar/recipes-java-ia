import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export interface Counters {
  pendingIngredients: number;
  pendingUnits: number;
  reportedComments: number;
  usersTotal: number;
  usersDisabled: number;
  usersPendingDeletion: number;
  publicRecipes: number;
}

export interface AuditEntry {
  action: string;
  targetType: string;
  targetId: string;
  createdAt: string;
}

export interface Dashboard {
  counters: Counters;
  recentActivity: AuditEntry[];
}

export interface PendingItem {
  type: 'INGREDIENT' | 'UNIT';
  id: number;
  name: string;
  symbol: string | null;
}

export interface ReportedComment {
  id: string;
  recipeId: string;
  content: string;
  status: string;
  reportCount: number;
  reasons: string[];
  createdAt: string;
}

export interface UserView {
  id: string;
  email: string;
  emailVerified: boolean;
  role: string;
  status: string;
  createdAt: string;
}

export type CommentStatus = 'VISIBLE' | 'HIDDEN_BY_ADMIN' | 'DELETED';

/** Administration : tableau de bord, référentiels, modération, comptes. L'API vérifie le rôle à chaque appel. */
@Injectable({ providedIn: 'root' })
export class AdminService {
  private readonly http = inject(HttpClient);

  dashboard(): Observable<Dashboard> {
    return this.http.get<Dashboard>('/api/v1/admin/dashboard');
  }

  pending(): Observable<PendingItem[]> {
    return this.http.get<PendingItem[]>('/api/v1/admin/references/pending');
  }

  decide(item: PendingItem, decision: 'APPROVED' | 'REJECTED'): Observable<void> {
    const path = item.type === 'INGREDIENT' ? 'ingredients' : 'units';
    return this.http.put<void>(`/api/v1/admin/${path}/${item.id}/decision`, { decision });
  }

  reports(): Observable<ReportedComment[]> {
    return this.http.get<ReportedComment[]>('/api/v1/admin/moderation/reports');
  }

  decideComment(commentId: string, status: CommentStatus): Observable<void> {
    return this.http.put<void>(`/api/v1/admin/comments/${commentId}/decision`, { status });
  }

  unpublishRecipe(recipeId: string): Observable<void> {
    return this.http.put<void>(`/api/v1/admin/recipes/${recipeId}/unpublish`, {});
  }

  users(query: string): Observable<UserView[]> {
    return this.http.get<UserView[]>('/api/v1/admin/users', { params: query ? { q: query } : {} });
  }

  setUserStatus(userId: string, status: 'ACTIVE' | 'DISABLED'): Observable<void> {
    return this.http.put<void>(`/api/v1/admin/users/${userId}/status`, { status });
  }

  scheduleUserDeletion(userId: string): Observable<void> {
    return this.http.delete<void>(`/api/v1/admin/users/${userId}`);
  }
}
