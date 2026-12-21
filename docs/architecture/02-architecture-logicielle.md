# Architecture logicielle — VinaFoodService

> Fait autorité sur le **code** (le besoin et l'architecture cible : [dossier d'analyse](../dossier-analyse/README.md),
> [architecture de la solution](../dossier-analyse/03_architecture/01_architecture_solution.md)). Décisions :
> [ADR](../adr/README.md). Où va chaque classe : [guide DDD / Clean / CQRS](06-guide-ddd-clean-cqrs.md). Normes :
> [04-normes-de-developpement](../normes/04-normes-de-developpement.md). Données : [MCD](../dossier-analyse/03_architecture/03_mcd_global.md).

## 1. Vue d'ensemble

| Projet | Technologie | Rôle |
|---|---|---|
| `backend/` | Java 25, Spring Boot 4.1, Maven, Spring Data JPA (HQL), Liquibase | API REST, monolithe modulaire, paquet racine `ca.vinaitsolution.vinafoodservice` |
| `frontend/` | React 19, TypeScript strict, Vite, TanStack Query, react-i18next, React Router | Portail web et console d'administration du tenant |
| `e2e/` | Playwright + axe-core | Parcours, accessibilité, 4 largeurs ; aucune donnée métier en dur (`donnees/*.json`) |
| `docker-compose.yml` | PostgreSQL 17 | Base locale ; rôles `vinafood_proprietaire` (migrations) et `vinafood_application` (API, soumise à la RLS) |

Ports locaux : PostgreSQL **55446**, API **8121**, client **5191** (55432, 8090 et 5180 sont pris par un autre projet du poste).

## 2. Modules (contextes métier)

Modules **livrés** : socle repris de la plateforme d'origine. Modules **à bâtir** : antibiogouvernance, selon
l'[architecture de la solution §3](../dossier-analyse/03_architecture/01_architecture_solution.md) et la
[matrice de traçabilité](../dossier-analyse/02_exigences/05_matrice_tracabilite.md).

