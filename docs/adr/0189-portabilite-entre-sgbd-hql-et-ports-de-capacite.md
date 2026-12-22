# ADR 0189 — Portabilité entre SGBD : JPA et HQL partout, capacités propres au SGBD derrière des ports

- **Statut :** Accepté · **Date :** 2026-12-21
- **Remplace :** [ADR 0008](0008-persistance-jdbc-liquibase.md) (accès par `JdbcClient`) · **Étend :** [ADR 0009](0009-spring-data-jpa-pour-les-nouveaux-adaptateurs.md)
- **Inchangés :** [ADR 0004](0004-multi-tenant-rls.md) et [ADR 0011](0011-portee-plateforme-et-registre-des-tenants.md) — sur PostgreSQL, la RLS reste **forcée** et le rôle applicatif sans `BYPASSRLS`

## Contexte

Consigne du 21 décembre 2026 : l'architecture doit supporter plusieurs bases de données ; employer Spring Data, JPA et HQL. Lecture
retenue : un client peut imposer un autre **SGBD** (portabilité), non plusieurs bases à la fois. PostgreSQL reste la référence de
production. Le second SGBD n'est pas choisi.

État mesuré avant cette décision : 151 classes accèdent directement au SGBD (`JdbcClient`, `createNativeQuery`, `nativeQuery`), avec
des constructions propres à PostgreSQL : 55 `ON CONFLICT`, 11 `DISTINCT ON`, 11 `SKIP LOCKED`, 8 verrous consultatifs, 6
`set_config`, des tableaux `uuid[]`, du `jsonb`. Le schéma tient en 123 fichiers SQL Liquibase propres à PostgreSQL (politiques RLS,
droits, fonctions, déclencheurs).

## Options

| Option | Pour | Contre | Retenue |
|---|---|---|---|
| 1. Rester sur PostgreSQL seul | Aucun coût ; SQL le plus expressif | Contraire à la consigne ; client perdu s'il impose son SGBD | Non |
| 2. Une variante SQL par SGBD et par requête | Performance maximale partout | Plus de 200 requêtes à écrire et à éprouver par SGBD ; divergence assurée | Non |
| 3. jOOQ ou autre générateur de SQL typé | SQL expressif et portable | Troisième style d'accès ; licence commerciale pour Oracle et SQL Server ; contraire à la consigne (JPA, HQL) | Non |
| 4. Isolation par le seul discriminant d'Hibernate (`@TenantId`) | Portable, y compris sur MySQL | Un seul rideau, dans l'application : une requête native, un défaut de mappage ou un accès hors Hibernate voit tous les tenants | Non, comme remplacement de l'isolation de la base ; possible en renfort |
| **5. HQL par défaut ; ports étroits pour ce que HQL ne sait pas dire** | Une seule écriture des requêtes ; code propre au SGBD borné et nommé ; second SGBD ajoutable sans toucher au métier | Migration de 131 classes à mener ; quelques requêtes moins directes | **Oui** |

## Décision

### 1. JPA et HQL pour tout accès aux données
Entités `…Jpa`, dépôts Spring Data `…Depot`, requêtes en HQL. Ni `JdbcClient`, ni `JdbcTemplate`, ni requête native hors des paquets
de dialecte. HQL (Hibernate 7) couvre plus que prévu ; ces constructions n'ont donc **pas** de port, qui n'aurait fait que doubler
Hibernate :

| Besoin | Écriture HQL | Éprouvé sur PostgreSQL par |
|---|---|---|
| Insertion idempotente | `insert into X (…) values (…) on conflict (…) do nothing` ; le nombre de lignes tranche | `ReservationConcurrentePostgresTest`, contrats des dépôts |
| Insérer ou remplacer | `… on conflict (…) do update set a = excluded.a` | `ParametresOrganisationContrat` |
| Réservation d'un lot de file | `PESSIMISTIC_WRITE` et `jakarta.persistence.lock.timeout = -2` (`ReservationFile`) | `ReservationConcurrentePostgresTest` |
| Première ligne par groupe | sous-requête et `row_number() over (partition by …)` | `PrestatairesSitesAdaptateurTest` |

### 2. Trois ports de capacité, dans `commun`
Ils ne concernent que l'infrastructure (aucun gestionnaire ne les voit) et vivent donc dans `commun.infrastructure`, non dans
`application.port`.

| Port | Contrat observable | Adaptateur PostgreSQL | Suite de contrat |
|---|---|---|---|
| `PorteeLocataire` | Le tenant vaut pour la transaction en cours ; hors transaction : refus ; oublié : aucune ligne visible | `set_config('app.locataire_id', …, true)` et RLS forcée | `PorteeLocataireContrat` |
| `PorteePlateforme` | Le seul registre des tenants devient visible (ADR 0011) | `set_config('app.portee', …, true)` | `PorteePlateformeTest` |
| `VerrouTransactionnel` | Verrou exclusif par clé, libéré à la fin de la transaction, attente bornée ou non | `pg_advisory_xact_lock`, `lock_timeout` | `VerrouTransactionnelContrat` |

Les adaptateurs vivent dans des paquets `…dialecte.<sgbd>.adaptateur` et sont retenus par `vinafood.persistance.sgbd`
(`VINAFOOD_SGBD`, `postgresql` par défaut) au moyen d'une annotation (`@DialectePostgresql`), jamais par une condition du code. Une
valeur sans adaptateur **empêche le démarrage** : pas de service sans isolation. Une clé de verrou garde son texte d'une version à
l'autre : deux versions en service pendant un déploiement doivent se bloquer.

