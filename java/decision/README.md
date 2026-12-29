# Service de décision

Propose des véhicules pour chaque incident déclaré. Aucun port ouvert, aucun appel HTTP : il dialogue avec le backend par la base ([STG §3.5](../../docs/STG.md)).

## Lancer en local

1. Démarrer la base et le backend ([`../backend/README.md`](../backend/README.md)) : le backend crée les tables.
2. Depuis `java/` :

```bash
./mvnw -pl decision -am package -DskipTests
SPRING_PROFILES_ACTIVE=local java -jar decision/target/decision-0.1.0-SNAPSHOT.jar
```

| Variable | Défaut |
| --- | --- |
| `DATABASE_URL` | `jdbc:postgresql://127.0.0.1:5432/sdmis` |
| `DATABASE_USERNAME` | `sdmis_decision` |
| `DATABASE_PASSWORD` | vide (`local` avec le profil `local`) |

## Pièges

- Le rôle `sdmis_decision` ne peut écrire que des propositions : un nouveau besoin demande une migration du backend.
- Les tests jouent les migrations du backend : une migration cassée les fait échouer.