| Module | État | Responsabilité |
|---|---|---|
| `commun` | **Livré** | Noyau minimal : `LocataireId`, `Acteur`, exceptions métier, pagination, horloge et identifiants injectés, sécurité, erreurs RFC 9457 |
| `referentiel` | **Livré** | Types d'identifiant patient configurables ; politiques de validation `AUCUNE`, `MOTIF`, `LUHN` ; catalogues génériques (valeurs datées, retrait sans suppression) et correspondances de codes source → valeur (une seule en vigueur par origine, historique) ; ports publiés `VerificationIdentifiants` et `ValeursCatalogue` |
| `patient` | **Livré** | Patient, identifiants chiffrés, recherche par empreinte, démasquage audité |
| `audit` | **Livré** | Journal de consultation sensible, en ajout seul ; **journal de configuration** ([ADR 0013](../adr/0013-journal-de-configuration-par-interception.md)) : toute commande annotée `@ModificationConfiguration` est journalisée par aspect dans sa transaction, version de l'objet, chaîne d'empreintes SHA-256 par tenant, vérification et export de preuve (CSV, JSON) |
| `locataire` | **Livré** | Registre des tenants (code, langues, fuseau, administrateur initial), suspension / réactivation ; port `RegistreLocataires` (commun) implanté ici : tenant inconnu ou suspendu refusé à chaque requête (ADR 0011). Export et destruction : modules `portabilite` et `locataire` |
| `identite` | **Livré (Spring Data JPA / Hibernate)** | Rôles du tenant (permissions déclarées par les modules), utilisateurs, attributions par portée (tenant ou installation) ; résolution des permissions **à chaque requête** (port `ResolutionPermissions`), portée par installation (`PorteeUtilisateur`) ; administrateur initial doté de l'administration des accès |
| `organisation` | **Livré** | Installations (période d'activité, fermeture, type tiré du catalogue que le tenant **désigne** dans ses paramètres, lu par le port `ValeursCatalogue`), unités ; port publié `RepertoireInstallations` lu par `patient` (portée « installation » d'un identifiant) |
| `parcours` | **Livré (Spring Data JPA / Hibernate)** | Séjours et mouvements (la sortie est un mouvement ; annulations A12/A13 marquées, localisation calculée) ; ports publiés `EnregistrementParcours` (admission, transfert, sortie, annulation) et `RepertoireSejours` ; lecture filtrée par la portée ; publie `MouvementEnregistre` (admission, transfert) dans l'unité de travail |
| `integration` | **Livré (Spring Data JPA / Hibernate)** | Connecteurs, réception HL7 v2 ADT et ORU^R01 (analyseur sans bibliothèque tierce), idempotence par MSH-10, rapprochement d'identité, file des exceptions ; atomicité par `UniteDeTravail` (ADR 0012) |
| `laboratoire` | **Livré (Spring Data JPA / Hibernate)** | Résultats et leurs versions (préliminaire, final, corrigé), traduction par les correspondances du tenant dans les catalogues qu'il **désigne** ; port publié `ReceptionResultats` |
| `configuration` | **Livré (Spring Data JPA / Hibernate)** | Session de l'utilisateur (permissions effectives, indicateurs visibles) ; composition du tableau de bord du tenant (indicateurs = stratégies du code, ordre et sélection = données du tenant), journalisée ; **formulaires** : champs typés liés aux catalogues, versions, publication par une autre personne ; port publié `RepertoireFormulaires` |
| `retention` | **Livré** | Durées de conservation par catégorie, purge par fonction de base à liste blanche ([ADR 0015](../adr/0015-purge-par-fonction-de-base-a-liste-blanche.md)), archivage et disposition ([ADR 0031](../adr/0031-archivage-dans-un-schema-dedie.md)) |
| `portabilite` | **Livré** | Export complet d'un tenant en flux ([ADR 0016](../adr/0016-export-de-portabilite-par-catalogue.md)) et registre des exports |
| `notification` | **Livré** | Destinataires désignés, boîte d'envoi transactionnelle, expédition SMTP planifiée ([ADR 0014](../adr/0014-notifications-par-boite-d-envoi.md)) |
| `incident` | **Livré** | Événements de sécurité, seuils de détection, rubriques et clôture |
| `pharmacie` | À bâtir | Ordonnances et administrations d'antimicrobiens reçues de GespharX (RDE/RAS) : molécule, dose, voie, fréquence, jour |
| `microbiologie` | À bâtir | Cultures, isolats, antibiogrammes S/I/R reçus de Softmic ; antibiogrammes cumulés (CLSI M39) |
| `consommation` | À bâtir | DDD, DOT, LOT ; jours-présence lus par le port `PresenceSejours` de `parcours`, administrations par un port publié de `pharmacie` |
| `decision` | À bâtir | Règles d'aide à la décision versionnées, dépistage, alertes (priorité, nouveauté, suppression, report) |
| `suivi` | À bâtir | Listes de travail, suivis d'usager et leur transfert, ligne du temps, verrou optimiste |
| `intervention` | À bâtir | Interventions, notes évolutives générées d'un modèle, signature électronique, PDF ([ADR 0028](../adr/0028-bibliotheque-pdf-pdfbox.md)), dépôt |
| `rapport` | À bâtir | Rapports préconfigurés et ad hoc, graphiques, exports PDF / XLSX / CSV |

## 3. Paquets et règles exécutables

Arborescence identique dans chaque module ([ADR 0002](../adr/0002-ddd-clean-architecture-paquets.md)) :

```
<module>/domaine/{entite, valeur, evenement, exception, service, politique, fabrique, port}
<module>/application/{commande, commande/gestionnaire, requete, requete/gestionnaire, vue, critere, validator, port, mappeur}
<module>/infrastructure/{persistance/{adaptateur, enregistrement, mappeur, sql}, <externe>/adaptateur, securite, evenement,
                         proprietes, config}
<module>/api/{controller, dto, mappeur, traducteur}
```

