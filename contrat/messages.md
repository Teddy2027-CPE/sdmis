# Messages hors API REST

`openapi.yaml` ne décrit que les requêtes HTTP. Ce document couvre les deux autres échanges : le WebSocket de la passerelle et les notifications des téléphones.

**🤝 Proposition de l'équipe Web, à valider par l'équipe Mobile** (issue #34).

## 1. WebSocket de la passerelle (choix C19)

Il ne sert qu'à la **descente** : ORDRE DE MISSION, ANNULATION et ACK à émettre. Les trames reçues par radio montent par `POST /api/v1/gateway/frames`.

| Point | Règle |
| --- | --- |
| Adresse | `wss://api.<domaine>/ws/gateway` |
| Ouverture | Par la passerelle, avec l'en-tête `Authorization: Bearer <token>` (client Keycloak `gateway`). Le jeton est vérifié à l'ouverture seulement |
| Refus | `401` sans jeton valide, `403` sans le rôle `gateway` |
| Maintien | Le backend envoie un *ping* WebSocket toutes les 30 s |
| Coupure | La passerelle rouvre la connexion après 1 s, puis 2, 4, 8… jusqu'à 30 s, avec un jeton valide |
| Doublon | Une seule passerelle à la fois : une nouvelle connexion ferme l'ancienne (code `4000`) |
| Format | JSON, un objet par message texte. Un `type` ou un champ inconnu est ignoré |

### Backend vers passerelle

**`SEND`** : envoyer cette trame au micro:bit serveur.

```json
{ "type": "SEND", "id": 512, "frame": "EAAqAAcMBNIBAhtGFpkC4U5yxmQ=", "retry": true }
```

| Champ | Sens |
| --- | --- |
| `id` | Identifiant de l'envoi, repris dans les autres messages. `null` pour un ACK |
| `frame` | Trame en clair, en base64 |
| `retry` | `true` pour ORDRE DE MISSION et ANNULATION : renvoyer toutes les 2 s, 3 fois au plus. `false` pour un ACK : une seule émission |

**`STOP`** : ne plus renvoyer cette trame, le véhicule l'a acquittée ou elle n'a plus d'objet.

```json
{ "type": "STOP", "id": 512 }
```

### Passerelle vers backend

**`RESULT`** : la passerelle a fini avec cette trame. Seulement pour celles qui ont un `id`.

```json
{ "type": "RESULT", "id": 512, "status": "STOPPED", "emissionCount": 2 }
```

| `status` | Sens |
| --- | --- |
| `STOPPED` | Arrêtée par un message `STOP` |
| `ABANDONED` | 4 émissions sans `STOP` : le QG est prévenu |

### Déroulé

```mermaid
sequenceDiagram
    participant B as Backend
    participant P as Passerelle
    participant V as Véhicule
    B->>P: SEND 512 (ORDRE DE MISSION)
    P->>V: trame
    Note over P,V: perdue
    P->>V: même trame, 2 s plus tard
    V->>P: ACK (radio)
    P->>B: POST /gateway/frames (l'ACK)
    B->>P: STOP 512
    P->>B: RESULT 512, STOPPED, 2 émissions
```

C'est le **backend** qui reconnaît l'ACK, pas la passerelle : elle n'a donc aucune trame à décoder.

Sans `RESULT` ni ACK au bout de 15 s (passerelle déconnectée, par exemple), le backend compte lui-même l'envoi comme un échec et prévient le QG.

Après une reconnexion, le backend renvoie `SEND` pour les trames encore en attente. Si la passerelle a déjà cet `id` en cours, elle ignore le message.

## 2. Notifications des téléphones (choix C17)

Message Firebase de **données** seulement (`data`), en priorité haute pour une alerte. Il ne contient qu'un type et un identifiant ; l'App Pompier écrit le texte dans la langue du téléphone et lit le détail par l'API. Firebase n'accepte que du texte : l'identifiant est donc une chaîne.

```json
{ "type": "ALERT", "id": "845" }
```

| `type` | Quand | Lire le détail |
| --- | --- | --- |
| `ALERT` | Le pompier est alerté pour un véhicule | `GET /me/alerts/{id}` |
| `REINFORCEMENT_RESPONSE` | L'opérateur a accepté ou refusé sa demande | `GET /me/reinforcement-requests/{id}` |
| `MISSION_OPENED` | Une mission cherche des volontaires | `GET /missions/{id}` |
| `MISSION_CONFIRMED` | Le quota est atteint, les inscriptions sont validées | `GET /missions/{id}` |
| `MISSION_UPDATED` | Horaire, lieu ou description changés | `GET /missions/{id}` |
| `MISSION_CANCELLED` | La mission n'aura pas lieu | `GET /missions/{id}` |

Un type inconnu est ignoré. Une notification peut se perdre ou arriver en retard : à son ouverture, l'App Pompier relit toujours `GET /me/alerts?status=SENT`.
