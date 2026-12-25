import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { AdminNav } from './admin-layout';
import { AdminService, PendingItem } from '../../core/admin/admin.service';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';

@Component({
  selector: 'app-admin-references',
  imports: [AdminNav],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <app-admin-nav />
    <h1>Référentiels en attente</h1>
    <p>Les membres ne voient un élément qu'après validation. Un élément refusé reste lisible dans les recettes existantes.</p>
    @if (items().length === 0) { <p role="status">Rien à valider.</p> }
    <ul class="pending">
      @for (item of items(); track item.type + item.id) {
        <li>
          <strong>{{ item.name }}</strong>
          @if (item.symbol) { <span class="meta">({{ item.symbol }})</span> }
          <span class="meta">{{ item.type === 'INGREDIENT' ? 'Ingrédient' : 'Unité' }}</span>
          <div class="actions">
            <button type="button" (click)="decide(item, 'APPROVED')">Valider</button>
            <button type="button" class="secondary" (click)="decide(item, 'REJECTED')">Refuser</button>
          </div>
        </li>
      }
    </ul>
    @if (message()) { <p role="status">{{ message() }}</p> }
    @if (error()) { <p role="alert">{{ error() }}</p> }
  `,
  styles: `
    .pending { list-style: none; padding: 0; }
    .pending li { padding: 0.8rem 0; border-bottom: 1px solid var(--color-border); }
    .meta { color: var(--color-muted); font-size: 0.9rem; margin-left: 0.4rem; }
    .actions { display: flex; gap: 0.5rem; margin-top: 0.4rem; }
    .actions button { margin-bottom: 0; }
  `,
})
export class AdminReferences {
  private readonly admin = inject(AdminService);
  protected readonly items = signal<PendingItem[]>([]);
  protected readonly message = signal<string | null>(null);
  protected readonly error = signal<string | null>(null);

  constructor() {
    this.load();
  }

  protected decide(item: PendingItem, decision: 'APPROVED' | 'REJECTED'): void {
    this.admin.decide(item, decision).subscribe({
      next: () => {
        this.items.update((list) => list.filter((i) => !(i.type === item.type && i.id === item.id)));
        this.message.set(decision === 'APPROVED' ? `« ${item.name} » est validé.` : `« ${item.name} » est refusé.`);
      },
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
  }

  private load(): void {
    this.admin.pending().subscribe({
      next: (list) => this.items.set(list),
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
  }
}
