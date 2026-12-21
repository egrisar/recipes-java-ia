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

