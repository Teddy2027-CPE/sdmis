# Consignes : `contrat/`

Ce dossier engage les deux équipes. Un changement ici casse potentiellement l'App Pompier, la passerelle, le firmware et le backend à la fois.

- **Modifie le contrat avant le code**, dans la même pull request que le code qui l'implémente.
- **Ne supprime ni ne renomme** une route, un champ ou un code statut utilisé par l'équipe Mobile. Ajoute plutôt un champ optionnel ; si une rupture est inévitable, signale-la au lieu de la faire.
- **Format des trames** (SFD §10.2) : type (1 octet), ID véhicule (2), numéro de séquence (2), longueur (1), données (≤ 24), CRC-16 (2). Types : `0x01` POSITION, `0x02` TÉLÉMÉTRIE, `0x03` STATUT, `0x10` ORDRE, `0x11` ANNULATION, `0x7F` ACK. Sur la radio : horodatage Unix, lat/lon × 10⁷ en entiers.
- **Avant de modifier un codec**, ajoute dans `trames.json` un vecteur qui couvre le cas. Ne modifie jamais un vecteur existant pour faire passer un test.
- Le chiffrement radio (taille de paquet, algorithme, nonce, clés) n'est pas encore tranché : ne l'invente pas, renvoie à `docs/choix-techniques.md` (C22 à C27).
- Conventions de l'API : voir le `AGENTS.md` racine (ISO 8601 UTC, WGS84, RFC 9457, `Idempotency-Key`).
