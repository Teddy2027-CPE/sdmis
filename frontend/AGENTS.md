# Consignes : `frontend/`

## Commandes (une fois le projet Angular créé)

- Installer : `npm ci`
- Lancer en local : `npm start`
- Tests unitaires : `npm test` (Vitest)
- Tests de bout en bout : Playwright
- Construire : `npm run build`
- Contrôler le code : `npx oxlint@1.100.0`, avec les règles de `.oxlintrc.json`

## Règles

- Composants, noms et styles : `docs/architecture.md` §6.
- **Aucun texte en dur dans un composant**, y compris `aria-label`, `title` et `placeholder` : une clé dans `fr.json` **et** `en.json` (`docs/architecture.md` §2). Envoie la langue choisie dans `Accept-Language`.
- Le front ne parle au système **que par l'API** (`/api/v1`) et le WebSocket STOMP. Aucune logique métier qui dupliquerait le backend (par exemple le choix des véhicules).
- Les dates arrivent en UTC ; convertis en heure de Paris **uniquement à l'affichage**.
- Coordonnées en `{ lat, lon }` (WGS84). Attention : Leaflet attend `[lat, lon]`, GeoJSON `[lon, lat]`.
- Les erreurs de l'API suivent la RFC 9457 : affiche `title` / `detail`, et les erreurs de champ de `errors`.
- Un `409 Conflict` signifie qu'une autre personne a modifié la ressource : recharge-la et préviens l'utilisateur, ne réessaie pas en aveugle.
- Rôles Keycloak : `operator`, `administrator`. Masque dans l'interface ce que le rôle n'autorise pas, mais ne compte pas dessus pour la sécurité (le backend vérifie).
