# ADR-001 — Versions des composants

Statut : Accepté (validé le 21 décembre 2026)

## Contexte
Le lot 1 nécessite de figer les versions de la stack. Elles évoluent rapidement et doivent être vérifiées à la date d'initialisation.

## Décision

| Composant | Version |
|---|---|
| Java | 25 (LTS) |
| Spring Boot | 4.2.x (dernier patch à la date d'installation) |
| Angular | 22.2.x |
| Ionic Angular | 9.0.x |
| Capacitor | 8.x |
| Node.js | LTS en vigueur, compatible Angular 22 et Ionic 9 |
| Maven | Stable la plus récente |
| PostgreSQL | Version majeure supportée la plus récente |

Les numéros exacts de patch seront fixés à l'installation et consignés dans ce fichier.

## Points à vérifier
- Compatibilité Java 25 et Spring Boot 4.2.
- Compatibilité Node.js avec Angular 22 et Ionic 9.

## Conséquences
- Les versions de Ionic 8 et Angular 21 sont exclues, car en fin de support.
