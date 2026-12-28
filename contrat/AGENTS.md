# Consignes : `contrat/`

Ce dossier engage les deux équipes. Un changement ici casse potentiellement l'App Pompier, la passerelle, le firmware et le backend à la fois.

- **Modifie le contrat avant le code**, dans la même pull request que le code qui l'implémente.
- **Ne supprime ni ne renomme** une route, un champ ou un code statut utilisé par l'équipe Mobile. Ajoute plutôt un champ optionnel ; si une rupture est inévitable, signale-la au lieu de la faire.
- **Format des trames en clair** (SFD §10.2) : type (1 octet), ID radio (2), numéro de séquence (2), longueur (1), données, CRC-16 (2). Sur la radio, les données sont limitées à **22 octets** (paquet de 40 octets, C22). Le CRC-16 reste dans la trame en clair mais ne passe pas par la radio. Encodage, CRC, liaison série et acquittement : `radio.md`. Types : `0x01` POSITION, `0x02` TÉLÉMÉTRIE, `0x03` STATUT, `0x10` ORDRE DE MISSION, `0x11` ANNULATION, `0x7F` ACK. Sur la radio : horodatage Unix, lat/lon × 10⁷ en entiers.
- **Avant de modifier un codec**, ajoute dans `trames.json` un vecteur qui couvre le cas. Ne modifie jamais un vecteur existant pour faire passer un test.
- Le chiffrement radio est décidé (`docs/choix-techniques.md` C22 à C27, `docs/STG.md` §4.3) et se fait **sur les micro:bit** : les trames de ce contrat et de `trames.json` sont **en clair**, sans nonce ni étiquette.
- **Après une modification de `openapi.yaml`** : `npx @redocly/cli lint contrat/openapi.yaml`, et un exemple par réponse.
- Conventions de l'API : voir le `AGENTS.md` racine (ISO 8601 UTC, WGS84, RFC 9457, `Idempotency-Key`).
