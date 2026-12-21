# Lot 0 — Modèle de données détaillé, conventions API

Ce document précise le modèle conceptuel du dossier (section 4). Il reste à valider avant le lot 1, puis à traduire en migrations Flyway au lot 1 et au lot 3.

## 1. Conventions générales de base

- Clés primaires internes : `bigint` identity.
- Identifiants publics (recettes, liens, commentaires exposés) : `UUID` v4. Les liens partageables utilisent cet UUID, non devinable.
- Dates : `timestamptz` stocké en UTC, sérialisées en ISO 8601 avec offset.
- Noms de tables et colonnes en `snake_case`, tables au pluriel.
- Suppression logique des référentiels utilisés (colonne `active`), suppression physique interdite pour une ligne référencée.

## 2. Modèle de données

### users
- id, public_id (UUID), email (unique, citext), password_hash, email_verified_at, status (ACTIVE, DISABLED, DELETION_PENDING, DELETED), role (USER, ADMIN), created_at, updated_at, deleted_at.

### user_profiles
- user_id (PK, FK users), pseudo (unique, citext), biography (varchar 500, nullable), country_id (FK, nullable), profile_photo_key (nullable).
- Contrainte : pseudo non vide, longueur 3 à 30 caractères.

### countries
- id, code (ISO 3166-1 alpha-2, unique), name, active.

### recipes
- id, public_id (UUID, unique), owner_user_id (FK users, NOT NULL), title (varchar 150, NOT NULL), description (text, nullable), photo_key (nullable), preparation_minutes (int, nullable, >= 0), cooking_minutes (int, nullable, >= 0), resting_minutes (int, nullable, >= 0), servings (int, NOT NULL, > 0), difficulty (EASY, MEDIUM, HARD, NOT NULL), visibility (PRIVATE, UNLISTED, PUBLIC, NOT NULL, défaut PRIVATE), created_at, updated_at.
- Index : (visibility) partiel pour les recettes publiques ; index GIN trigramme sur title (pg_trgm) ; index sur owner_user_id.

### categories
- id, name (unique), description (nullable), illustration_key (nullable), active, sort_order.

### recipe_categories
- recipe_id, category_id, PK composite. Au moins une catégorie par recette, contrôlé côté service.

### ingredients
- id, name, normalized_name (unique, sans accents, minuscules), status (APPROVED, PENDING, REJECTED), active, created_by_user_id (FK users, nullable), created_at.
- Un ingrédient PENDING n'est visible que par son créateur et par les administrateurs (F1).

### units
- id, name (unique), symbol, status (APPROVED, PENDING, REJECTED), active, created_by_user_id (nullable).
- Même logique que ingredients (F2).

### recipe_ingredients
- id, recipe_id (FK recipes, cascade), ingredient_id (FK ingredients), quantity (numeric(10,3), nullable), unit_id (FK units, nullable), note (varchar 200, nullable), display_order (int, NOT NULL), unique (recipe_id, display_order).

### recipe_steps
- id, recipe_id (FK, cascade), instruction (text, NOT NULL), display_order (int), unique (recipe_id, display_order).

### favorites
- user_id, recipe_id, created_at. PK composite (user_id, recipe_id), une seule ligne par couple.
- Contrôle : recipe.visibility = PUBLIC et recipe.owner_user_id <> user_id (F19). Contrôle assuré par le service et vérifié par un test d'intégration.

### recipe_preferences
- user_id, recipe_id, created_at. PK composite. Contrôle : le propriétaire de la recette est l'utilisateur.

### personal_notes
- id, user_id, recipe_id, content (text, max 5000), created_at, updated_at. Unique (user_id, recipe_id) (F10).

### comments
- id, public_id (UUID), recipe_id, author_user_id, content (varchar 2000), status (VISIBLE, HIDDEN_BY_OWNER, HIDDEN_BY_ADMIN, DELETED), created_at, updated_at.
- Commentaire possible uniquement sur recette PUBLIC, contrôle au service.

### comment_reports
- id, comment_id, reporter_user_id, reason (enum), created_at. Unique (comment_id, reporter_user_id).

### audit_logs
- id, actor_user_id (nullable après suppression), action (varchar), target_type, target_id, metadata (jsonb, sans donnée personnelle), created_at.

## 3. Règles d'intégrité à porter en base ou en service

| Règle | Mise en œuvre |
|---|---|
| Une recette a un seul propriétaire | owner_user_id NOT NULL |
| Un favori unique par couple utilisateur / recette | PK composite |
| Une note par couple utilisateur / recette | Unique |
| Un favori ne vise pas une recette propre ni une recette non publique | Service + test d'intégration |
| Une préférée ne vise que les recettes propres | Service + test |
| Au moins une catégorie et un ingrédient à l'enregistrement | Service |
| Référentiel utilisé non supprimable | Clé étrangère + désactivation |

## 4. Conventions API REST

- Préfixe : `/api/v1`.
- Format : JSON, UTF-8.
- Ressources au pluriel, en minuscules : `/recipes`, `/recipes/{publicId}`, `/users/me`, `/admin/users`.
- Méthodes : GET (lecture), POST (création ou action), PUT (remplacement complet), PATCH (modification partielle), DELETE.
- Actions métier explicites : `POST /recipes/{id}/publish`, `POST /recipes/{id}/unpublish`, `PUT /recipes/{id}/favorite`, `DELETE /recipes/{id}/favorite`.
- Pagination : `?page=0&size=20`, réponse avec `content`, `page`, `size`, `totalElements`, `totalPages`.
- Tri : `?sort=title,asc`.
- Erreurs : format RFC 7807 Problem Details (`application/problem+json`), avec `type`, `title`, `status`, `detail`, `instance` et un code métier stable dans `code`.

### Statuts HTTP

| Cas | Statut |
|---|---|
| Succès lecture | 200 |
| Création | 201 avec en-tête Location |
| Suppression ou action sans contenu | 204 |
| Donnée invalide | 400 |
| Non authentifié | 401 |
| Authentifié mais non autorisé sur une ressource accessible | 403 |
| Ressource inexistante ou privée d'autrui | 404 |
| Conflit (doublon, état incompatible) | 409 |
| Compte non vérifié pour une action communautaire | 403 avec code `EMAIL_NOT_VERIFIED` |
| Limitation de débit | 429 |

## 5. Authentification côté API

- `POST /auth/register`, `POST /auth/verify-email`, `POST /auth/resend-verification`, `POST /auth/login`, `POST /auth/refresh`, `POST /auth/logout`, `POST /auth/password/forgot`, `POST /auth/password/reset`.
- Réponses de connexion : access token dans le corps JSON pour Android ; pour le Web, refresh token en cookie HttpOnly (T1).
- Limitation de débit sur login, register, resend-verification, forgot-password, comment.

## 6. Contrat OpenAPI

- Un fichier `openapi.yaml` est généré à partir du backend (springdoc) et versionné.
- Les clients Angular et Ionic génèrent leurs clients à partir de ce fichier, pour éviter les écarts.
- Toute modification d'API passe par une revue du fichier OpenAPI.
