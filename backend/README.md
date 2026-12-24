# Backend — API recettes

Spring Boot 4.2, Java 25, Maven, PostgreSQL.

## Prérequis

- JDK 25
- Maven 3.9 ou plus
- Docker (tests d'intégration Testcontainers et base locale)

## Configuration

Variables d'environnement lues par `application.yml` (valeurs par défaut pour le développement) :

| Variable | Défaut | Rôle |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/recettes` | URL JDBC |
| `DB_USERNAME` | `recettes` | Utilisateur PostgreSQL |
| `DB_PASSWORD` | vide | Mot de passe PostgreSQL |
| `SERVER_PORT` | `8080` | Port HTTP |
| `APP_JWT_SECRET` | **obligatoire** | Clé de signature des JWT, au moins 32 caractères |
| `MAIL_HOST` / `MAIL_PORT` | `localhost` / `1025` | Serveur SMTP (Mailpit en local) |
| `AUTH_COOKIE_SECURE` | `true` | Cookie du refresh token en HTTPS uniquement |
| `APP_MEDIA_DIR` | `./data/media` | Dossier de stockage local des photos |
| `APP_WEB_BASE_URL` | `http://localhost:4200` | Base des liens envoyés par e-mail (réinitialisation) |
| `ADMIN_BOOTSTRAP_EMAIL` | vide | Compte qui reçoit le rôle ADMIN au démarrage, s'il existe |
| `APP_CORS_ALLOWED_ORIGINS` | `https://localhost,http://localhost:4200` | Origines autorisées |

Avant de lancer l'application, exportez la clé JWT (valeur de développement dans `.env.example`) :

```bash
export APP_JWT_SECRET=change-me-local-only-min-32-characters
```

Aucun secret n'est committé. Le fichier `.env.example` à la racine liste les valeurs de développement.

## Commandes

```bash
cd backend
mvn verify          # compilation, tests unitaires et d'intégration
mvn spring-boot:run # démarrage local (PostgreSQL requis)
```

## Routes du lot 1

| Méthode | Chemin | Rôle |
|---|---|---|
| GET | `/api/v1/health` | État du service |
| GET | `/api/v1/ping` | Route de test |
| POST | `/api/v1/ping` | Écho validé (`{"message": "..."}`) |
| POST | `/api/v1/auth/register` | Inscription (202, même réponse si l'e-mail existe) |
| POST | `/api/v1/auth/verify-email` | Vérification par code à 6 chiffres (204) |
| POST | `/api/v1/auth/login` | Connexion (200). `client: WEB` place le refresh token dans un cookie HttpOnly |
| POST | `/api/v1/auth/refresh` | Rotation du refresh token (cookie ou corps `refreshToken`) |
| POST | `/api/v1/auth/logout` | Révocation de la session (204) |
| POST | `/api/v1/auth/resend-verification` | Renvoi du code (202, réponse identique) |
| POST | `/api/v1/auth/restore-account` | Annule une suppression en attente (204) |
| POST | `/api/v1/auth/forgot-password` | Lien de réinitialisation par e-mail (202, réponse identique) |
| POST | `/api/v1/auth/reset-password` | Nouveau mot de passe, révoque toutes les sessions (204) |
| GET | `/api/v1/users/me` | Profil de l'utilisateur connecté (token Bearer requis) |
| PUT | `/api/v1/users/me/profile` | Pseudo et biographie (compte vérifié requis, 409 si pseudo pris) |
| DELETE | `/api/v1/users/me` | Suppression différée de 30 jours (mot de passe requis, 202) |
| GET | `/api/v1/profiles/{pseudo}` | Profil public (sans authentification) |
| GET | `/api/v1/categories` | Catégories actives (public) |
| GET | `/api/v1/ingredients?q=&limit=` | Ingrédients approuvés, plus les vôtres en attente (public, `q` insensible aux accents) |
| POST | `/api/v1/ingredients` | Proposer un ingrédient (compte vérifié) : 201 si créé, 200 si déjà disponible |
| GET | `/api/v1/units` | Unités visibles (public) |
| POST | `/api/v1/recipes` | Créer une recette privée (201). Compte connecté, vérifié ou non |
| GET | `/api/v1/recipes/mine` | Mes recettes, les plus récentes d'abord |
| GET | `/api/v1/recipes/{id}` | Ma recette (404 pour une recette d'un autre membre) |
| PUT | `/api/v1/recipes/{id}` | Remplacer le contenu de ma recette (ingrédients et étapes réordonnés) |
| DELETE | `/api/v1/recipes/{id}` | Supprimer ma recette (204) |
| PUT | `/api/v1/recipes/{id}/visibility` | Publier : `PRIVATE`, `UNLISTED` ou `PUBLIC` (publication exige un compte vérifié) |
| GET | `/api/v1/community/recipes/{id}` | Lecture communautaire : publique sans compte, non répertoriée pour les membres vérifiés, sinon 404 |
| GET | `/api/v1/community/recipes/search?...` | Recherche publique (recettes publiques uniquement, sans compte) |
| GET | `/api/v1/profiles/{pseudo}/recipes` | Recettes publiques d'un membre (404 si le profil n'existe pas) |
| GET | `/api/v1/community/recipes/{id}/comments` | Commentaires visibles d'une recette publique (sans compte) |
| POST | `/api/v1/community/recipes/{id}/comments` | Commenter une recette publique (compte vérifié, 201) |
| PUT | `/api/v1/community/comments/{id}` | Modifier mon commentaire |
| DELETE | `/api/v1/community/comments/{id}` | Supprimer mon commentaire (204, suppression logique) |
| PUT | `/api/v1/community/comments/{id}/hidden` | Propriétaire de la recette : masquer ou réafficher (`{"hidden": true}`) |
| POST | `/api/v1/community/comments/{id}/reports` | Signaler un commentaire : `SPAM`, `OFFENSIVE` ou `OTHER` (une fois par membre) |
| PUT | `/api/v1/community/recipes/{id}/favorite` | Mettre en favori une recette publique d'un autre membre (compte vérifié, 204) |
| DELETE | `/api/v1/community/recipes/{id}/favorite` | Retirer un favori (204) |
| GET | `/api/v1/favorites` | Mes favoris encore publics, les plus récents d'abord |
| GET | `/api/v1/recipes/{id}/pdf` | Export PDF A4 de ma recette (sans les notes personnelles) |
| GET | `/api/v1/recipes/search?q=&categoryId=&difficulty=&maxPreparationMinutes=&ingredientIds=&sort=&page=&size=` | Recherche dans mon carnet : nom sans accents, filtres, tri (`name`, `updated`, `servings`), pagination (50 max) |
| PUT | `/api/v1/recipes/{id}/photo` | Photo de recette (multipart `file`, JPEG ou PNG, 5 Mo max) |
| GET | `/api/v1/recipes/{id}/photo?size=thumb` | Photo de ma recette (`full` par défaut, `thumb` = 400 px) |
| DELETE | `/api/v1/recipes/{id}/photo` | Retirer la photo (204) |
| PUT | `/api/v1/users/me/profile/photo` | Photo de profil (exige un pseudo, 409 sinon) |
| DELETE | `/api/v1/users/me/profile/photo` | Retirer la photo de profil (204) |
| GET | `/api/v1/profiles/{pseudo}/photo` | Vignette publique du profil |
| GET | `/api/v1/countries` | Pays disponibles (public) |
| POST | `/api/v1/units` | Proposer une unité (compte vérifié) |

Durées : access token 15 minutes, refresh token 30 jours, code de vérification 15 minutes (5 tentatives), lien de réinitialisation 30 minutes, suppression différée 30 jours.

Limites de débit (en mémoire, par instance) : connexion 10 par e-mail sur 15 minutes ; inscription 50 par adresse IP par heure ; renvoi de code et mot de passe oublié 5 par e-mail par heure.

La purge des comptes en attente s'exécute chaque jour à 03:00.

Les erreurs suivent le format RFC 7807 avec un champ `code` stable.

La documentation OpenAPI est disponible sur `/v3/api-docs` lorsque l'application tourne. Le fichier `contracts/openapi.yaml` sera généré à partir de cette route.

## Régénérer le contrat OpenAPI

Le fichier `contracts/openapi.yaml` doit correspondre à l'application. Depuis `backend`, avec la base de `infrastructure/docker` démarrée :

```bash
mvn spring-boot:run &
sleep 25
curl -s http://localhost:8080/v3/api-docs.yaml -o ../contracts/openapi.yaml
kill %1
```

Comparez ensuite le fichier généré avec la version versionnée (`git diff contracts/openapi.yaml`) : les différences attendues sont l'ordre des clés et les descriptions, pas les chemins ni les schémas.