### 3. Isolation du tenant par SGBD
Règle : un SGBD n'est admis que si la **base elle-même** refuse la ligne d'un autre tenant. L'adaptateur passe
`PorteeLocataireContrat`, dont les requêtes n'ont à dessein aucun filtre de tenant.

| SGBD | Mécanisme équivalent | Ce qu'il faudra traiter |
|---|---|---|
| PostgreSQL | RLS `FORCE`, variable de transaction | Livré |
| SQL Server | `SECURITY POLICY` avec prédicats `FILTER` et `BLOCK`, `SESSION_CONTEXT` | Le contexte est **de session**, pas de transaction : l'adaptateur doit l'effacer à la fin de la transaction, sinon le pool le transmet à la requête suivante. `READ_COMMITTED_SNAPSHOT` à activer (lectures non bloquantes supposées par le code) |
| Oracle | Virtual Private Database (`DBMS_RLS`), contexte applicatif posé par un paquet de confiance | Contexte de session, même remise à zéro ; disponibilité selon l'édition et la licence à vérifier ; `EXEMPT ACCESS POLICY` interdit au rôle applicatif |
| MySQL, MariaDB | **Aucun équivalent** : pas de politique par ligne | Vues à variable de session ou `@TenantId` ne sont pas un second rideau de même force. Non admis en base partagée ; une base dédiée par client serait la seule voie, par un ADR propre |

### 4. Schéma par SGBD
Les 123 fichiers publiés restent le changelog de PostgreSQL et ne sont jamais modifiés. Un second SGBD recevra **son** changelog maître
(désigné par `spring.liquibase.change-log`), partant d'un schéma de base consolidé plutôt que du rejeu de l'historique : tables,
contraintes de mêmes noms, règles d'isolation, droits, fonctions et déclencheurs réécrits. Ensuite, chaque story écrit ses changesets
pour chaque SGBD pris en charge. Aucun schéma de second SGBD n'est créé ici.

### 5. Cliquet
`AccesAuxDonneesTest` (suite d'architecture) refuse tout accès direct hors des paquets de dialecte, nommés un à un (deux à l'origine, six après le lot 5), et hors de la
liste nominative `backend/src/test/resources/architecture/acces-sgbd-a-migrer.txt` (131 classes). Il échoue si une classe **s'ajoute**
et si une classe **migrée y reste**.

### 6. Lots de migration
Un lot = un ou plusieurs modules, contrat inchangé et vert, nombre de requêtes vérifié sur les listes
([guide](../architecture/07-guide-migration-jpa-hql.md)).

| Lot | Modules (classes) | Difficulté |
|---|---|---|
| Fait (VF-63) | `organisation`, `notification`, `configuration`, verrous de `tarification`, `inventaire`, `menu`, `finance`, `integration` | — |
| 1 (fait, VF-65) | `incident` (1), `cout` (1), `synchronisation` (2), `prevision` (5), `production` (4), `recette` (2) | Faible : réglages d'une ligne par tenant, `on conflict` |
| 2 (fait, VF-66 et VF-67) | `integration` (4), `identite` (19), `referentiel` (7), `tarification` (3), `audit` (7 sur 8) | Moyenne : files, `jsonb` en texte, projections nombreuses |
| 3 (fait, VF-69 et VF-70) | `locataire` (13 sur 14), `pilotage` (8), `traiteur` (3), `menu` (4) | Moyenne à forte : portée plateforme, `DISTINCT ON`, colonnes `uuid[]` |
| 4 (fait, VF-71 à VF-73) | `approvisionnement` (13), `inventaire` (11), `finance` (17) | Forte : agrégats, `FILTER`, numérotation `RETURNING`, listes en paramètre, budgets de performance |
| 5 (fait, VF-69 et VF-74) | `retention` (4), et ce qui restera propre au SGBD : inspection du catalogue (`audit`), destruction d'un tenant (`locataire`), archivage et purge (`retention`), export (`portabilite`) | Lecture de l'archive et durées migrées en HQL ; le reste déplacé en paquets de dialecte, derrière leurs ports existants |

## Conséquences

- (+) Le code propre à PostgreSQL est nommé et ne peut plus croître ; un second SGBD se chiffre : trois adaptateurs, un schéma, les
  fonctions du lot 5.
- (+) Les verrous ont une seule écriture, éprouvée une fois ; cinq copies retirées.
- (−) **La portabilité n'est pas acquise.** Tant que la liste n'est pas vide, l'application ne tourne que sur PostgreSQL ; et rien
  n'est prouvé sur un autre SGBD avant d'y jouer les suites de contrat.
- (−) Points d'Hibernate à éprouver sur le second SGBD, non vérifiés ici : `on conflict` y devient un `MERGE`, dont la tenue sous
  concurrence dépend du SGBD ; la réservation d'un lot borné avec saut des lignes tenues peut y être refusée ou réécrite ; le tri des
  textes et des UUID y diffère.
- (−) Les entités lues par JPA sont suivies par la session : sur les gros volumes, projeter (`select new`) plutôt que charger.
- (−) Des index partiels ou des plans propres à PostgreSQL peuvent servir moins bien une requête réécrite : les budgets de l'ENF-12 se
  revérifient à chaque lot (tir JMeter).
- (−) Le jeu de démonstration et le jeu de volume restent propres à PostgreSQL.
