# Projets Java

Un projet Maven parent (`pom.xml`) avec un module par service. Le parent fixe une seule fois la version de Java (25), de Spring Boot et des dépendances ; `commun` est utilisé directement par les autres modules, sans publication.

| Module | Rôle | Livré comme |
| --- | --- | --- |
| `commun/` | Codec des trames, codes statut, DTO | Bibliothèque |
| `backend/` | API REST `/api/v1`, WebSocket STOMP vers l'App QG, réception des trames, migrations Flyway | Image Docker |
| `decision/` | Propose les véhicules pour chaque incident (Spring Boot sans couche web) | Image Docker |
| `simulation/` | Génère des incidents et fait rouler des véhicules simulés | Image Docker |
| `passerelle/` | Relaie les trames entre le micro:bit et le backend, avec un tampon | Application Java |

Chaque module exécutable a sa propre image : la séparation des services exigée par le CDC §4.4 est respectée même dans un seul dépôt.
