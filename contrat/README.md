# Contrat entre les services

Ce dossier contient ce que les deux équipes partagent. Il n'appartient à aucun service : le modifier dans une pull request la rend visible aux deux équipes.

| Fichier | Contenu |
| --- | --- |
| `openapi.yaml` | Routes utilisées par l'équipe Mobile (App Pompier, passerelle), écrites **avant** le code. Les routes internes à l'App QG sont générées par springdoc et ne sont pas ici. |
| `statuts.md` | Codes statut des véhicules et des incidents, partagés entre l'API et les trames radio. |
| `trames.json` | Vecteurs de test des trames radio (SFD §10.2). |

## Vecteurs de test des trames

Une liste de trames de référence, en hexadécimal, avec les valeurs décodées attendues. Les tests de **chaque** codec (Java, Kotlin, firmware) lisent ce fichier : si un codec décode une trame autrement, ses tests échouent. C'est ce qui garantit que les codecs restent compatibles, sans partager de code entre langages.

Forme d'une entrée :

```json
{
  "nom": "position_simple",
  "hex": "01…",
  "attendu": {
    "type": "POSITION",
    "vehicule": 12,
    "sequence": 1,
    "donnees": { "lat": 45.7640, "lon": 4.8357 }
  }
}
```
