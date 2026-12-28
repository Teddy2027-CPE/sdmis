# Trames radio et liaison série

Complète le SFD §10.2, qui définit les trames et leur contenu. Ce document fixe ce qu'il faut savoir en plus pour écrire un codec ou brancher deux programmes. Les trames de test sont dans [`frames.json`](frames.json).

**🤝 Proposition de l'équipe Web, à valider par Théo Bazin (équipe IoT)** (issue #33).

## 1. Qui voit quoi

```mermaid
flowchart LR
    T["App Terrain ou<br/>simulateur de camions"] <-->|"série : trame en clair"| E["micro:bit<br/>du véhicule"]
    E <-->|"radio : trame chiffrée"| S["micro:bit<br/>serveur"]
    S <-->|"série : trame en clair"| P["Passerelle"]
    P <-->|"HTTPS et WebSocket :<br/>trame en clair, base64"| B["Backend"]
```

La trame en clair est **la même** partout, de l'App Terrain au backend. Seuls les micro:bit chiffrent et déchiffrent.

## 2. Encodage

- **Entiers en gros-boutiste** (octet de poids fort en premier), comme dans l'exemple du SFD.
- **Signés** (complément à deux) : latitude, longitude, valeur d'un capteur. Tous les autres sont non signés.
- **Latitude et longitude** : degrés × 10⁷, arrondis à l'entier le plus proche. Latitude d'abord.
- **Vitesse** : km/h, plafonnée à 255.
- **Cap** : degrés divisés par 2, arrondi vers le bas. Octet de 0 à 179 ; 360° s'écrit 0.
- **Horodatage** : secondes Unix, UTC.
- **ID radio** : de 1 à 65534. `0` et `65535` ne sont pas attribuables (`docs/schema-base-de-donnees.md`, `vehicle.radio_id`).
- **Numéro de séquence** : un compteur par véhicule **et par sens**, qui revient à 0 après 65535. Un ACK prend un nouveau numéro dans le compteur de celui qui l'envoie.
- **Numéro radio d'intervention** : recopié de l'ORDRE DE MISSION. `0` dans un STATUT 4 ou 5 envoyé hors intervention.

### CRC-16

**Gardé dans la trame en clair.** Il détecte les erreurs sur la liaison série, que le chiffrement radio ne protège pas.

| Paramètre | Valeur |
| --- | --- |
| Variante | CRC-16/CCITT-FALSE (aussi appelée CRC-16/IBM-3740) |
| Polynôme | `0x1021` |
| Valeur initiale | `0xFFFF` |
| Inversion des bits, XOR final | Aucun |
| Portée | Tous les octets de la trame, sauf les 2 du CRC |
| Contrôle | Le texte `123456789` donne `0x29B1` |

En Python : `binascii.crc_hqx(octets, 0xFFFF)`.

**Il ne passe pas par la radio** : le micro:bit qui émet le vérifie puis l'enlève, celui qui reçoit le recalcule. L'étiquette AES-CCM protège déjà le trajet radio, et le paquet de 40 octets ne laisse pas la place pour les deux.

### Contrôles à la lecture

Dans cet ordre ; la première erreur l'emporte. Les noms sont ceux du champ `error` de `frames.json`.

| Contrôle | Erreur |
| --- | --- |
| Entre 8 et 30 octets | `INVALID_SIZE` |
| L'octet « longueur » correspond au nombre d'octets de données | `INVALID_LENGTH` |
| CRC correct | `INVALID_CRC` |
| Type connu | `UNKNOWN_TYPE` |
| Longueur attendue pour ce type (TÉLÉMÉTRIE : 4 + 3 par mesure, 1 à 6 mesures) | `INVALID_LENGTH` |
| Valeurs dans leurs bornes : ID radio, latitude, longitude, cap, code statut, gravité | `INVALID_VALUE` |

Une trame en erreur est ignorée et n'est **pas** acquittée. Un code de capteur ou de type d'incident inconnu n'est pas une erreur : l'administrateur peut en ajouter.

### Noms dans le code

| Code | Trame | Nom dans le code et `frames.json` |
| --- | --- | --- |
| `0x01` | POSITION | `POSITION` |
| `0x02` | TÉLÉMÉTRIE | `TELEMETRY` |
| `0x03` | STATUT | `STATUS` |
| `0x10` | ORDRE DE MISSION | `MISSION_ORDER` |
| `0x11` | ANNULATION | `CANCELLATION` |
| `0x7F` | ACK | `ACK` |