| Règle | Test |
|---|---|
| Le domaine ne dépend que de Java et des domaines ; aucune annotation de cadriciel | `ArchitectureTest` règles 1, 6 |
| L'application ne dépend ni de Spring, ni de Jakarta, ni de Jackson, ni de l'infrastructure, ni de l'API | règle 2 |
| L'API ne dépend ni de l'infrastructure ni des agrégats ; l'infrastructure ne dépend pas de l'API | règles 3, 3 bis |
| Un module ne dépend d'un autre que par ses `application.port`, `application.vue`, `domaine.evenement` | règle 4 |
| `now()` et `randomUUID()` interdits hors des adaptateurs communs | règle 7 |
| Aucun cycle, ni entre paquets ni entre modules | règle 8 |
| Chaque méthode de port `…Repository`/`…Lecture` reçoit un `LocataireId` ou un agrégat | règle 9 |
| Pas d'UUID brut dans les ports ; lectures bornées (`Page`, `Optional` ou `@ReferentielBorne`) | règles 10, pagination |
| Décodeur à secret partagé limité aux profils `local` et `test` | règle « secret partagé » |
| Suffixe ⇄ paquet dans les deux sens ; ports = interfaces ; messages = records ; exceptions = `ExceptionMetier` | `ResidenceTest` |
| Tout test suit Arrange / Act / Assert | `ConventionsTestsTest` (Java), règle ESLint `vinafood/structure-aaa` (TS) |
| Client : frontières de couches et de modules, nommage par dossier, aucun libellé en dur, a11y strict | ESLint `boundaries`, `vinafood/nommage`, `i18next`, `jsx-a11y` |

### Communication entre modules — exemple livré

```mermaid
flowchart LR
  subgraph patient
    G[CreerPatientValidator] --> P[port TypesIdentifiantPatient]
    A[TypesIdentifiantReferentielAdaptateur<br/>infrastructure.referentiel.adaptateur] -. implémente .-> P
  end
  subgraph referentiel
    V[port publié VerificationIdentifiants<br/>application.port] 
    VA[VerificationIdentifiantsAdaptateur] -. implémente .-> V
    VA --> VG[VerifierIdentifiantGestionnaire] --> POL[politiques LUHN / MOTIF / AUCUNE]
  end
  A --> V
  subgraph audit
    E[IdentifiantDemasqueEcouteur]
  end
  D[DemasquerIdentifiantGestionnaire] -- publie IdentifiantDemasque<br/>domaine.evenement, types neutres --> E
```

La règle de validation d'un identifiant n'existe qu'à un endroit (le module `referentiel`) ; le module `patient` la consomme
par un port publié, traduit par une couche anticorruption. Le module `audit` s'abonne à un événement publié par `patient`, de
façon **synchrone** : si la consignation échoue, la valeur démasquée n'est pas rendue.

## 4. Multi-tenant dans le code

| Mécanisme | Classe / objet |
|---|---|
| Tenant de la requête = revendication `locataire` du jeton validé | `ValidateurLocataire` (rejet à la validation), `ContexteLocataireJetonAdaptateur` |
| Tenant porté par chaque agrégat et reçu par chaque port de données | `LocataireId`, règle 9 d'ArchUnit |
| RLS : portée transactionnelle `app.locataire_id` | `PorteeLocataire` (adaptateur PostgreSQL), politiques `isolation_locataire` (Liquibase) |
| Rôle applicatif non propriétaire, sans `BYPASSRLS` | `docker/postgres/initdb`, `InspectionCatalogueTest` |
| Autre tenant → 404 | `RessourceIntrouvable` ; tests `doitIsoler…` |
| Clés de cache client préfixées du tenant | `clesPatient`, `clesReferentiel` |

## 5. Persistance

**Spring Data JPA et HQL** ([ADR 0009](../adr/0009-spring-data-jpa-pour-les-nouveaux-adaptateurs.md),
[ADR 0189](../adr/0189-portabilite-entre-sgbd-hql-et-ports-de-capacite.md)) : entités `…Jpa` et dépôts `…Depot` en infrastructure,
conversion entité ⇄ agrégat ou vue dans `…Mappeur`, `ddl-auto: none`. Un schéma et un changelog Liquibase par module ; contexte `demo`
pour le profil local, aucune donnée client versionnée.

Ce que HQL ne sait pas dire passe par un port de `commun.infrastructure`, implanté par SGBD et retenu par
`vinafood.persistance.sgbd` :

