# ADR-004 — Stratégie d'authentification (prévue, implémentée au lot 2)

Statut : Accepté dans son principe (validé le 21 décembre 2026)

## Décision
- Access token JWT de courte durée (15 minutes).
- Refresh token opaque, à rotation à chaque utilisation.
- Web : refresh token dans un cookie HttpOnly, Secure, SameSite, avec protection CSRF.
- Android : refresh token dans un stockage sécurisé natif.
- Les mots de passe sont hachés avec un algorithme adapté (Argon2 ou BCrypt).

## Conséquences
La stratégie détaillée (durées, rotation, révocation) sera précisée dans le lot 2.
