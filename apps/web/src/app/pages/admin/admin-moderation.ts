import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AdminNav } from './admin-layout';
import { AdminService, CommentStatus, ReportedComment } from '../../core/admin/admin.service';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';

@Component({
  selector: 'app-admin-moderation',
  imports: [AdminNav, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <app-admin-nav />
    <h1>Commentaires signalés</h1>
    @if (reports().length === 0) { <p role="status">Aucun commentaire signalé.</p> }
    <ul class="reports">
      @for (c of reports(); track c.id) {
        <li>
          <p>{{ c.content }}</p>
          <p class="meta">{{ c.reportCount }} signalement(s) : {{ c.reasons.join(', ') }} · statut {{ c.status }}</p>
          <div class="actions">
            <button type="button" class="secondary" (click)="decide(c, 'VISIBLE')">Rétablir</button>
            <button type="button" class="secondary" (click)="decide(c, 'HIDDEN_BY_ADMIN')">Masquer</button>
            <button type="button" class="secondary" (click)="decide(c, 'DELETED')">Supprimer</button>
            <button type="button" class="secondary" (click)="unpublish(c)">Retirer la recette publique</button>
            <a [routerLink]="['/communaute/recettes', c.recipeId]">Voir la recette</a>
          </div>
        </li>
      }
    </ul>
    @if (message()) { <p role="status">{{ message() }}</p> }
    @if (error()) { <p role="alert">{{ error() }}</p> }
  `,
  styles: `
    .reports { list-style: none; padding: 0; }
    .reports li { padding: 0.8rem 0; border-bottom: 1px solid var(--color-border); }
    .meta { color: var(--color-muted); font-size: 0.9rem; }
    .actions { display: flex; flex-wrap: wrap; gap: 0.5rem; align-items: center; }
    .actions button { margin-bottom: 0; }
  `,
})
export class AdminModeration {
  private readonly admin = inject(AdminService);
  protected readonly reports = signal<ReportedComment[]>([]);
  protected readonly message = signal<string | null>(null);
  protected readonly error = signal<string | null>(null);

  constructor() {
    this.admin.reports().subscribe({
      next: (list) => this.reports.set(list),
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
  }

  protected decide(comment: ReportedComment, status: CommentStatus): void {
    this.admin.decideComment(comment.id, status).subscribe({
      next: () => {
        this.message.set(`Décision enregistrée : ${status}.`);
        this.reports.update((list) => list.map((c) => (c.id === comment.id ? { ...c, status } : c)));
      },
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
  }

  protected unpublish(comment: ReportedComment): void {
    if (!window.confirm('Retirer cette recette de la communauté ? Elle redevient privée et sort des favoris.')) return;
    this.admin.unpublishRecipe(comment.recipeId).subscribe({
      next: () => this.message.set('La recette n\'est plus publique.'),
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
  }
}
