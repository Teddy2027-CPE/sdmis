# Consignes : `frontend/`

## Commandes

- Installer : `npm ci`
- Lancer en local : `npm start`
- Tests unitaires : `npm test` (Vitest)
- Tests de bout en bout : Playwright, pas encore en place
- Construire : `npm run build`
- Contrôler le code (oxlint, `.oxlintrc.json`) et mettre en forme : `npm run lint`, `npm run format`

## Règles

- Composants, noms et styles : `docs/architecture.md` §6.
- **Nouvelle page** : une entrée dans `core/navigation/navigation.ts` (chemin, icône, rôles) et sa route dans `app.routes.ts`. Pour une page encore vide, remplace `upcomingPage(...)` par `page(...)`.
- **DTO Zod obligatoires, sans exception** : toute donnée qui entre ou sort de l'application passe par un schéma Zod (réponse, corps et paramètres d'une requête, message WebSocket, `config.json`, jeton, stockage du navigateur). Le type vient du schéma (`zod.infer`), jamais d'une `interface` écrite à côté ni d'un `as`.
  - **Où** : `<sujet>.dto.ts`, dans le dossier du sujet. Importer avec `import * as zod from 'zod'`.
  - **Temps réel** : `RealtimeService.watch(sujet, schéma)` (`core/realtime/`) ; `followSnapshot` combine le chargement par l'API et les messages. Exemple : `vehicle-store.ts`.
  - **Appel HTTP** : `DtoHttpClient` (`core/api/`), avec l'adresse `apiUrl` de `RUNTIME_CONFIG`. Le jeton et la langue sont ajoutés tout seuls. oxlint refuse `HttpClient` hors de `core/api/`, et `fetch` ou `WebSocket` hors de `core/`.
  - **Réponse vide** (`204`) : `emptySchema`. **Erreur de l'API** : `readProblem`. **Autre source** : `parseDto`.
  - **Statut reçu** : `zod.enum([...]).or(zod.string())`, car un statut inconnu s'affiche tel quel, sans planter (`contrat/statuses.md`).
- **Couleur, taille, espacement** : une variable de `styles/tokens.css`, jamais une valeur en dur dans une page. Icône : `shared/ui/icon/icons.ts`. **Thèmes clair et sombre** : chaque couleur donne ses deux valeurs avec `light-dark(clair, sombre)`, sauf celles du menu. Texte ou icône sur `--action` : `--on-action`. Le fond de carte a ses propres couleurs (`flat-background-style.ts`).
- **Liste d'options** : `app-select`, jamais la balise `<select>`, que le navigateur affiche à son propre style. **Menu d'actions** : `appMenu` et `appMenuItem` (`shared/ui/menu/`), sur un bouton `cdkMenuTriggerFor`.
- **Infobulle** : `[appTooltip]`, jamais l'attribut `title`. Elle donne aussi son nom à un bouton sans texte : pas d'`aria-label` en plus. Réserve-la à ce qui n'a pas de texte visible, elle n'apparaît pas au doigt.
- **Tests** : `provideTestTranslations()` fait échouer un test si un texte manque, `provideFakeKeycloak()` simule la connexion.
- **Aucun texte en dur dans un composant**, y compris `aria-label`, `appTooltip` et `placeholder` : une clé dans `fr.json` **et** `en.json` (`docs/architecture.md` §2). Envoie la langue choisie dans `Accept-Language`.
- Le front ne parle au système **que par l'API** (`/api/v1`) et le WebSocket STOMP. Aucune logique métier qui dupliquerait le backend (par exemple le choix des véhicules).
- Les dates arrivent en UTC ; convertis en heure de Paris **uniquement à l'affichage**.
- Coordonnées en `{ lat, lon }` (WGS84). Attention : Leaflet attend `[lat, lon]`, GeoJSON `[lon, lat]`.
- Les erreurs de l'API suivent la RFC 9457 : affiche `title` / `detail`, et les erreurs de champ de `errors`.
- Un `409 Conflict` signifie qu'une autre personne a modifié la ressource : recharge-la et préviens l'utilisateur, ne réessaie pas en aveugle.
- Rôles Keycloak : `operator`, `administrator`. Masque dans l'interface ce que le rôle n'autorise pas, mais ne compte pas dessus pour la sécurité (le backend vérifie).
