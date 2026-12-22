# Firmware des micro:bit

Les micro:bit forment la liaison radio entre les véhicules (App Terrain) et la passerelle reliée au backend. Le chiffrement radio est fait sur les cartes.

MicroPython, avec un module maison en C qui utilise l'accélération matérielle AES de la carte (choix M4 et C24).

## Les trois micro:bit

| micro:bit | Relié à | Rôle |
| --- | --- | --- |
| Embarqué | App Terrain du véhicule réel (série) | Chiffre et émet les trames du véhicule, déchiffre les ordres reçus |
| Serveur | Passerelle (série) | Déchiffre les trames reçues, chiffre les ordres et les ACK à émettre ; dérive la clé de chaque véhicule depuis la clé maître |
| Dédié à la simulation | Simulateur de camions (série) | Chiffre et émet les trames de **tous** les véhicules simulés, chacun avec sa propre clé |

## Simulateur de camions

Programme sur PC, relié en série au micro:bit dédié, qui **simule plusieurs véhicules** à la fois (UC16, décision du 11/12) : positions toutes les 10 s, trajets, réception et acquittement des ordres de mission, statuts en route, sur place, fin. Ses trames suivent la même chaîne qu'un vrai véhicule : le backend ne fait pas la différence. Réalisé par Théo Bazin. Langage et emplacement du code à choisir.
