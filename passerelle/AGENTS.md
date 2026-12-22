# Consignes : `passerelle/`

- **Python**, port série avec **pyserial** (choix M3). Ce dossier ne fait pas partie du projet Maven de `java/`.
- **Ne détient aucune clé radio et ne déchiffre rien** : les micro:bit chiffrent et déchiffrent (C23). Elle transmet les trames en clair telles quelles, **sans les décoder**.
- Montée : `POST /api/v1/passerelle/trames` avec `{ "trame": "<base64>", "recueLe": "<ISO 8601 UTC>" }` (C18). `recueLe` est l'heure de réception **radio**, conservée même si la trame attend dans le tampon ; l'horloge du PC doit être synchronisée (NTP). Descente : WebSocket ouvert par la passerelle, authentifié par jeton Keycloak (C19).
- **Tampon** si le backend est injoignable, renvoi dans l'ordre (M11). Le type de tampon (mémoire ou disque) n'est pas encore choisi : ne le choisis pas à la place de l'équipe.
- Les routes et formats sont dans `contrat/openapi.yaml` : ne t'en écarte pas, demande une modification du contrat.
- Le secret du client Keycloak `passerelle` vient du `.env`, jamais du code.
- Outil de test Python : à choisir par l'équipe (M23).
