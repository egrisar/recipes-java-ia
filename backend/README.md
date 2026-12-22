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
| GET | `/api/v1/users/me` | Profil de l'utilisateur connecté (token Bearer requis) |

Durées : access token 15 minutes, refresh token 30 jours, code de vérification 15 minutes (5 tentatives).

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

