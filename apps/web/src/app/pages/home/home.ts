import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { ApiService } from '../../core/api/api.service';

@Component({
  selector: 'app-home',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>Carnet de recettes</h1>
    @switch (status()) {
      @case ('loading') {
        <p>Connexion à l'API…</p>
      }
      @case ('ok') {
        <p data-testid="ping-result">API disponible : {{ message() }}</p>
      }
      @case ('error') {
        <p role="alert">L'API est injoignable pour le moment.</p>
      }
    }
  `,
})
export class Home implements OnInit {
  private readonly api = inject(ApiService);

  protected readonly status = signal<'loading' | 'ok' | 'error'>('loading');
  protected readonly message = signal('');

  ngOnInit(): void {
    this.api.ping().subscribe({
      next: (response) => {
        this.message.set(response.message);
        this.status.set('ok');
      },
      error: () => this.status.set('error'),
    });
  }
}
