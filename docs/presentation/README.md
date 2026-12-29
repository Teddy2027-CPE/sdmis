# Présentation : validation d'architecture (11/12/2026)

Support de la soutenance de validation d'architecture, 19 slides, avec les notes de l'oral de chaque orateur.

| Fichier | Contenu |
| --- | --- |
| `index.html` | Le deck complet, à ouvrir dans un navigateur. Flèches gauche/droite pour naviguer, touche `N` pour afficher les notes de l'oral |
| `validation-architecture.pptx` | Export PowerPoint du deck |
| `slides/` | Une slide par fichier HTML (1920 × 1080) ; les notes de l'oral sont dans la balise `<aside>` à la fin de chaque slide |
| `deck.css`, `deck.json` | Style commun, ordre des slides et polices |
| `assets/` | Images (schéma d'architecture) |
| `generer-index.py` | Régénère `index.html` à partir de `slides/` |

La version de référence est l'artifact en ligne ; ce dossier en est une copie du 11/12/2026. Après une modification d'une slide, relancer :

```bash
python3 generer-index.py
```

Les polices (Archivo, IBM Plex Mono, Righteous) sont chargées depuis Google Fonts : hors connexion, le navigateur en prend une autre.

Modèle de présentation : « Journée internationale des pompiers », Slidesgo (slidesgo.com), crédité sur la dernière slide.
