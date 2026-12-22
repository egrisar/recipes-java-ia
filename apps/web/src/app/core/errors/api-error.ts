import { HttpErrorResponse } from '@angular/common/http';

/** Code métier renvoyé par l'API (format RFC 7807, propriété "code"), ou null. */
export function apiErrorCode(error: unknown): string | null {
  if (error instanceof HttpErrorResponse && error.error && typeof error.error.code === 'string') {
    return error.error.code;
  }
  return null;
}

/** Message affiché à l'utilisateur pour un code métier connu. */
export function messageForCode(code: string | null): string {
  switch (code) {
    case 'INVALID_CREDENTIALS':
      return 'Adresse e-mail ou mot de passe incorrect.';
    case 'INVALID_CODE':
      return 'Code de vérification incorrect.';
    case 'CODE_EXPIRED':
      return 'Le code a expiré. Demandez-en un nouveau.';
    case 'TOO_MANY_ATTEMPTS':
      return 'Trop de tentatives. Demandez un nouveau code.';
    case 'INVALID_RESET_TOKEN':
      return 'Ce lien de réinitialisation est invalide ou a expiré.';
    case 'EMAIL_NOT_VERIFIED':
      return "Vérifiez votre adresse e-mail pour continuer.";
    case 'ACCOUNT_PENDING_DELETION':
      return 'Ce compte est en cours de suppression. Vous pouvez le restaurer.';
    case 'ACCOUNT_UNAVAILABLE':
      return "Ce compte n'est pas disponible.";
    case 'RATE_LIMITED':
      return 'Trop de tentatives. Réessayez plus tard.';
    default:
      return 'Une erreur est survenue. Réessayez.';
  }
}
