import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { AdminNav } from './admin-layout';
import { AdminService, UserView } from '../../core/admin/admin.service';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';

@Component({
  selector: 'app-admin-users',
  imports: [AdminNav, ReactiveFormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <app-admin-nav />
    <h1>Comptes</h1>
    <form (ngSubmit)="search()">
      <label>
        Rechercher par adresse e-mail
        <input [formControl]="query" type="search" />
      </label>
      <button type="submit">Rechercher</button>
    </form>
    <ul class="users">
      @for (u of users(); track u.id) {
        <li>
          <strong>{{ u.email }}</strong>
          <span class="meta">{{ u.role }} · {{ u.status }} · {{ u.emailVerified ? 'e-mail vérifié' : 'e-mail non vérifié' }}</span>
          <div class="actions">
            @if (u.status === 'ACTIVE') {
              <button type="button" class="secondary" (click)="setStatus(u, 'DISABLED')">Suspendre</button>
            }
            @if (u.status === 'DISABLED') {
              <button type="button" class="secondary" (click)="setStatus(u, 'ACTIVE')">Réactiver</button>
            }
            @if (u.status !== 'DELETED' && u.status !== 'DELETION_PENDING') {
              <button type="button" class="secondary" (click)="remove(u)">Programmer la suppression</button>
            }
          </div>
        </li>
      }
    </ul>
    @if (message()) { <p role="status">{{ message() }}</p> }
    @if (error()) { <p role="alert">{{ error() }}</p> }
  `,
  styles: `
    .users { list-style: none; padding: 0; }
    .users li { padding: 0.8rem 0; border-bottom: 1px solid var(--color-border); }
    .meta { display: block; color: var(--color-muted); font-size: 0.9rem; }
    .actions { display: flex; flex-wrap: wrap; gap: 0.5rem; margin-top: 0.4rem; }
    .actions button { margin-bottom: 0; }
  `,
})
export class AdminUsers {
  private readonly admin = inject(AdminService);
  protected readonly query = new FormControl('', { nonNullable: true });
  protected readonly users = signal<UserView[]>([]);
  protected readonly message = signal<string | null>(null);
  protected readonly error = signal<string | null>(null);

  constructor() {
    this.search();
  }

  protected search(): void {
    this.admin.users(this.query.value.trim()).subscribe({
      next: (list) => this.users.set(list),
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
  }

  protected setStatus(user: UserView, status: 'ACTIVE' | 'DISABLED'): void {
    this.admin.setUserStatus(user.id, status).subscribe({
      next: () => {
        this.message.set(status === 'DISABLED' ? 'Compte suspendu.' : 'Compte réactivé.');
        this.search();
      },
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
  }

  protected remove(user: UserView): void {
    if (!window.confirm(`Programmer la suppression de ${user.email} ? Le compte sera anonymisé dans 30 jours.`)) return;
    this.admin.scheduleUserDeletion(user.id).subscribe({
      next: () => {
        this.message.set('Suppression programmée (délai de 30 jours).');
        this.search();
      },
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
  }
}
