# Consignes : `iot/`

- **Format des trames** : voir `contrat/AGENTS.md` et SFD §10.2. Le codec se teste avec les vecteurs de `contrat/trames.json`. Liaison série, paramètres radio et acquittement : `contrat/radio.md`.
- **Le chiffrement se fait ici**, sur les micro:bit. Ni l'App Terrain, ni la passerelle, ni le backend ne détiennent les clés radio.
- **Chiffrement décidé le 11/12** (`docs/choix-techniques.md`, C22 à C27, et `docs/STG.md` §4.3) :
  - paquet radio configuré à **40 octets** sur tous les micro:bit : 18 octets d'en-tête et d'étiquette, **22 octets de données au plus** ;
  - **AES-128-CCM**, par l'accélération matérielle via le module C maison ;
  - nonce : ID radio (en clair), sens, n° de séquence et horodatage ; il ne doit jamais se répéter avec la même clé ;
  - **une clé par véhicule, dérivée de la clé maître** ; le micro:bit serveur retrouve la clé grâce à l'ID radio en clair dans l'en-tête.
- **Renvoi ou rejeu** (`docs/STG.md` §4.4) : un renvoi garde le même n° de séquence mais doit être **rechiffré** avec un nouvel horodatage d'émission, sinon il est identique à un rejeu. Ce point est une proposition à confirmer par Théo.
- Le micro:bit a très peu de mémoire : pas d'allocation dans les boucles d'émission et de réception, pas de bibliothèque lourde.
- Fiabilité : un ACK est attendu ; sans réponse, renvoi jusqu'à 3 fois toutes les 2 s. Le numéro de séquence permet au backend d'écarter les doublons.
- **Simulateur de camions** : il passe par le micro:bit dédié et la radio, jamais par la passerelle ni par l'API. Chaque véhicule simulé a son ID radio et sa clé dérivée, comme un vrai véhicule.
- Aucune clé dans le code : elle est injectée au flashage et n'est jamais versionnée.
