# ADR 0123 — Journal des mouvements d'inventaire en ajout seul, inventaire théorique déduit, écritures sérialisées par site

- **Statut :** Accepté · **Date :** 2026-12-05 · **Story :** [VF-11](../stories/VF-11.md) · **Exigences :** EF-31, EF-32, EF-33, EF-35
- **S'appuie sur :** [ADR 0004](0004-multi-locataire-base-partagee-rls.md) (RLS forcée), [ADR 0005](0005-configuration-dynamique-par-catalogues.md)
  (référentiels du tenant), [ADR 0101](0101-portee-d-organisation-donneur-prestataire-fournisseur.md) (portée), [ADR 0103](0103-quantites-unites-et-conversions.md)
  (quantités avec unité)

## Contexte

EF-33 demande l'inventaire théorique de chaque site, alimenté par les réceptions (VF-09), la production et les pertes (VF-13),
le traiteur (VF-20) et les transferts. EF-32 demande des prises d'inventaire périodiques et l'ajustement motivé des écarts ;
EF-31 et EF-35 la valeur des stocks et les quantités entrées et utilisées. Une donnée d'inventaire sert de pièce justificative :
un solde modifié sans trace n'est pas auditable. Plusieurs saisies concurrentes sur un même site (réception, comptage,
production) ne doivent pas perdre une écriture ni valoriser deux fois le même stock.

## Options

Stockage : (a) **solde courant** par site et denrée, mis à jour ; (b) **journal en ajout seul** des mouvements, solde = somme ;
(c) journal + solde matérialisé.

Correction : (i) modifier ou supprimer le mouvement fautif ; (ii) **nouveau mouvement motivé** (ajustement).

Concurrence : (α) verrou optimiste sur un solde ; (β) **verrou consultatif transactionnel par site** (`pg_advisory_xact_lock`),
attente bornée.

Origine des mouvements des autres modules : (1) appel direct de `inventaire` depuis le module source ; (2) **événement de
domaine** du module source, auquel un abonné d'`inventaire` répond par un **point d'entrée applicatif** idempotent.

## Décision

**(b), (ii), (β), (2).**
- Table `inventaire.mouvement` : le rôle applicatif n'a que `SELECT` et `INSERT` (prouvé par un test sur
  `information_schema.role_table_grants`) ; aucune méthode du port ne modifie ni ne supprime un mouvement.
- Natures du MCD, invariants du domaine (le solde en dépend) : `ENTREE` (> 0), `SORTIE_PRODUCTION`, `SORTIE_TRAITEUR`,
  `PERTE` (< 0), `TRANSFERT`, `AJUSTEMENT` (≠ 0). Le signe est vérifié par le domaine et par une contrainte `CHECK`.
- Un ajustement porte un **motif** (catalogue du tenant désigné `inventaire.motifs-ajustement`) ou une **origine** (prise
  d'inventaire). **L'écart est figé au compte** : chaque ligne comptée garde le théorique et l'écart du moment du compte ; la
  terminaison écrit un ajustement par écart non nul, origine `PRISE`, sans recalculer le théorique. Une réception ou une
  sortie enregistrée entre le compte et la terminaison ne fausse donc pas l'ajustement (coupure d'inventaire).
- Quantités tenues dans l'**unité principale** de la denrée (conversion à la saisie, 3 décimales).
- Écritures d'un site sérialisées par `pg_advisory_xact_lock(hashtextextended('inventaire:<tenant>:<site>', 0))` dans une
  transaction `READ COMMITTED` dédiée, `lock_timeout` 15 s ; au-delà : 409 `inventaire.site.occupe`.
- Point d'entrée `EnregistrerMouvementGestionnaire` : idempotent par `(tenant, site, type d'origine, identifiant d'origine,
  denrée)` — le site fait partie de la clé pour qu'un transfert (une origine, deux sites, deux mouvements de signes opposés)
  reste possible
  (contrainte unique + vérification sous verrou) ; il servira aux abonnés des événements de `approvisionnement` (réception →
  `ENTREE`) et de `production` (production → `SORTIE_PRODUCTION`, perte → `PERTE`) sans qu'`inventaire` dépende de ces modules.
- Lecture publiée pour les autres modules : `inventaire.application.port.StocksTheoriques` (au plus 6 000 denrées par appel).
- **Dérogation à l'ADR 0009 (persistance en Spring Data JPA)** : le journal, les prises et leurs lignes sont écrits et lus par
  `JdbcClient` avec des requêtes paramétrées nommées (`InventaireSql`), les paramètres de l'inventaire restent en JPA. Motifs :
  un journal en ajout seul n'a pas d'entité à synchroniser (JPA y invite à `merge`/`delete`, que les grants refusent) ; le
  verrou consultatif, l'upsert d'une ligne de comptage (`ON CONFLICT`), le verrou `FOR UPDATE` de la prise en cours et les
  agrégats du théorique, de la valeur et du bilan (`SUM … GROUP BY`) s'écrivent directement en SQL. Les contrats de port sont
  exécutés contre l'adaptateur JDBC comme contre la doublure ; aucun SQL n'est concaténé.

## Conséquences

- **Positives** : chaque solde est explicable par ses mouvements ; aucune écriture perdue ; une erreur se corrige par un
  ajustement visible ; les modules sources restent indépendants.
- **Négatives** : le solde est une agrégation (index `(locataire, site, denrée)`) ; au-delà de quelques centaines de milliers de
  mouvements par site, une matérialisation (option c) deviendra nécessaire — à mesurer par le plan JMeter vf11.
- **À suivre** : les abonnés aux événements de VF-09 et VF-13 sont écrits à la fusion de ces stories ; le transfert entre sites
  (deux mouvements de signes opposés) attend sa story.
