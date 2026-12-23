# Architecture logicielle — VinaFoodService

> Fait autorité sur le **code** (le besoin et l'architecture cible : [dossier d'analyse](../dossier-analyse/README.md),
> [architecture de la solution](../dossier-analyse/03_architecture/01_architecture_solution.md)). Décisions :
> [ADR](../adr/README.md). Où va chaque classe : [guide DDD / Clean / CQRS](06-guide-ddd-clean-cqrs.md). Normes :
> [04-normes-de-developpement](../normes/04-normes-de-developpement.md). Données : [dictionnaire de données](../dictionnaire-donnees/README.md)
> (généré du schéma). État au 23 décembre 2026, revu contre le code par VF-82.

## 1. Vue d'ensemble

| Projet | Technologie | Rôle |
|---|---|---|
| `backend/` | Java 25, Spring Boot 4.1, Maven, Spring Data JPA (HQL, Hibernate 7), Liquibase | API REST, monolithe modulaire, paquet racine `ca.vinaitsolution.vinafoodservice` |
| `frontend/` | React 19, TypeScript strict, Vite, TanStack Query, react-i18next, React Router ; PWA ([ADR 0102](../adr/0102-tablette-hors-ligne-pwa-file-de-synchronisation.md)) | Portail web, console d'administration du tenant, tablette hors ligne |
| `e2e/` | Playwright + axe-core | Écrans (4 largeurs), parcours des stories, scénarios par exigence ; données en JSON (`donnees/*.json`) |
| `perf/`, `pentest/` | JMeter ; suite d'intrusion Node + ZAP | Charge (verdict par les SLO) ; intrusion de la pile locale seulement |
| `docker-compose.yml` | PostgreSQL 17, Keycloak, annuaire de démonstration, bac à sable Entra | Pile locale ; rôles `vinafood_proprietaire` (migrations) et `vinafood_application` (API, soumise à la RLS) |
| `infra/` | Terraform, AWS `ca-central-1` (relève `ca-west-1`) | ECS Fargate ARM64, RDS PostgreSQL 17, ALB + WAF, S3, KMS, Secrets Manager, AWS Backup |

Ports locaux, distincts des autres projets du poste : PostgreSQL **55446**, API **8121** (mesure) et **8122** (E2E), client **5191** ;
pile conteneurisée : API **8123**, client **5196**, Keycloak **8125**, bac à sable Entra **8126**.

## 2. Modules (contextes métier)

Vingt-quatre modules métier et le noyau `commun`, mêmes noms côté serveur (`backend/src/main/java/…/vinafoodservice/<module>`) et
côté client (`frontend/src/<module>`). Les modules de santé du socle d'origine (patient, parcours, laboratoire, pharmacie,
microbiologie, consommation, décision, suivi, intervention, rapport, intégration HL7) **n'existent pas** dans VinaFoodService
([ADR 0100](../adr/0100-socle-repris-de-vinamedic.md)) ; le récepteur MLLP hérité est retiré ([ADR 0164](../adr/0164-retrait-du-recepteur-mllp-herite-reduction-de-la-surface-d-attaque.md)).
Tables, opérations d'API et écrans de chaque module : [dictionnaire de données](../dictionnaire-donnees/README.md).

### Socle

