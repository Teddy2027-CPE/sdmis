# Consignes : `iot/`

- **Format des trames** : voir `contrat/AGENTS.md` et SFD §10.2. Le codec se teste avec les vecteurs de `contrat/trames.json`.
- **Le chiffrement se fait ici**, sur les micro:bit. Ni l'App Terrain, ni la passerelle, ni le backend ne détiennent les clés radio.
- Le paramétrage du chiffrement (taille de paquet, algorithme, nonce, gestion des clés) n'est pas encore tranché (`docs/choix-techniques.md`, C22 à C27) : ne fais pas de choix à la place de l'équipe.
- Le micro:bit a très peu de mémoire : pas d'allocation dans les boucles d'émission et de réception, pas de bibliothèque lourde.
- Fiabilité : un ACK est attendu ; sans réponse, renvoi jusqu'à 3 fois toutes les 2 s. Le numéro de séquence permet au backend d'écarter les doublons.
- Aucune clé dans le code : elle est injectée au flashage et n'est jamais versionnée.
