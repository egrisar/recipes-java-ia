import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { AdminNav } from './admin-layout';
import { AdminService, Dashboard } from '../../core/admin/admin.service';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';

@Component({
  selector: 'app-admin-dashboard',
  imports: [AdminNav, DatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <app-admin-nav />
    <h1>Tableau de bord</h1>
    @if (dashboard(); as d) {
      <dl class="counters">
        <div><dt>Ingrédients en attente</dt><dd>{{ d.counters.pendingIngredients }}</dd></div>
        <div><dt>Unités en attente</dt><dd>{{ d.counters.pendingUnits }}</dd></div>
        <div><dt>Commentaires signalés</dt><dd>{{ d.counters.reportedComments }}</dd></div>
        <div><dt>Comptes</dt><dd>{{ d.counters.usersTotal }}</dd></div>
        <div><dt>Comptes suspendus</dt><dd>{{ d.counters.usersDisabled }}</dd></div>
        <div><dt>Suppressions programmées</dt><dd>{{ d.counters.usersPendingDeletion }}</dd></div>
        <div><dt>Recettes publiques</dt><dd>{{ d.counters.publicRecipes }}</dd></div>
      </dl>
      <h2>Activité récente</h2>
      <ul class="activity">
        @for (entry of d.recentActivity; track $index) {
          <li><code>{{ entry.action }}</code> · {{ entry.targetType }} · {{ entry.createdAt | date: 'dd/MM/yyyy HH:mm' }}</li>
        }
      </ul>
    }
    @if (error()) { <p role="alert">{{ error() }}</p> }
  `,
  styles: `
    .counters { display: grid; grid-template-columns: repeat(auto-fit, minmax(10rem, 1fr)); gap: 0.75rem; }
    .counters div { padding: 0.8rem; border-radius: 12px; background: rgba(54, 44, 40, 0.05); }
    .counters dt { font-size: 0.85rem; color: var(--color-muted); }
    .counters dd { margin: 0.2rem 0 0; font-size: 1.6rem; font-weight: 600; }
    .activity { list-style: none; padding: 0; }
    .activity li { padding: 0.4rem 0; border-bottom: 1px solid var(--color-border); }
  `,
})
export class AdminDashboard {
  private readonly admin = inject(AdminService);
  protected readonly dashboard = signal<Dashboard | null>(null);
  protected readonly error = signal<string | null>(null);

  constructor() {
    this.admin.dashboard().subscribe({
      next: (d) => this.dashboard.set(d),
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
  }
}
