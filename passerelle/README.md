# Passerelle radio ↔ API

Programme **Python** qui tourne sur le PC relié au micro:bit serveur (choix M3, décidé le 11/12). Il relaie les trames entre la radio et le backend :

- **montée** : lit les trames en clair sur la liaison série (pyserial), déjà déchiffrées par le micro:bit serveur, et les envoie au backend en HTTPS (`POST /api/v1/passerelle/trames`, trame en base64) ;
- **descente** : reçoit du backend, par un WebSocket qu'elle ouvre elle-même, les ORDRE DE MISSION, ANNULATION et ACK à émettre, et les écrit sur la liaison série ;
- **tampon** : garde les trames reçues quand l'API est injoignable, et les renvoie dans l'ordre à son retour (M11).

Authentification Keycloak par client credentials (client `passerelle`, C32). Détails des échanges : `docs/STG.md` §3.6.
