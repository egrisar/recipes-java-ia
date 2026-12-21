# Application de recettes

Carnet de recettes personnel enrichi par une communauté de partage.

- **Web** : Angular 22 (`apps/web`)
- **Android** : Ionic 9 + Capacitor 8 (`apps/mobile`), Android uniquement
- **Backend** : Java 25 LTS, Spring Boot 4.2 (`backend`), API REST `/api/v1`
- **Base de données** : PostgreSQL

## Structure

```text
apps/web/          Application Angular
apps/mobile/       Application Ionic + Capacitor (Android)
backend/           API Spring Boot (Maven)
contracts/         Contrat OpenAPI généré depuis le backend
docs/cadrage/      Dossier de cadrage et livrables du lot 0
docs/decisions/    ADR (décisions d'architecture)
infrastructure/    Docker Compose local et déploiement
.github/workflows/ CI GitHub Actions
```

## Documentation

- Dossier de cadrage : `docs/cadrage/`
- Registre des décisions : `docs/cadrage/lot0/00_registre_decisions.md`
- Décisions d'architecture : `docs/decisions/`

## Démarrage

Les instructions de démarrage seront complétées à la fin du lot 1 (étape 7).

## Règles

- Aucun secret dans le dépôt. Les valeurs locales figurent dans `.env.example`.
- Pas de code sans plan validé pour le lot en cours.
