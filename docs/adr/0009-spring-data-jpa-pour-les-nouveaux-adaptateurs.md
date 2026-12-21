# ADR 0009 — Spring Data JPA (Hibernate) pour les adaptateurs de persistance des nouvelles stories

- **Statut :** Accepté · **Date :** 2026-11-11 · **Modifie :** [ADR 0008](0008-persistance-jdbc-liquibase.md) · **Étendu par :**
  [ADR 0189](0189-portabilite-entre-sgbd-hql-et-ports-de-capacite.md) (HQL pour les recherches dynamiques aussi ; plus de `JdbcClient` hors dialecte)

## Contexte
L'ADR 0008 a retenu `JdbcClient` et du SQL écrit à la main. L'utilisateur a tranché le 11 novembre 2026 : les manipulations de
données des **nouvelles** stories passent par **Spring Data JPA avec Hibernate** (version courante : Spring Data JPA 4.1,
Hibernate ORM 7.4) ; les modules existants seront migrés plus tard. (Une première version de cet ADR retenait Spring Data
JDBC ; l'utilisateur a précisé le même jour qu'il visait JPA / Hibernate.)

## Options
1. Statu quo (`JdbcClient` partout) : refusé par l'utilisateur.
2. Spring Data JDBC : écarté par l'utilisateur au profit de JPA.
3. **Spring Data JPA + Hibernate 7**, avec des garde-fous qui préservent l'architecture.

## Décision
Option 3, à partir du module `identite` (rôles et attributions).
- **Le domaine reste sans annotation** : Hibernate manipule des entités JPA dédiées, suffixe **`…Jpa`**, dans
  `infrastructure/persistance/jpa` ; un `…Mappeur` convertit entités JPA ⇄ agrégats et vues. Aucune entité JPA ne sort de
  l'infrastructure (règles ArchUnit inchangées).
- Les interfaces Spring Data (`JpaRepository`) se nomment **`…Depot`** (`infrastructure/persistance/depot`) ; le suffixe
  `…Repository` reste réservé aux ports du domaine (`ResidenceTest`).
- **Liquibase reste seul maître du schéma** : `spring.jpa.hibernate.ddl-auto: none` ; `spring.jpa.open-in-view: false`
  (aucun chargement paresseux hors de la transaction de l'adaptateur).
- **Multi-tenant inchangé** : l'adaptateur `…RepositoryAdaptateur` est transactionnel et appelle `PorteeLocataire` avant tout
  accès (le gestionnaire de transactions JPA partage la connexion avec `JdbcClient`) ; la RLS reste le second rideau. Les
  lectures passent par des requêtes dérivées **filtrées explicitement** par `locataireId` (ex. `findByLocataireIdAndId`).
- Insertion : `EntityManager.persist` puis `flush` dans l'adaptateur, pour traduire la violation d'unicité (état SQL 23505,
  `ViolationUnicite`) en exception métier ; mise à jour : `merge`.
- Les **listes paginées** utilisent `Pageable` / `Page` de Spring Data ; les recherches dynamiques complexes peuvent rester en
  `JdbcClient`.
- Les **suites de contrat** des ports restent le filet : la migration d'un module existant n'est acceptée que si son contrat
  passe à l'identique contre le nouvel adaptateur.

## Conséquences
- (+) Moins de SQL écrit à la main ; collections d'éléments (`@ElementCollection`) gérées par Hibernate.
- (−) Deux styles coexistent jusqu'à la migration des modules livrés (`referentiel`, `patient`, `audit`, `organisation`,
  `locataire`) — à planifier.
- (−) Les clés primaires composites `(locataire_id, id)` restent en base ; l'entité JPA est identifiée par `id` (UUID unique)
  et porte `locataire_id`, filtrée explicitement par les requêtes.
- (−) Vigilance : pas de cascade implicite entre agrégats, pas d'association JPA entre modules (références par identifiant).
