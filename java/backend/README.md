# Backend

API REST `/api/v1`, seul propriétaire du schéma de la base. Couches et règles : [`docs/architecture.md`](../../docs/architecture.md).

## Lancer sur son poste

```bash
cd infra && ./compose.sh dev up -d --build
cd ../java && ./mvnw -pl common,backend install -DskipTests
./mvnw -pl backend spring-boot:run -Dspring-boot.run.profiles=local
```

- API : `http://localhost:8080/api/v1`
- Swagger : `http://localhost:8080/swagger-ui.html` (profil `local` seulement)
- État : `http://localhost:8080/actuator/health`

Les migrations de `src/main/resources/db/migration` s'appliquent au démarrage. Le profil `local` active aussi `demo`, qui ajoute les 30 casernes de la Métropole de Lyon (données du SDMIS), 70 véhicules simulés inventés et les comptes `demo-operator` et `pompier` (`db/demo`). **Jamais sur une base réelle.**

Une base créée avec `demo` ne démarre plus sans ce profil (`Detected applied migration not resolved locally: demo vehicles`) : garder le profil, ou repartir d'une base vide.

Pour faire bouger ces véhicules sans micro:bit : la fausse passerelle, [`tools/README.md`](../../tools/README.md).

Première fois : installer la clé des secrets, [`docs/secrets.md`](../../docs/secrets.md) §2.

## Variables

| Variable | Valeur par défaut |
| --- | --- |
| `SERVER_PORT` | `8080` |
| `DATABASE_URL` | `jdbc:postgresql://127.0.0.1:5432/sdmis` |
| `DATABASE_USERNAME` | `sdmis_app` |
| `DATABASE_PASSWORD` | aucune (`local` avec le profil `local`) |
| `KEYCLOAK_ISSUER_URI` | `http://localhost:8081/realms/sdmis` |
| `KEYCLOAK_JWK_SET_URI` | `http://127.0.0.1:8081/realms/sdmis/protocol/openid-connect/certs` |
| `ALLOWED_ORIGINS` | `http://localhost:4200` |

## Ajouter une route

1. Écrire le `controller`, le `usecase`, le `model`, le `repository` et sa `persistence` dans le dossier du domaine.
2. Déclarer les rôles avec `@PreAuthorize` : un test échoue si une route n'en a pas.
3. Tester la route avec un bon rôle, un mauvais rôle et sans jeton (exemple : `VehicleTypeApiTest`).
4. Mettre `@StorableText` sur chaque texte reçu : PostgreSQL refuse le caractère nul, l'API répondrait 500.