| Port | Rôle | PostgreSQL |
|---|---|---|
| `PorteeLocataire` | Tenant de la transaction, lu par l'isolation de la base | `set_config` et RLS forcée |
| `PorteePlateforme` | Registre des tenants visible par la console de l'éditeur | `set_config` et politique d'exception |
| `VerrouTransactionnel` | Verrou applicatif par clé, libéré avec la transaction | `pg_advisory_xact_lock` |

Les modules livrés avant cette règle gardent `JdbcClient` ou des requêtes natives jusqu'à leur lot de migration ; leurs classes sont
nommées dans `backend/src/test/resources/architecture/acces-sgbd-a-migrer.txt`, liste qui ne fait que raccourcir
([guide de migration](07-guide-migration-jpa-hql.md)).

## 6. Configuration dynamique et identifiants patient

| Élément | Où | Configurable par le tenant |
|---|---|---|
| Types d'identifiant (code, libellés, portée, validation, sensibilité, masque, unicité, motif) | `referentiel.type_identifiant` | Oui, API `/api/v1/referentiels/types-identifiant` |
| Algorithmes de validation | Stratégies `Politique…` du code, registre `PolitiquesValidationIdentifiant` | Choix et paramètre seulement |
| Chiffrement | `ChiffrementIdentifiantsAdaptateur` : AES-256-GCM, clé par tenant dérivée (HKDF), données associées tenant + type ; empreinte HMAC-SHA-256 | Non (invariant de sécurité) |
| Masque | `ValeurMasquee` : jamais plus de la moitié de la valeur visible | Nombre de caractères visibles (0–4) |
| Permissions | `ReglesAcces<Module>` (code) | Les rôles qui les regroupent |

## 7. Contrat d'API

- REST, `/api/v1`, ressources au pluriel en français ; erreurs **RFC 9457** (`type` = `urn:vinafood:probleme:<code>`, `code` stable,
  `erreurs[]` par champ, `instance` = `urn:vinafood:requete:<X-Request-Id>`), titre traduit selon `Accept-Language` (fr-CA, en-CA).
- **Édition concurrente** ([ADR 0040](../adr/0040-edition-concurrente-verrou-optimiste.md)) : la lecture d'un agrégat modifiable rend
  `ETag: "<version>"` ; sa modification exige `If-Match` (absent ⇒ 428 `commun.conflit.version-requise`), version dépassée ⇒ 409
  `commun.conflit.modification-concurrente` portant `auteur` (nom affiché) et `modifieLe`, rien d'autre.
- Une **valeur d'identifiant ne passe jamais dans une URL** : la recherche est `POST /api/v1/patients/recherches`.
- Collections paginées (`{elements, page, taille, total, totalPages}`, `taille ≤ 100`) ; référentiels bornés (≤ 200).
- Contrat versionné : [`docs/api/openapi.json`](../api/openapi.json), comparé au code par `ContratApiDocumentationTest`
  (régénération : `./mvnw verify -Dopenapi.regenerer=true`). Chaque opération a sa ligne dans
  [SLI/SLO/SLA](../performance/sli-slo-sla.md) (même test).

| Route | Permission |
|---|---|
| `GET /api/v1/referentiels/types-identifiant` | `referentiel.lire` |
| `POST /api/v1/referentiels/types-identifiant`, `…/{id}/activation`, `…/{id}/desactivation` | `referentiel.administrer` |
| `GET /api/v1/patients/{id}`, `POST /api/v1/patients/recherches` | `patient.lire` |
| `POST /api/v1/patients` | `patient.creer` |
| `POST /api/v1/patients/{id}/identifiants/{identifiantId}/demasquage` | `patient.identifiant.demasquer` |
| `GET /api/v1/referentiels/catalogues`, `…/{id}` (`ETag`), `…/{id}/valeurs`, `…/{id}/correspondances`, `GET /api/v1/referentiels/resolutions` | `referentiel.lire` |
| `POST /api/v1/referentiels/catalogues`, `…/{id}/valeurs`, `…/valeurs/{valeurId}/retrait`, `…/{id}/correspondances`, `…/correspondances/{correspondanceId}/remplacement` ; `PUT …/{id}` (`If-Match` exigé, ADR 0040), `PUT …/valeurs/{valeurId}` | `referentiel.administrer` |
| `GET /api/v1/installations`, `…/types`, `…/parametres`, `…/{id}/unites` | `organisation.lire` |
| `POST /api/v1/installations`, `…/parametres`, `…/{id}/unites`, `…/{id}/fermeture` | `organisation.administrer` |
| `GET /api/v1/plateforme/locataires`, `…/{id}` (jeton de portée plateforme seulement) | `plateforme.locataires.lire` |
| `POST /api/v1/plateforme/locataires`, `…/{id}/suspension`, `…/{id}/reactivation` (idem) | `plateforme.locataires.administrer` |
| `GET /api/v1/acces/permissions`, `…/roles`, `…/utilisateurs`, `…/utilisateurs/{id}/attributions` | `identite.lire` |
| `POST /api/v1/acces/roles`, `…/utilisateurs`, `…/utilisateurs/{id}/desactivation`, `…/reactivation`, `…/attributions`, `…/attributions/{attributionId}/retrait` | `identite.administrer` |
| Toute autre route | refusée (`denyAll`) |

