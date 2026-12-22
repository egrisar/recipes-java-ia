import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';

@Component({
  selector: 'app-reset-password',
  imports: [ReactiveFormsModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>Nouveau mot de passe</h1>
    @if (!token) {
      <p role="alert">Ce lien est incomplet. Demandez un nouveau lien de réinitialisation.</p>
    } @else {
      <form [formGroup]="form" (ngSubmit)="submit()">
        <label>
          Nouveau mot de passe (12 caractères minimum)
          <input type="password" formControlName="password" autocomplete="new-password" />
        </label>
        <button type="submit" [disabled]="form.invalid || busy()">Enregistrer</button>
      </form>
      @if (error()) {
        <p role="alert">{{ error() }}</p>
      }
    }
    <p><a routerLink="/connexion">Retour à la connexion</a></p>
  `,
})
export class ResetPassword {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  protected readonly token = this.route.snapshot.queryParamMap.get('token') ?? '';
  protected readonly form = new FormGroup({
    password: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(12)],
    }),
  });
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);

  protected submit(): void {
    if (this.form.invalid) {
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    this.auth.resetPassword(this.token, this.form.getRawValue().password).subscribe({
      next: () => this.router.navigate(['/connexion'], { queryParams: { reinitialise: '1' } }),
      error: (err) => {
        this.busy.set(false);
        this.error.set(messageForCode(apiErrorCode(err)));
      },
    });
  }
}
