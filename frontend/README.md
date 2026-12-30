# App QG

Application web des opérateurs du centre de traitement : déclaration des incidents, validation des propositions, suivi des véhicules sur la carte.

Angular, carte à plat avec Leaflet et vue 3D avec CesiumJS, géocodage par l'API Adresse (BAN). Temps réel par WebSocket + STOMP. Authentification Keycloak (code d'autorisation + PKCE).

## Lancer sur son poste

1. Démarrer la base et Keycloak : [`infra/README.md`](../infra/README.md).
2. Démarrer l'API : [`java/backend/README.md`](../java/backend/README.md).
3. Dans `frontend/` : `npm ci`, puis `npm start`.
4. Ouvrir `http://localhost:4200` et se connecter avec `demo-operator`, mot de passe `local-password`.

Il faut Node 24. Un compte créé à la main dans Keycloak peut se connecter, mais l'API le refuse (`ACCOUNT_NOT_PROVISIONED`) : il n'est pas dans sa base.

## Adresses de l'API et de Keycloak

Elles sont dans `public/config.json`, lu au démarrage : la même version de l'application sert partout, on ne change que ce fichier.

## Carte

`shared/domain/map/` : `CityMap` affiche une `MapSurface`, soit `FlatMap` (Leaflet, fond OpenFreeMap), soit `CityScene` (CesiumJS, photomaillage de la Métropole de Lyon). Un repère ajouté avec `app-map-marker` marche dans les deux.

- Le moteur 3D (1 Mo compressé) n'est téléchargé qu'au clic sur « Vue 3D ». Une vue charge ensuite 50 à 200 Mo de photos.
- Le navigateur doit joindre `tiles.openfreemap.org` et `data.grandlyon.com`. Si la 3D ne s'ouvre pas, la carte à plat reste en place.
- Sans WebGL, le fond à plat revient aux images d'OpenStreetMap.

## Où se trouve quoi

| Dossier | Contenu |
| --- | --- |
| `src/i18n/` | Textes en français et en anglais |
| `src/styles/` | Couleurs, tailles, espacements et styles de base |
| `src/app/core/` | Connexion, langue, appels à l'API, temps réel, menu |
| `src/app/**/*.dto.ts` | Schémas Zod des données échangées |
| `src/app/layout/` | Cadre de l'écran : menu, heure, compte |
| `src/app/shared/` | Composants réutilisables |
| `src/app/features/` | Pages |
