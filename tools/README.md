# Outils de test

## Fausse passerelle

`fake_gateway.py` envoie au backend les trames de plusieurs véhicules, **sans micro:bit**. Chaque véhicule se déclare disponible. Les 14 premiers envoient ensuite leur position et leurs capteurs toutes les 10 s, en suivant une boucle dans Lyon et Villeurbanne ; les autres restent en caserne et répondent aux ordres.

Python 3.10 ou plus, aucune bibliothèque à installer. Avec Keycloak et le backend lancés en local ([`java/backend/README.md`](../java/backend/README.md)) :

```bash
cd infra
dotenvx run --quiet --strict --no-armor --no-native -f .env.development -- python3 ../tools/fake_gateway.py
```

`Ctrl+C` pour arrêter.

| Option | Rôle | Par défaut |
| --- | --- | --- |
| `--vehicles` | Nombre de véhicules, d'ID radio 1 à N | 70, tous ceux de démonstration |
| `--patrolling` | Nombre de véhicules qui roulent, les autres attendent en caserne | 14 |
| `--interval` | Secondes entre deux positions | 10 (RG10) |
| `--duration` | Arrêt après ce nombre de secondes | Sans fin |
| `--out-of-range` | ID radio des véhicules qui ne répondent jamais à un ordre : `--out-of-range 3 7` | Aucun |
| `--mission-step` | Joue les missions : secondes entre deux statuts (départ, sur place, fin, disponible) | Les véhicules acquittent seulement |
| `--api-url`, `--token-url` | Adresses de l'API et du jeton Keycloak | Poste local |

- Le secret du client `gateway` vient de la variable `KEYCLOAK_GATEWAY_SECRET`, jamais d'une option.
- Un véhicule absent de la base répond `422 UNKNOWN_VEHICLE` : le backend doit tourner avec le profil `local` ou `demo`.
- Elle ne remplace pas la vraie passerelle : ni liaison série, ni tampon.
- Elle reçoit les ordres de mission et les annulations par `/ws/gateway`, et les véhicules les acquittent aussitôt. Un véhicule de `--out-of-range` ne répond pas : l'App QG affiche l'alerte au bout de 8 s.

Tests, avec les trames de `contrat/frames.json` : `python3 -m unittest discover -s tools`.
