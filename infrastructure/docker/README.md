# Infrastructure locale

Services de développement : PostgreSQL, MinIO (stockage des images) et Mailpit (e-mails de test).

## Démarrage

Depuis `infrastructure/docker` :

```bash
docker compose --env-file ../../.env up -d
docker compose ps
```

Sans fichier `.env`, les valeurs par défaut du `docker-compose.yml` sont utilisées. Ne les réutilisez jamais en production.

## Accès

| Service | Adresse | Usage |
|---|---|---|
| PostgreSQL | `localhost:5432` | base `recettes`, utilisateur `recettes` |
| MinIO API | `http://localhost:9000` | stockage objet compatible S3 |
| MinIO console | `http://localhost:9001` | interface web, identifiants MinIO |
| Mailpit SMTP | `localhost:1025` | envoi des e-mails de test |
| Mailpit interface | `http://localhost:8025` | lecture des e-mails envoyés |

Le bucket `recettes-images` est créé automatiquement par le service `minio-init`.

## Lien avec le backend

Le backend lit ses paramètres dans `backend/src/main/resources/application.yml` :

```bash
export DB_URL=jdbc:postgresql://localhost:5432/recettes
export DB_USERNAME=recettes
export DB_PASSWORD=change-me-local-only
cd ../../backend && mvn spring-boot:run
```

## Arrêt

```bash
docker compose down        # arrête les services, conserve les données
docker compose down -v     # arrête et supprime les données (irréversible)
```

## Remarques

- Le tag `minio/minio:latest` et les autres images `latest` sont à figer sur une version précise avant la mise en production.
- Les données sont conservées dans les volumes `postgres-data` et `minio-data`.
