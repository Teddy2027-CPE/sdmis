# Contrat entre les services

Ce dossier contient ce que les deux équipes partagent. Il n'appartient à aucun service : le modifier dans une pull request la rend visible aux deux équipes.

| Fichier | Contenu |
| --- | --- |
| [`openapi.yaml`](openapi.yaml) | Routes utilisées par l'équipe Mobile (App Pompier, passerelle), écrites **avant** le code. Les routes internes à l'App QG sont générées par springdoc et ne sont pas ici. |
| [`messages.md`](messages.md) | Messages hors API REST : WebSocket de la passerelle, notifications des téléphones. |
| [`statuts.md`](statuts.md) | Statuts et codes partagés entre l'API et les trames radio. |
| [`radio.md`](radio.md) | Encodage des trames, CRC, liaison série, paramètres radio, acquittement. |
| [`trames.json`](trames.json) | Vecteurs de test des trames radio (SFD §10.2). |

## Lire et valider `openapi.yaml`

```bash
npx @redocly/cli lint contrat/openapi.yaml              # validation
npx @redocly/cli build-docs contrat/openapi.yaml -o /tmp/api-sdmis.html   # page lisible
```

Deux avertissements sont normaux : pas de licence, et une adresse `localhost`.

## Vecteurs de test des trames

Une liste de trames de référence, en hexadécimal, avec les valeurs décodées attendues. Les tests de **chaque** codec (Java, Kotlin, firmware) lisent ce fichier : si un codec décode une trame autrement, ses tests échouent. C'est ce qui garantit que les codecs restent compatibles, sans partager de code entre langages.

Forme d'une entrée :

```json
{
  "nom": "position_simple",
  "hex": "01…",
  "attendu": {
    "type": "POSITION",
    "idRadio": 12,
    "sequence": 1,
    "donnees": { "lat": 45.7640, "lon": 4.8357 }
  }
}
```

Un codec doit aussi **refuser** les trames abîmées. Ces entrées ont un champ `erreur` à la place de `attendu` :

```json
{
  "nom": "erreur_crc",
  "hex": "03…",
  "erreur": "CRC_INVALIDE"
}
```

L'ordre des contrôles et la liste des erreurs sont dans [`radio.md`](radio.md) §2. Le champ `description` dit ce que l'entrée vérifie.
