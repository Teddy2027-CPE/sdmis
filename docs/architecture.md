# Architecture du code

Règles communes à `backend`, `decision`, `simulation` et à l'App QG. Validées le 28/12. Elles s'appliquent au code des humains comme à celui des agents IA, et la CI en vérifie l'essentiel (§8).

## 1. Langue et noms

- **Tout le code est en anglais** : fichiers, classes, variables, tables, routes, champs JSON, valeurs, tests. La correspondance avec les termes métier est dans le glossaire du SFD (§2) ; un nouveau terme s'y ajoute d'abord.
- **Reste en français** : la documentation, Swagger compris. Les textes affichés sont traduits (§2).
- **Un nom dit ce que contient la variable ou ce que fait la fonction**, même s'il est long. Jamais de nom d'une lettre ni d'abréviation, y compris dans une lambda ou un alias SQL. Seuls noms courts admis : `id`, `lat`, `lon`.
- **Pas de commentaire**, sauf pour expliquer un *pourquoi* que le code ne peut pas dire.

Les rôles Keycloak portent les mêmes noms que dans le code : `operator`, `administrator`, `firefighter`, `simulated_operator`, `gateway`, `simulation`. `@PreAuthorize` les écrit en majuscules.

Seuls noms français gardés : les dossiers `contrat/` et `passerelle/`, et l'adresse publique `qg.<domaine>`.

## 2. Textes affichés : français et anglais

**Aucun texte affiché n'est écrit en dur.** Tout texte ajouté ou modifié l'est dans les deux langues, dans la même pull request.

| Texte | Où il s'écrit |
| --- | --- |
| Erreur de l'API (`title`, `detail`) | `messages.properties` (français) et `messages_en.properties`, dans `backend/src/main/resources` |
| Libellé en base (types, capteurs) | Colonne `label` : `{"fr": "…", "en": "…"}`. L'administrateur saisit les deux |
| App QG | `fr.json` et `en.json`, avec Transloco |
| App Pompier, App Terrain | Fichiers de ressources de l'application |
| Page de connexion | Fournie par Keycloak dans les deux langues |

- **Langue choisie** : celle du navigateur ou du téléphone, envoyée à l'API dans `Accept-Language`. Français si la langue n'est pas gérée. L'App QG permet aussi d'en changer.
- **Un message envoyé à plusieurs personnes ne contient pas de texte** (WebSocket, notification, historique) : il porte un code, et chaque écran affiche le texte dans sa langue. Les statuts suivent la même règle.
- **Ne se traduisent pas** : ce que les personnes saisissent (description, compte rendu), les noms propres (casernes) et les journaux techniques, en anglais.
- **Ajouter une langue** : `SupportedLanguages`, un fichier de textes par application, et une migration qui complète les libellés et `is_translated_label`.

## 3. Backend : hexagonal, un dossier par domaine

```
backend/src/main/java/fr/cpe/sdmis/backend/
  incident/
    controller/    IncidentController, ReportIncidentRequest, IncidentResponse
    usecase/       ReportIncidentUseCase, CloseIncidentUseCase
    service/       IncidentStatusService
    model/         Incident
    repository/    IncidentRepository            (interface)
    persistence/   IncidentEntity, JpaIncidentRepository
  vehicle/ …
  shared/          sécurité, erreurs, horloge
```

```mermaid
flowchart TD
    C[controller] --> U[usecase]
    U --> S[service]
    U --> R["repository (interface)"]
    S --> R
    P[persistence] -. implémente .-> R
    U & S & R --> M[model]
```

| Couche | Rôle | Ne fait jamais |
| --- | --- | --- |
| `controller` | Lit la requête, appelle **un** usecase, construit la réponse | Règle métier, accès à un repository, renvoi d'un `model` |
| `usecase` | Une action de l'utilisateur. Ouvre la transaction, vérifie que l'objet lui appartient | Appeler un autre usecase |
| `service` | Règle métier utilisée par plusieurs usecases | Appeler un autre service, ouvrir une transaction |
| `repository` | Interface : ce dont le métier a besoin | Contenir du SQL ou du JPA |
| `model` | Données et règles d'un objet métier | Dépendre de Spring ou de JPA |
| `persistence` | Implémente le repository, convertit entité et model | Être appelée directement |

