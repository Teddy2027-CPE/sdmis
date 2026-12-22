# Consignes : `java/`

## Commandes (une fois le `pom.xml` parent créé)

- Tout compiler et tester : `mvn -B verify` (depuis `java/`)
- Un seul module et ses dépendances : `mvn -B -pl backend -am verify`
- Les tests d'intégration utilisent **Testcontainers** : Docker doit tourner.

## Stack

Java 25, Spring Boot, Maven. JPA/Hibernate avec Hibernate Spatial, PostgreSQL + PostGIS. Tests : JUnit 5, Mockito, AssertJ ; couverture JaCoCo, seuil 70 % sur les services métier.

## Règles par module

**`backend`**
- Seul propriétaire du schéma. Toute modification de table = **nouvelle** migration Flyway dans `backend/src/main/resources/db/migration`. Ne modifie jamais une migration déjà fusionnée.
- `UPDATE` natif sur une table versionnée : toujours `version = version + 1`. Verrous dans l'ordre véhicule, intervention, incident, pompier (`docs/schema-base-de-donnees.md` §1 et §12.6).
- Erreurs au format RFC 9457 ; champ `version` (`@Version`) et `409 Conflict` sur les ressources modifiables ; `Idempotency-Key` sur les `POST` de l'App Pompier.
- Temps réel vers l'App QG par WebSocket + STOMP, jeton Keycloak dans la trame `CONNECT`.
- Trames radio : reçues en base64 sur `POST /api/v1/passerelle/trames`, décodées avec `commun`. Le backend émet les ACK. Doublons écartés comme décrit dans `docs/schema-base-de-donnees.md` §8.5 (véhicule, numéro de séquence, empreinte de la trame en clair).

**`decision`**
- **Aucun port exposé, et aucun appel HTTP indispensable** (CDC §4.4). Écoute `incident_a_traiter` et publie `proposition_prete` par `LISTEN/NOTIFY`, avec un rattrapage périodique des incidents manqués.
- Se connecte avec un rôle SQL aux droits restreints (`sdmis_decision`) : ne lit que ce dont il a besoin, n'écrit que les propositions.
- Distances : OSRM (seul appel HTTP du service), avec repli obligatoire sur `ST_Distance` (PostGIS) : le service doit fonctionner sans OSRM.

**`simulation`**
- Simule les incidents, les opérateurs et les pompiers. **Les véhicules simulés n'en font plus partie** : ils sont joués par le simulateur de camions de `iot/` (UC16, décision du 11/12).
- **N'accède jamais à la base.** Passe uniquement par les interfaces du monde réel (CDC §3.1, SFD §11) :
  - opérateurs simulés : `POST /incidents` et mise à jour de la gravité, avec un compte limité à ces deux actions, sur ses propres incidents (UC15) ;
  - pompiers simulés : API de l'App Pompier, avec des comptes de pompier ordinaires (UC21).
- Le reste des incidents simulés est **affiché** sur l'interface de la simulation ; l'opérateur humain les saisit dans l'App QG (UC15). La proportion est réglable par le testeur.

**`commun`**
- Pas de dépendance à Spring. Code pur, testé avec les vecteurs de `contrat/trames.json`.

La passerelle est en Python : ses consignes sont dans `passerelle/AGENTS.md`.
