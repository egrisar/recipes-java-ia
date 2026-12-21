# Infrastructure locale

Services de développement du lot 1 : PostgreSQL et Mailpit (e-mails de test).

Le stockage des images (MinIO ou équivalent) n'est pas inclus : il sera ajouté au lot 3, avec une image dont la disponibilité aura été vérifiée à ce moment-là.

## Démarrage

Depuis `infrastructure/docker` :

```bash
docker compose --env-file ../../.env up -d postgres mailpit
docker compose ps
```

Attendez que `postgres` soit `healthy`.

Sans fichier `.env`, les valeurs par défaut du `docker-compose.yml` sont utilisées. Ne les réutilisez jamais en production.

## Accès

| Service | Adresse | Usage |
|---|---|---|
| PostgreSQL | `localhost:5432` | base `recettes`, utilisateur `recettes` |
| Mailpit SMTP | `localhost:1025` | envoi des e-mails de test |
| Mailpit interface | `http://localhost:8025` | lecture des e-mails envoyés |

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

- Le tag `axllent/mailpit:latest` est à figer sur une version précise avant la mise en production.
- Les données PostgreSQL sont conservées dans le volume `postgres-data`.