## 8. Journalisation, audit et erreurs

- SLF4J ; seul `TraitementErreursController` journalise (ERROR une fois, avec pile, pour l'imprévu ; jamais pour une exception métier).
- Les objets qui portent une valeur d'identifiant masquent leur `toString()` (testé : `MasquageDesTracesTest`).
- Journal de **consultation** (preuve) distinct du journal applicatif : `audit.consultation_sensible`, en ajout seul (droits SQL
  `SELECT, INSERT`), sans la valeur révélée.
- **Écart connu** aux normes §3.4 : `ContexteJournal` (MDC) et l'intercepteur de journalisation des commandes ne sont pas encore
  livrés ; à faire avec la connexion OIDC.

## 9. Portes de qualité

| Porte | Backend | Frontend |
|---|---|---|
| Tests | 0 échec (`./mvnw verify`) | 0 échec (`npm run verifier`) |
| Couverture lignes (agrégé) | ≥ 96 % (JaCoCo) | ≥ 96 % (Vitest) |
| Couverture par classe / fichier ≥ 96 % | JaCoCo `CLASS` | Vitest `perFile` |
| Domaine 100 % lignes et branches | exigé | — |
| Analyse statique | Checkstyle 0, ArchUnit 0 | ESLint 0, `tsc` 0 |
| Mutation | PIT : MSI ≥ 80 %, domaine ≥ 90 % | Stryker : MSI ≥ 80 % |
| E2E | — | Playwright + axe-core, 4 largeurs |
| Performance (JMeter) | [`perf/`](../../perf/README.md), verdict par `verifier-slo` | — |

Les chiffres mesurés sur le socle avant la séparation (plateforme d'origine, 10 et 11 novembre 2026) ne valent plus pour VinaFoodService :
ils seront remesurés après le retrait des neuf modules non repris. Cadence : suite E2E complète, mutation et tirs JMeter **en fin de
semaine ou de nuit** (poste partagé).

## 10. Décisions ouvertes

| Sujet | Options | Statut |
|---|---|---|
| Persistance des adaptateurs | Spring Data JPA / Hibernate 7 pour les nouveaux adaptateurs (ADR 0009, tranché le 11 novembre 2026) ; migration de `referentiel`, `patient`, `audit`, `organisation`, `locataire` | Migration à planifier |
| Résolution des permissions | Résolues côté serveur par `identite` (livré) ; revendication `permissions` d'un jeton de tenant ignorée | Fait |
| Émetteur OIDC par tenant | Un émetteur configuré → registre par tenant | Planifié |
| Clé maîtresse par tenant (effacement cryptographique) | Dérivation d'une clé commune (actuel) → clé dédiée dans le coffre | Planifié |

## 11. Résultat des tests de mutation

Dernière exécution connue : socle de la plateforme d'origine, 10 novembre 2026 (MSI global 90,5 %, domaine 93,2 %). À remesurer
sur VinaFoodService. La porte PIT (`mutationThreshold` 80) n'impose pas encore le seuil de 90 % au seul domaine : à ajouter dans le
profil `pitest`.
