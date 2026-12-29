# Projets Java

Un projet Maven parent (`pom.xml`) avec un module par service. Le parent fixe une seule fois la version de Java (25), de Spring Boot et des dépendances ; `common` est utilisé directement par les autres modules, sans publication.

| Module | Rôle | Livré comme |
| --- | --- | --- |
| `common/` | Codec des trames, codes statut, DTO | Bibliothèque |
| `backend/` | API REST `/api/v1`, WebSocket STOMP vers l'App QG, réception des trames, migrations Flyway | Image Docker |
| `decision/` | Propose les véhicules pour chaque incident (Spring Boot sans couche web) | Image Docker |
| `simulation/` | Génère des incidents (déclarés par des opérateurs simulés ou affichés à l'opérateur) et fait agir des pompiers simulés (API de l'App Pompier). Les véhicules simulés ne sont plus ici : voir `iot/` | Application Java |

Seul Java 25 est à installer : `./mvnw` télécharge Maven. Tout compiler, tester et contrôler : `./mvnw -B verify`, avec Docker lancé. Démarrer le backend : [`backend/README.md`](backend/README.md).

La passerelle radio ↔ API est en Python, dans [`passerelle/`](../passerelle/) : elle ne fait pas partie du projet Maven.

Chaque module exécutable a sa propre image : la séparation des services exigée par le CDC §4.4 est respectée même dans un seul dépôt.
