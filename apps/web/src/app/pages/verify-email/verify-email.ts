import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../core/auth/auth.service';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';

@Component({
  selector: 'app-verify-email',
  imports: [ReactiveFormsModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>Vérifier mon adresse e-mail</h1>
    <p>Saisissez le code à 6 chiffres reçu par e-mail à <strong>{{ email }}</strong>.</p>
    <form [formGroup]="form" (ngSubmit)="submit()">
      <label>
        Code
        <input inputmode="numeric" maxlength="6" formControlName="code" autocomplete="one-time-code" />
      </label>
      <button type="submit" [disabled]="form.invalid || busy()">Vérifier</button>
    </form>
    <button type="button" (click)="resend()" [disabled]="busy()">Renvoyer le code</button>
    @if (message()) {
      <p role="status">{{ message() }}</p>
    }
    @if (error()) {
      <p role="alert">{{ error() }}</p>
    }
    <p><a routerLink="/connexion">Retour à la connexion</a></p>
  `,
})
export class VerifyEmail {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  protected readonly email = this.route.snapshot.queryParamMap.get('email') ?? '';
  protected readonly form = new FormGroup({
    code: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.pattern(/^\d{6}$/)] }),
  });
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly message = signal<string | null>(null);

  protected submit(): void {
    if (this.form.invalid) {
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    this.auth.verifyEmail(this.email, this.form.getRawValue().code).subscribe({
      next: () => this.router.navigate(['/connexion'], { queryParams: { verifie: '1' } }),
      error: (err) => {
        this.busy.set(false);
        this.error.set(messageForCode(apiErrorCode(err)));
      },
    });
  }

  protected resend(): void {
    this.busy.set(true);
    this.error.set(null);
    this.auth.resendVerification(this.email).subscribe({
      next: () => {
        this.busy.set(false);
        this.message.set('Si ce compte existe et n\'est pas encore vérifié, un nouveau code a été envoyé.');
      },
      error: (err) => {
        this.busy.set(false);
        this.error.set(messageForCode(apiErrorCode(err)));
      },
    });
  }
}
