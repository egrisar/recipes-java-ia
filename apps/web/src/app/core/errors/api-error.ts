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
      return 'Vérifiez votre adresse e-mail pour continuer.';
    case 'ACCOUNT_PENDING_DELETION':
      return 'Ce compte est en cours de suppression. Vous pouvez le restaurer.';
    case 'ACCOUNT_UNAVAILABLE':
      return "Ce compte n'est pas disponible.";
    case 'RATE_LIMITED':
      return 'Trop de tentatives. Réessayez plus tard.';
    case 'CATEGORY_UNAVAILABLE':
      return 'Une catégorie choisie n\'est plus disponible.';
    case 'INGREDIENT_UNAVAILABLE':
      return 'Un ingrédient choisi n\'est plus disponible.';
    case 'UNIT_UNAVAILABLE':
      return 'Une unité choisie n\'est plus disponible.';
    case 'DUPLICATE_INGREDIENT':
      return 'Un ingrédient ne peut être ajouté qu\'une fois.';
    case 'REFERENCE_ALREADY_EXISTS':
      return 'Cet élément est déjà proposé et en cours de validation.';
    case 'REFERENCE_REJECTED':
      return 'Cet élément a été refusé.';
    case 'RECIPE_NOT_FOUND':
      return 'Recette introuvable.';
    case 'INVALID_IMAGE':
      return 'Image refusée : utilisez une photo JPEG ou PNG.';
    case 'IMAGE_TOO_LARGE':
      return 'L\'image dépasse 5 Mo.';
    case 'CANNOT_FAVORITE_OWN':
      return 'Vous ne pouvez pas mettre votre propre recette en favori.';
    case 'CANNOT_REPORT_OWN':
      return 'Vous ne pouvez pas signaler votre propre commentaire.';
    case 'ALREADY_REPORTED':
      return 'Vous avez déjà signalé ce commentaire.';
    case 'PROFILE_NOT_FOUND':
      return 'Profil introuvable.';
    case 'NOT_FOUND':
      return 'Élément introuvable.';
    case 'ADMIN_REQUIRED':
      return 'Cette action est réservée aux administrateurs.';
    case 'CANNOT_TARGET_SELF':
      return 'Vous ne pouvez pas agir sur votre propre compte.';
    case 'CANNOT_DELETE_ADMIN':
      return 'Retirez d\'abord le rôle administrateur de ce compte.';
    case 'INVALID_DECISION':
    case 'INVALID_STATUS':
      return 'Décision non valide.';
    case 'VALIDATION_FAILED':
      return 'Vérifiez les champs du formulaire.';
    default:
      return 'Une erreur est survenue. Réessayez.';
  }
}