- **Appels vers le bas seulement** : jamais vers la même couche, jamais vers le haut. Un usecase peut sauter le service s'il n'a rien à y mettre.
- **Réagir à un changement d'un autre domaine** passe par un événement, pas par un appel.
- **Tout système extérieur** (Firebase, Keycloak, OSRM, WebSocket) suit la même idée : une interface côté métier, une implémentation à côté. Exemple : `TravelTimeCalculator` dans `decision`, avec OSRM et le calcul à vol d'oiseau en secours.

`decision` et `simulation` suivent les mêmes couches. Leur point d'entrée n'est pas un controller : c'est l'écoute de la base pour l'un, le scénario pour l'autre.

## 4. API REST

- Des noms au pluriel, jamais de verbe : `POST /incidents`, `GET /incidents/{incidentId}`.
- Une action devient une ressource : `POST /incidents/{incidentId}/closure`.
- `201` et en-tête `Location` à la création, `204` sans contenu, `404` si l'objet n'existe pas **ou n'est pas visible**, `409` en cas de conflit ou de version périmée.
- Listes longues paginées ; filtres dans l'adresse (`?status=OPEN`).
- Erreurs RFC 9457 avec un `code` stable. Le métier lève une exception précise (`AlertExpiredException`), traduite en réponse HTTP **à un seul endroit**.
- **Swagger** sur `/swagger-ui.html`, actif sur un poste de développement et désactivé en ligne. Les routes de l'équipe Mobile s'écrivent d'abord dans `contrat/openapi.yaml`.

## 5. Transactions, base et accès

- Une transaction par usecase, courte, **sans appel extérieur dedans**. Le WebSocket et Firebase partent après la validation en base.
- Ordre des verrous et `version = version + 1` : `docs/schema-base-de-donnees.md` §1.
- **Migrations Flyway** : une par sujet, jamais modifiée après sa fusion. Les données de démonstration sont dans `db/demo`, à part du schéma.
- **Tout est refusé par défaut** : chaque route déclare son rôle. Un test vérifie qu'aucune route n'est oubliée.
- L'heure vient d'une `Clock` injectée, pour tester les délais sans attendre.

## 6. App QG

| Niveau | Exemples | Règle |
| --- | --- | --- |
| `shared/ui` | Bouton, champ, liste d'options, menu, infobulle, badge, tableau, panneau, fenêtre, notification | Ne connaît rien au métier. Petit, réglé par quelques paramètres |
| `shared/domain` | Badge de statut, fiche véhicule, carte | Assemble des composants globaux |
| `features/<sujet>` | Déclaration, validation, missions | Pages. Aucun style propre |

Autour : `core/` (connexion, langue, appels à l'API, menu) et `layout/` (cadre de l'écran).

- **Un seul endroit à modifier** : couleurs, tailles et espacements dans `styles/tokens.css` ; pages du menu et rôles qui y ont droit dans `core/navigation/navigation.ts` ; libellé, couleur et icône de chaque statut dans un autre.
- **Toute donnée qui entre ou sort passe par un DTO Zod, sans exception** : API, WebSocket, configuration, jeton. Le schéma donne le type et vérifie la donnée. Il est écrit à la main et mis à jour dans la même pull request que la route. Détails : `frontend/AGENTS.md`.
- Un composant qui dépasse une dizaine de paramètres se découpe.
- Base : **Angular CDK** (clavier, focus, fenêtres), avec notre propre style.

## 7. Rester simple

- Un helper ou un middleware seulement s'il sert à plusieurs endroits. Trois middlewares prévus : sécurité, erreurs, `Idempotency-Key`.
- Un script seulement pour une suite de commandes qu'on refait souvent.
- Un README court par module : rôle, lancement, pièges.

## 8. Ce que la CI vérifie

| Règle | Outil |
| --- | --- |
| Sens des appels entre couches, `model` sans Spring ni JPA | ArchUnit |
| Noms d'une lettre | Checkstyle, oxlint |
| Mise en forme | Spotless, Prettier |
| Trames et API conformes au contrat | Tests sur `contrat/` |
| Échanges de l'App QG par un DTO Zod | oxlint (`HttpClient`, `fetch` et `WebSocket` interdits dans les pages et les composants), vérification à l'exécution |
| Textes présents dans toutes les langues | Test sur les fichiers de textes, contrainte en base |
| Schéma et migrations | Testcontainers (PostgreSQL + PostGIS) |