| Module | Responsabilité |
|---|---|
| `commun` | Noyau partagé : `LocataireId`, `Acteur`, exceptions métier, pagination, horloge et identifiants injectés, sécurité (jeton, tenant inscrit et actif), erreurs RFC 9457, ports publiés communs (`commun.application.port`), ports de capacité du SGBD (`commun.infrastructure`, § 5) |
| `locataire` | Registre des tenants (inscription, suspension, réactivation), fournisseur d'identité par tenant, modules activables, offres et préfacturation de la plateforme, relevés de licences, destruction d'un tenant à double validation |
| `identite` | Rôles du tenant (permissions déclarées par les modules), utilisateurs, attributions, portée d'organisation ([ADR 0101](../adr/0101-portee-d-organisation-donneur-prestataire-fournisseur.md), [ADR 0195](../adr/0195-portee-publie-le-prestataire-rattache-part-du-budget.md)), comptes locaux et annuaire LDAPS, second facteur, SCIM ; **journal des accès** en ajout seul |
| `referentiel` | Catalogues du tenant (valeurs datées, retrait sans suppression), correspondances de codes, désignation des catalogues, gabarit de référentiels appliqué à l'inscription ([ADR 0106](../adr/0106-gabarit-de-referentiels-applique-a-l-inscription.md)) ; types d'identifiant et leurs politiques de validation (hérités du socle) |
| `organisation` | Régions, sites (fuseau, capacité, type tiré d'un catalogue désigné), lieux de stockage, organisations partenaires et leurs affectations datées aux sites |
| `configuration` | Session de l'utilisateur (permissions effectives), tableau de bord et profils de composition, formulaires, compléments d'aide |
| `audit` | Journal de configuration chaîné par empreintes ([ADR 0013](../adr/0013-journal-de-configuration-par-interception.md)), journal des saisies en ajout seul ([ADR 0156](../adr/0156-journal-des-saisies-par-interception-en-ajout-seul.md)), dossier de preuves |
| `retention` | Durées de conservation par catégorie ([ADR 0105](../adr/0105-categories-de-conservation-du-socle-alimentaire.md)), purge par fonction à liste blanche, archivage et disposition |
| `portabilite` | Export complet d'un tenant ([ADR 0016](../adr/0016-export-de-portabilite-par-catalogue.md)) et registre des exports |
| `notification` | Destinataires désignés, boîte d'envoi transactionnelle, expédition planifiée ([ADR 0014](../adr/0014-notifications-par-boite-d-envoi.md)) |
| `incident` | Événements de sécurité, détection des accès anormaux par le journal des accès (§ 8, [ADR 0196](../adr/0196-detection-des-acces-anormaux-par-le-journal-des-acces.md)), seuils du tenant, rubriques et clôture |

### Services alimentaires

| Module | Responsabilité |
|---|---|
| `catalogue` | Denrées, unités et conversions ([ADR 0103](../adr/0103-quantites-unites-et-conversions.md), [ADR 0108](../adr/0108-conversions-par-denree-vers-l-unite-principale.md)), valeurs nutritives, allergènes, articles des fournisseurs |
| `tarification` | Prix par fournisseur et par période en ajout seul, listes chargées et quarantaine ([ADR 0112](../adr/0112-prix-en-ajout-seul-listes-chargees-et-quarantaine.md)), contrats et prix convenus |
| `recette` | Bottin : versions immuables, ingrédients, étapes, allergènes calculés, mise à l'échelle, photographies, valeur nutritive ; port publié `CompositionsEnVigueur` |
| `cout` | Coût de revient calculé à la lecture ([ADR 0116](../adr/0116-cout-de-revient-calcule-a-la-lecture-prix-du-fournisseur-du-site.md)), intervalles, ports publiés `CoutsPublies` et `ChiffragesPublies` |
| `menu` | Cycles de menus versionnés validés par une autre personne, règles de composition (stratégies du code, paramètres du tenant), recommandations explicables, simulation de scénarios, menu du jour |
| `prevision` | Contingents, cédules, facteurs, présences réelles ; prévision des présences, popularité et quantités recommandées par stratégies sélectionnables |
| `approvisionnement` | Besoins calculés à la lecture, commandes figées, validation, réception attestée, canaux des fournisseurs |
| `inventaire` | Journal des mouvements en ajout seul, coût moyen pondéré, lots premier périmé premier sorti, congélation, prises d'inventaire ; mouvements et lots des transferts intersites |
| `production` | Production, surplus et pertes en registres en ajout seul ; événements lus par l'inventaire |
| `finance` | Budgets par site, exercice et prestataire, écritures, factures, contrôle des prix, demandes de crédit, devise de tenue et taux, imputations internes, transferts intersites en deux temps ([ADR 0134](../adr/0134-transfert-intersite-en-deux-temps-verrous-et-separation-des-taches.md)) |
| `traiteur` | Demandes de services de traiteur (machine à états), avis au résident consenti, service et sortie d'inventaire |
| `pilotage` | Tableaux de bord par profil, rapports de coûts et comptables, alertes métier et leurs avis (application, courriel, flux SSE, § 7), anomalies et contrôles de cohérence |
| `integration` | Connecteurs fournisseurs et comptable (OData), listes de prix tirées, avis de livraison signés, reprise des données ; appels sortants à adresse épinglée ([ADR 0181](../adr/0181-epinglage-de-l-adresse-resolue-des-appels-sortants.md)) |
| `synchronisation` | Lots de la tablette hors ligne, journal des clés (sans doublon), conflits par version ou instant lus ([ADR 0153](../adr/0153-synchronisation-de-la-tablette-ports-d-ecriture-publies-journal-des-cles-stockage-chiffre.md)) |

## 3. Paquets et règles exécutables

Arborescence identique dans chaque module ([ADR 0002](../adr/0002-ddd-clean-architecture-paquets.md)) :

```
<module>/domaine/{entite, valeur, evenement, exception, service, politique, fabrique, port}
<module>/application/{commande, commande/gestionnaire, requete, requete/gestionnaire, vue, critere, validator, port, mappeur, service, annotation, pagination, …}
<module>/infrastructure/{persistance/{adaptateur, jpa, depot, enregistrement, mappeur, dialecte}, <autre module ou externe>/adaptateur,
                         securite, evenement, planification, publication, config, …}
<module>/api/{controller, dto, mappeur, traducteur}
```

Côté client : `frontend/src/<module>/{domaine, application, infrastructure, ui}`.

| Règle | Test |
|---|---|
| Le domaine ne dépend que de Java et des domaines ; aucune annotation de cadriciel | `ArchitectureTest` règles 1, 6 |
| L'application ne dépend ni de l'infrastructure, ni de l'API, ni du web, ni de la persistance | règle 2 |
| L'API ne dépend ni de l'infrastructure ni des agrégats ; l'infrastructure ne dépend pas de l'API | règles 3, 3 bis |
| Un module ne dépend d'un autre que par ses `application.port`, `application.vue`, `domaine.evenement` ; `commun` ne dépend d'aucun module | règle 4 |
| Sockets et TLS du JDK confinés au client LDAPS ; SDK LDAP confiné à l'adaptateur de l'annuaire | règles 6 ter, 6 quater |
| `now()` et `randomUUID()` interdits hors des adaptateurs communs | règle 7 |
| Aucun cycle, ni entre paquets ni entre modules | règle 8 |
| Chaque méthode d'un port de données reçoit un `LocataireId` ou un agrégat | règle 9 |
| Pas d'UUID brut dans les ports ; lectures bornées (`Page`, `Optional` ou référentiel borné) | règle 10, pagination |
| Portée plateforme et registre de tous les tenants réservés au module `locataire` | règles ADR 0011, ADR 0020 |
| Décodeur à secret partagé et émetteurs de jetons de démonstration limités aux profils `local` et `test` | règles « secret partagé », « connexion de démonstration » |
| Aucun accès direct au SGBD (`JdbcClient`, `JdbcTemplate`, requête native) hors des paquets de dialecte | `AccesAuxDonneesTest` (§ 5) |
| Suffixe ⇄ paquet dans les deux sens ; ports = interfaces ; messages = records ; exceptions = `ExceptionMetier` | `ResidenceTest` |
| Tout test suit Arrange / Act / Assert | `ConventionsTestsTest` (Java), règle ESLint `vinafood/structure-aaa` (TS) |
| Client : frontières de couches et de modules, nommage par dossier, aucun libellé en dur, a11y strict | ESLint `boundaries`, `vinafood/nommage`, `i18next`, `jsx-a11y` |

### Communication entre modules — deux exemples livrés

```mermaid
flowchart LR
  subgraph cout
    H[CoutsHistoriquesAdaptateur<br/>infrastructure.publication.adaptateur] --> P[port CompositionsDateesCout<br/>application.port]
    A[CompositionsDateesCoutAdaptateur<br/>infrastructure.recette.adaptateur] -. implémente .-> P
  end
  subgraph recette
    V[port publié CompositionsEnVigueur<br/>application.port]
    VA[CompositionsEnVigueurAdaptateur] -. implémente .-> V
  end
  A --> V
```

Le coût d'un mets à un jour se calcule dans `cout` avec la version de recette **en vigueur** ce jour-là : `cout` déclare le besoin
dans son propre port, et une couche anticorruption le traduit vers le port publié de `recette` (lecture à minuit du lendemain dans le
fuseau de la plateforme, [ADR 0198](../adr/0198-version-de-recette-en-vigueur-au-jour-civil-de-la-plateforme.md)).

```mermaid
flowchart LR
  subgraph identite
    J[journal des accès] -- publie ActiviteAccesConsignee<br/>commun.domaine.evenement --> E
    AA[ActiviteAccesAdaptateur] -. implémente .-> AP[port commun ActiviteAcces<br/>commun.application.port]
  end
  subgraph incident
    E[ActiviteAccesConsigneeEcouteur<br/>après validation] --> DD[port DetectionDifferee<br/>DetectionDiffereeAdaptateur : un fil, file bornée]
    DD --> D[DetecterAccesAnormalGestionnaire]
    D --> AP
  end
```

`incident` ne peut pas dépendre d'`identite` (cycle `identite` → `notification` → `incident`) : l'événement et le port de comptage
vivent dans `commun`, le port est implanté par `identite` ([ADR 0196](../adr/0196-detection-des-acces-anormaux-par-le-journal-des-acces.md)).

## 4. Multi-tenant dans le code

| Mécanisme | Classe / objet |
|---|---|
| Tenant de la requête = revendication `locataire` du jeton validé, tenant inscrit et actif | `ValidateurLocataire` (rejet à la validation), `ContexteLocataireJetonAdaptateur`, port `RegistreLocataires` |
| Tenant porté par chaque agrégat et reçu par chaque port de données | `LocataireId`, règle 9 d'ArchUnit |
| Isolation par la base : tenant de la transaction | port `PorteeLocataire` ; adaptateur PostgreSQL (`set_config('app.locataire_id', …, true)`) ; politiques RLS **forcées** (Liquibase) |
| Rôle applicatif non propriétaire, sans `BYPASSRLS` | `docker/postgres/initdb`, `InspectionCatalogueTest` |
| Portée d'organisation (sites visibles, prestataire, fournisseur) filtrant chaque lecture | port `PorteeUtilisateur` (`commun.application.port`), implanté par `PorteeUtilisateurJetonAdaptateur` ; ports `Portee<Module>` (`PorteeCatalogue`, `PorteeRecette`, `PorteeTarification`…) |
| Autre tenant → 404 | `RessourceIntrouvable` ; essais `doitIsoler…` |
| Clés de cache client préfixées du tenant | `frontend/src/<module>/application/cle/cles<Module>.ts` |

## 5. Persistance

**Spring Data JPA et HQL partout** ([ADR 0009](../adr/0009-spring-data-jpa-pour-les-nouveaux-adaptateurs.md),
[ADR 0189](../adr/0189-portabilite-entre-sgbd-hql-et-ports-de-capacite.md)) : entités `…Jpa` et dépôts `…Depot` en infrastructure,
conversion entité ⇄ agrégat ou vue dans `…Mappeur`, `ddl-auto: none`. Un schéma et un changelog Liquibase par module ; contextes
`demo` et `volume` pour les jeux de démonstration et de charge, aucune donnée client versionnée.

La migration des accès directs est **terminée** (VF-63 à VF-74) : la liste à cliquet
`backend/src/test/resources/architecture/acces-sgbd-a-migrer.txt` ne nomme plus aucune classe ; `AccesAuxDonneesTest` refuse tout
accès direct hors des paquets de dialecte ([guide de migration](07-guide-migration-jpa-hql.md)).

Ce que HQL ne sait pas dire passe par un port, implanté par SGBD dans un paquet `…dialecte.<sgbd>.adaptateur` et retenu par
l'annotation `@DialectePostgresql` selon `vinafood.persistance.sgbd` (`VINAFOOD_SGBD`, `postgresql` par défaut) ; une valeur sans
adaptateur empêche le démarrage.

| Port | Rôle | PostgreSQL |
|---|---|---|
| `PorteeLocataire` | Tenant de la transaction, lu par l'isolation de la base | `set_config` et RLS forcée |
| `PorteePlateforme` | Registre des tenants visible par la console de l'éditeur | `set_config` et politique d'exception |
| `VerrouTransactionnel` | Verrou applicatif par clé, libéré avec la transaction | `pg_advisory_xact_lock`, `lock_timeout` |
| `DiffusionEntreInstances` | Signal publié après validation, reçu par toutes les instances de l'API ([ADR 0194](../adr/0194-compteur-des-avis-pousse-par-flux-sse-et-diffusion-postgresql.md)) | `LISTEN` / `NOTIFY`, connexion d'écoute dédiée et sondée |

Paquets de dialecte en place : `commun.infrastructure.{locataire, persistance, diffusion}.dialecte`,
`audit.infrastructure.isolement.dialecte` (inspection du catalogue), `locataire.infrastructure.persistance.dialecte` (destruction
d'un tenant), `retention.infrastructure.persistance.dialecte` (archivage et purge), `portabilite.infrastructure.archive.dialecte`
(export). **La portabilité n'est pas acquise** : seul PostgreSQL est pris en charge ; un second SGBD demande son schéma, ses
adaptateurs et le passage des suites de contrat (ADR 0189, décision de la direction en attente).

## 6. Configuration dynamique (ADR 0005)

Aucune référence fonctionnelle n'est figée dans le code : sites, contingents, types de repas et de plats, familles d'aliments,
catégories et causes de pertes, types de traiteur, seuils et rôles sont des **données du tenant**.

| Élément | Où | Le tenant choisit |
|---|---|---|
| Valeurs de référence (types de site, de repas, de plat, causes de pertes…) | Catalogues de `referentiel`, désignés par usage (`DesignationsCatalogues`), lus par le port `ValeursCatalogue` | Les valeurs, leur validité, leurs libellés ; un gabarit initial est appliqué à l'inscription (ADR 0106) |
| Règles de composition des menus, recommandations | Stratégies du code (`menu.domaine.service.RegistreStrategies`, `RegistreRecommandations`) | Les stratégies retenues et leurs paramètres ([ADR 0119](../adr/0119-regles-de-composition-strategies-du-logiciel-parametres-du-tenant.md)) |
| Prévision des présences, popularité, quantités | Stratégies du code (`prevision.domaine.valeur.CodeStrategie…`) | La stratégie et ses paramètres |
| Indicateurs du tableau de bord | Stratégies du code | Sélection, ordre, profil par rôle ([ADR 0141](../adr/0141-tableaux-de-bord-par-profil-indicateurs-strategies-composition-du-tenant.md), [ADR 0180](../adr/0180-profils-de-composition-du-tableau-de-bord-et-indicateur-budget.md)) |
| Seuils (alertes, anomalies, détection des accès anormaux) | Paramètres versionnés du tenant (`If-Match`) | Les valeurs, dans les bornes du domaine |
| Permissions | `ReglesAcces<Module>` (code, 31 classes) | Les rôles qui les regroupent |

Toute recommandation publie ses facteurs ([ADR 0104](../adr/0104-recommandations-explicables-par-strategies.md)).

## 7. Contrat d'API

- REST, `/api/v1`, ressources au pluriel en français ; erreurs **RFC 9457** (`type` = `urn:vinafood:probleme:<code>`, `code` stable,
  `erreurs[]` par champ, `instance` = `urn:vinafood:requete:<X-Request-Id>`), titre traduit selon `Accept-Language` (fr-CA, en-CA).
- **Édition concurrente** ([ADR 0040](../adr/0040-edition-concurrente-verrou-optimiste.md)) : la lecture d'un agrégat modifiable rend
  `ETag: "<version>"` ; sa modification exige `If-Match` (absent ⇒ 428 `commun.conflit.version-requise`), version dépassée ⇒ 409
  `commun.conflit.modification-concurrente` portant `auteur` et `modifieLe`, rien d'autre.
- Collections paginées (`{elements, page, taille, total, totalPages}`, `taille ≤ 100`) ; référentiels bornés.
- **Refus par défaut** : chaque route est déclarée dans le `ReglesAcces<Module>` de son module ; toute autre est refusée. Les
  opérations permises par rôle sont dans la [matrice des opérations par rôle](../dossier-analyse/02_exigences/06_matrice_operations_par_role.md).
- Contrat versionné : [`docs/api/openapi.json`](../api/openapi.json) (456 opérations), comparé au code par
  `ContratApiDocumentationTest` (régénération : `./mvnw verify -Dopenapi.regenerer=true`). Chaque opération a sa ligne dans
  [SLI/SLO/SLA](../performance/sli-slo-sla.md) (même test).
- **Flux d'événements** ([ADR 0194](../adr/0194-compteur-des-avis-pousse-par-flux-sse-et-diffusion-postgresql.md)) : une seule route
  `text/event-stream`, `GET /api/v1/pilotage/alertes/avis/non-lus/flux` (`FluxAvisNonLusController`, ouverture par
  `SuivreAvisNonLusGestionnaire`), qui pousse le nombre d'avis non lus du sujet du jeton. Le client la lit par `fetch` en flux, avec
  l'en-tête `Authorization` (`ClientHttpFetch`, `PilotageGatewayHttp`) : ni `EventSource`, ni jeton dans l'adresse. Fin du flux à
  l'expiration du jeton ou après 15 minutes ; la relecture d'une minute reste la source de vérité ; le signal entre instances passe
  par `DiffusionEntreInstances` (§ 5) sans aucune donnée.

## 8. Journalisation, audit, détection et erreurs

- SLF4J ; seul `TraitementErreursController` journalise une erreur imprévue (ERROR une fois, avec pile) ; jamais une exception métier.
- Contexte du journal applicatif par `ContexteJournal` (corrélation, tenant, utilisateur, opération : identifiants techniques
  seulement) ; `JournalisationCommandesIntercepteur` écrit « traitée » ou « refusée » pour chaque commande, aucun gestionnaire ne
  journalise ([normes § 3.4](../normes/04-normes-de-developpement.md)).
- Journaux de **preuve**, distincts du journal applicatif, en ajout seul : journal de configuration (`audit`, chaîné par empreintes),
  journal des saisies (`audit`), journal des accès (`identite` : connexions, refus, second facteur, réauthentification, exports de
  données), sans mot de passe, code ni jeton.
- **Détection des accès anormaux** ([ADR 0196](../adr/0196-detection-des-acces-anormaux-par-le-journal-des-acces.md)) : les échecs
  d'authentification sur un compte du tenant et les exports de fichiers (routes annotées `@ExportDonnees`, consignées par
  `InterceptionExportsAdaptateur`) publient `ActiviteAccesConsignee` ; `incident` l'écoute **après validation**, compte par le port
  `ActiviteAcces` hors de la requête (un fil, file bornée, verrou par sujet et genre) et ouvre un événement de sécurité au-delà du
  seuil du tenant, facteurs publiés. Aucun verrouillage de compte.
- Infrastructure : journaux de l'application et du réseau (CloudWatch) et journaux d'accès de l'ALB et du seau des documents (S3)
  conservés 365 jours (`infra/terraform`, VF-82).

## 9. Portes de qualité

| Porte | Backend | Frontend |
|---|---|---|
| Tests | 0 échec ; une suite par profil Maven (`unitaires`, `architecture`, `integration`, `bdd`), traces fusionnées par `couverture` ([ADR 0166](../adr/0166-suites-de-tests-lancees-separement.md)) | 0 échec (`npm run verifier`) |
| Couverture agrégée | ≥ 96 % des lignes, ≥ 92 % des branches (JaCoCo `BUNDLE`) | ≥ 96 % des lignes, ≥ 92 % des branches (Vitest) |
| Couverture par classe / fichier | ≥ 96 % des lignes, ≥ 92 % des branches (JaCoCo `CLASS`) | idem (Vitest `perFile`) |
| Domaine | 100 % des lignes et des branches (JaCoCo `PACKAGE` `*.domaine.*`) | — |
| Analyse statique | Checkstyle 0, ArchUnit 0 | ESLint 0, `tsc` 0 |
| Mutation | PIT, `mutationThreshold` 80 | Stryker (`npm run mutation`), sans seuil bloquant configuré |
| E2E | — | Playwright + axe-core, 4 largeurs ; suites `ecrans`, `parcours`, `exigences` |
| Sécurité (flux `DevSecOps`) | Secrets (gitleaks, Trivy), SAST (Semgrep), dépendances (Trivy, OWASP dependency-check), IaC (Trivy), images et SBOM, intrusion (pentest, ZAP) ; publication signée sur `main` et `develop` ([ADR 0200](../adr/0200-images-publiees-signees-sans-cle-et-verifiees-par-empreinte.md)) | `npm audit` (dépendances de production) |
| Veille | Balayage planifié (`balayage.yml` : dépendances chaque jour, images chaque lundi) ; Dependabot mensuel (`.github/dependabot.yml`) | idem |
| Performance (JMeter) | [`perf/`](../../perf/README.md), verdict par `verifier-slo` | — |

Cadence : pendant une série, essais ciblés ; en fin de série, les suites une à une (`scripts/tester.sh`) ; suite E2E complète,
mutation et tirs JMeter **en fin de semaine ou de nuit** (poste partagé).

## 10. Décisions ouvertes

| Sujet | Options | Statut |
|---|---|---|
| Second SGBD (ADR 0189) | SQL Server ou Oracle (isolation par la base possible) ; MySQL exclu en base partagée | Décision de la direction |
| Dates comptables de `finance` | Jour UTC (ADR 0147, 0176) ou jour civil du tenant ou du site | Décision de la direction (VF-80) |
| Clé KMS par tenant | Une clé par déploiement (actuel, secrets TOTP à clé dérivée par tenant) → clé dédiée par tenant | Selon l'exigence du client |
| Seuil de mutation du domaine (90 %) et seuil Stryker | Porte PIT propre aux paquets `domaine` ; `thresholds.break` de Stryker | À ajouter |
| Hébergement des images publiées | GHCR public, identifiants de registre pour ECS, ou copie dans ECR (ADR 0200) | À la première mise en service |

## 11. Résultat des tests de mutation

Aucune mesure sur VinaFoodService n'est consignée : la dernière connue (10 novembre 2026, MSI global 90,5 %, domaine 93,2 %) porte sur
le socle d'origine, avant le retrait des modules de santé et l'arrivée des modules alimentaires. À remesurer (PIT et Stryker) en fin
de semaine.
