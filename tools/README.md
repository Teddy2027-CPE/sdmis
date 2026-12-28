# Outils de test

## Fausse passerelle

`fake_gateway.py` envoie au backend les trames de plusieurs véhicules, **sans micro:bit**. Chaque véhicule se déclare disponible, puis envoie sa position et ses capteurs toutes les 10 s en suivant une boucle dans Lyon et Villeurbanne.

Python 3.10 ou plus, aucune bibliothèque à installer. Avec Keycloak et le backend lancés en local ([`java/backend/README.md`](../java/backend/README.md)) :

```bash
cd infra
dotenvx run --quiet --strict --no-armor --no-native -f .env.development -- python3 ../tools/fake_gateway.py
```

`Ctrl+C` pour arrêter.

| Option | Rôle | Par défaut |
| --- | --- | --- |
| `--vehicles` | Nombre de véhicules, d'ID radio 1 à N | 14, tous ceux de démonstration |
| `--interval` | Secondes entre deux positions | 10 (RG10) |
| `--duration` | Arrêt après ce nombre de secondes | Sans fin |
| `--api-url`, `--token-url` | Adresses de l'API et du jeton Keycloak | Poste local |

- Le secret du client `gateway` vient de la variable `KEYCLOAK_GATEWAY_SECRET`, jamais d'une option.
- Un véhicule absent de la base répond `422 UNKNOWN_VEHICLE` : le backend doit tourner avec le profil `local` ou `demo`.
- Elle ne remplace pas la vraie passerelle : ni liaison série, ni tampon, ni descente des ordres.

Tests, avec les trames de `contrat/frames.json` : `python3 -m unittest discover -s tools`.
