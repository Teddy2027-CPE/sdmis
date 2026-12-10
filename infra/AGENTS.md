# Consignes : `infra/`

## Environnement de déploiement

Le VPS de déploiement isole le projet dans un compte dédié, `cpe-projet`, avec **Docker en mode rootless**. Conséquences :

- **Ports publiés : uniquement `127.0.0.1:20000` à `20999`.** Tout autre port est bloqué par le pare-feu. L'ouverture publique de 80 et 443 est prévue par une redirection vers `20080` et `20443` (pas encore en place).
- **Mémoire totale : 6 Go** pour tous les conteneurs. Fixe une limite à chaque service (budget dans `docs/STG.md` §9.3).
- **Volumes nommés uniquement.** Un montage d'un dossier de l'hôte (`./data:/var/lib/...`) hérite de droits qui le rendent illisible dans le conteneur.
- Pas d'accès au socket Docker de l'hôte : Traefik utilise le socket rootless du compte.

## Règles

- **Aucun secret dans les fichiers versionnés** : tout passe par `.env` (hors dépôt). Tiens `.env.example` à jour.
- PostgreSQL n'est **pas** exposé hors du réseau Docker. Rôles SQL distincts : `sdmis_app` (backend), `sdmis_decision` (service de décision), `keycloak` (base dédiée de Keycloak).
- La simulation n'est pas sur le même réseau que PostgreSQL.
- Le service de décision démarre après le backend (`depends_on` avec healthcheck), car les migrations Flyway s'appliquent au démarrage du backend.
- OSRM : préparer le graphe (`osrm-extract`, `osrm-partition`, `osrm-customize`) hors du VPS ; seul `osrm-routed` y tourne.
- Ne modifie rien sur un serveur sans demande explicite : ce dossier décrit l'infra, il ne l'applique pas tout seul.
