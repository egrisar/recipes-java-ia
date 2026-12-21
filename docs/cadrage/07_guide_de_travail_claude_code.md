# 7. Guide de travail pour Claude Code

## 7.1 Contexte et objectif

Tu interviens sur un nouveau projet d'application de recettes Web et Android.

Lis intégralement les documents du dossier `docs/cadrage/` (ou leur emplacement réel dans le dépôt) avant toute proposition technique.

Le produit est un carnet de recettes personnel enrichi par une communauté de partage.

Stack cible :
- PostgreSQL
- Java / Spring Boot
- Angular Web
- Ionic Angular + Capacitor Android
- API REST / JSON

Les décisions fonctionnelles validées sont décrites dans `01_vision_et_decisions.md` et `02_specifications_fonctionnelles.md`. Le découpage est décrit dans `05_decoupage_en_lots.md`.

## 7.2 Limite impérative concernant les anciens projets

**Tu n'as pas accès à l'ancien projet Symfony et tu ne dois pas supposer qu'il est disponible.**

- Ne tente pas d'accéder au dépôt GitHub `recipes_symfony`.
- Ne cherche pas à analyser ou récupérer l'ancien code.
- Ne fais aucune référence à une migration depuis Symfony, sauf si le propriétaire du projet fournit ultérieurement des éléments précis.
- Considère le présent dépôt comme la base autonome du nouveau projet.
- Ne crée pas de section d'audit Symfony ou de migration Symfony dans la documentation.

## 7.3 Méthode de travail obligatoire

Pour chaque lot :
1. Lire les spécifications applicables.
2. Identifier les dépendances et les décisions non arbitrées.
3. Présenter un plan technique détaillé et les fichiers qui seront créés/modifiés.
4. Présenter les critères d'acceptation et les tests.
5. Attendre validation explicite avant les modifications structurantes.
6. Développer par petites fonctionnalités cohérentes.
7. Ajouter les tests correspondants.
8. Exécuter les tests et signaler les résultats réels.
9. Mettre à jour la documentation.
10. Présenter un bilan du lot et les éventuels points bloquants.

Ne jamais déclarer un test réussi s'il n'a pas été exécuté.

## 7.4 Règles de conception

- Le backend est la source de vérité.
- Toute autorisation est vérifiée côté serveur.
- Ne jamais exposer l'e-mail dans les endpoints publics.
- Respecter strictement les visibilités privée, publique et non répertoriée.
- Un favori n'est pas une copie de recette.
- Les notes personnelles sont privées.
- Une recette personnelle préférée doit appartenir à l'utilisateur.
- Les quantités ne sont pas recalculées selon le nombre de personnes.
- Pas de notifications, étoiles, import, liste de courses ou fonctions sociales hors périmètre dans la première version.
- Le mode hors connexion Android est en lecture seule.
- Toute nouvelle décision produit doit être proposée et validée avant d'être implémentée.

## 7.5 Qualité attendue

- Code lisible, modulaire et maintenable.
- Validation côté client et serveur.
- Migrations de base de données versionnées.
- Tests unitaires et d'intégration.
- Contrats API documentés.
- Gestion cohérente des erreurs.
- Pas de secrets dans le dépôt.
- Documentation des décisions techniques.
- Accessibilité et responsive design prises en compte.
- Pas de sur-ingénierie ni d'ajout de dépendances sans justification.

## 7.6 Prompt initial à utiliser

> Lis intégralement le dossier de cadrage de l'application de recettes.
>
> Tu travailles sur un nouveau projet autonome. Tu n'as pas accès à l'ancien projet Symfony et tu ne dois pas chercher à le consulter ni à en faire l'audit.
>
> Ne modifie aucun fichier et ne lance aucun développement pour le moment.
>
> Commence par :
> 1. résumer la vision et les fonctionnalités retenues ;
> 2. relever les contradictions éventuelles entre les documents ;
> 3. lister les décisions encore ouvertes, en distinguant celles qui bloquent le démarrage ;
> 4. proposer une architecture technique détaillée conforme à la stack retenue ;
> 5. proposer le backlog détaillé du lot 0 ;
> 6. proposer les critères de validation du lot 0.
>
> Ne transforme pas les recommandations en décisions acquises. Pose les questions nécessaires et attends validation avant toute modification du code.
