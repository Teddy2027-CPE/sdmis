# Consignes : `mobile/`

## Commandes (une fois le projet Gradle créé)

- Tests : `./gradlew check`
- Construire l'APK : `./gradlew assembleDebug`

## Règles

- **App Terrain : 100 % radio.** Elle n'appelle jamais l'API directement.
- **App Pompier : 100 % HTTPS.** Chaque `POST` porte un en-tête `Idempotency-Key` (UUID généré une fois par action, réutilisé à chaque renvoi).
- Les routes et leurs formats sont définis dans `contrat/openapi.yaml` : ne t'en écarte pas, demande une modification du contrat.
- Le codec Kotlin des trames se teste avec les vecteurs de `contrat/frames.json`.
- Notifications : Firebase Cloud Messaging. La notification ne contient qu'un type et un identifiant ; l'app récupère le détail par l'API.
- **Aucun texte en dur** : chaque texte existe en français et en anglais dans les fichiers de ressources, notifications comprises (`docs/architecture.md` §2).
- Android uniquement (pas d'iOS).
