# ADR-002 — Monorepo sans Nx

Statut : Accepté (validé le 21 décembre 2026)

## Contexte
Le dépôt contient une application Angular, une application Ionic, un backend Java et des contrats partagés.

## Décision
Un monorepo sans Nx. Les composants sont organisés par dossier (`apps/web`, `apps/mobile`, `backend`, `contracts`).

## Raisons
- Périmètre réduit : deux clients et un backend.
- Moins d'outillage à maintenir.
- Nx reste envisageable plus tard si la complexité augmente.

## Conséquences
- Les scripts de build et de test sont définis dans chaque composant, avec une orchestration minimale via la CI.