## 3. Liaison série (choix M8)

**Une ligne de texte par trame, en hexadécimal.** Le même format sert aux trois liaisons : App Terrain, simulateur de camions, passerelle.

| Point | Valeur |
| --- | --- |
| Port | 115 200 bauds, 8 bits, sans parité, 1 bit d'arrêt, sans contrôle de flux |
| Émission | Hexadécimal en majuscules, sans espace, terminé par `\n` (`0x0A`) |
| Réception | Minuscules et `\r\n` acceptés |
| Longueur | 61 caractères au plus, `\n` compris |

| Début de ligne | Sens | Contenu |
| --- | --- | --- |
| Chiffre hexadécimal | Les deux | Une trame en clair |
| `@` | PC → micro:bit | Heure Unix sur 8 chiffres hexadécimaux, ex. `@6B1965E8`. À l'ouverture du port, puis toutes les 10 s |
| `#` | micro:bit → PC | Message de débogage, à journaliser |
| Autre | | Ligne ignorée |

Exemple, « sur place » du véhicule 42 :

```
03002A03F9076B1965E804D202F1BA
```

**Pourquoi pas des octets bruts ?**

- MicroPython arrête le programme quand il reçoit l'octet `0x03` sur la liaison USB, et c'est justement le code du type STATUT.
- Une ligne se lit à l'œil dans un terminal série, et la fin de ligne suffit pour se resynchroniser après une erreur.

**À respecter côté PC :** laisser au moins **50 ms** entre deux lignes. Le tampon série du micro:bit ne fait que 64 octets, soit une seule trame.

**L'heure (`@`)** sert au nonce (choix C26) : le micro:bit n'a pas d'horloge. Elle vient du GPS ou du PC côté véhicule, et du PC passerelle, synchronisé par NTP, côté serveur. Avant de l'avoir reçue, un micro:bit n'émet rien.

## 4. Paramètres radio (choix M7)

Les mêmes sur **tous** les micro:bit :

```python
radio.config(channel=80, group=18, power=7, data_rate=radio.RATE_1MBIT, length=40, queue=8)
```

| Paramètre | Valeur | Pourquoi |
| --- | --- | --- |
| Canal | 80 (2 480 MHz) | Au-dessus des canaux Wi-Fi les plus utilisés (1 à 11), qui s'arrêtent vers 2 473 MHz |
| Groupe | 18 | Séparé du groupe 0, celui par défaut des autres projets |
| Puissance | 7 (maximum) | Plusieurs pièces à traverser en démonstration |
| Débit | 1 Mbit/s | Meilleure portée que 2 Mbit/s, largement suffisant pour des trames de 40 octets |
| Longueur | 40 | Choix C22 |
| File | 8 | 3 par défaut : trop peu quand plusieurs véhicules émettent ensemble |

Le canal et le groupe ne sont pas des secrets : la protection vient du chiffrement. Si un essai sur place montre un canal encombré, on change la valeur ici et sur tous les micro:bit.

## 5. Acquittement et renvoi

| Trame | Acquittée ? | Renvoyée par |
| --- | --- | --- |
| POSITION, TÉLÉMÉTRIE | Non | Personne : la suivante la remplace |
| STATUT | Oui, par le backend | App Terrain ou simulateur de camions |
| ORDRE DE MISSION, ANNULATION | Oui, par l'App Terrain ou le simulateur | Passerelle, sur ordre du backend ([`messages.md`](messages.md)) |
| ACK | Non | Personne |

- Sans ACK au bout de **2 s**, la trame est renvoyée, **3 fois au plus** : 4 émissions en tout, et l'échec est signalé 8 s après la première.
- Un renvoi contient **les mêmes octets** en clair, numéro de séquence compris. Le micro:bit le rechiffre avec l'heure du moment (STG §4.4).
- Une trame déjà reçue (mêmes octets) n'est pas appliquée une seconde fois, mais elle est **réacquittée** : c'est l'ACK qui a pu se perdre.

## 6. Reste à Théo

Hors de ce contrat, car seuls les micro:bit sont concernés : disposition exacte des 18 octets d'en-tête et d'étiquette, dérivation des clés (C27), fenêtre anti-rejeu.
