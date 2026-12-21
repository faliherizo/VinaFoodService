# ADR 0008 — Persistance `JdbcClient` + Liquibase, sans ORM

- **Statut :** **Remplacé par l'[ADR 0189](0189-portabilite-entre-sgbd-hql-et-ports-de-capacite.md)** (JPA et HQL partout ; Liquibase conservé) ; auparavant modifié par l'[ADR 0009](0009-spring-data-jpa-pour-les-nouveaux-adaptateurs.md) (Spring Data JPA / Hibernate pour les nouvelles stories) · **Date :** 2026-11-09

## Contexte
L'isolation repose sur la RLS et sur des requêtes toujours filtrées par tenant ; les lectures sont des projections paginées.
Les agrégats sont des objets du domaine sans annotation de cadriciel.

## Options
1. JPA/Hibernate : annotations dans le domaine ou double modèle, requêtes générées moins visibles, chargements implicites.
2. Spring Data JDBC (repositories dérivés) : modèle d'agrégat imposé par le cadriciel.
3. **`JdbcClient` avec SQL explicite paramétré** dans des classes `…Sql`, conversion par des `…Mappeur`, schéma par **Liquibase**.

## Décision
Option 3. Paramètres nommés uniquement, jamais de concaténation de valeur ; tri par **liste blanche** (correspondance codée champ →
colonne). Un changelog Liquibase par module ; changeset publié jamais modifié ; contextes `demo` (local) et `test`.

## Conséquences
- (+) SQL lisible et revu, plans d'exécution maîtrisés, aucune annotation dans le domaine.
- (−) Code de conversion à écrire et tester (mappeurs couverts par tests unitaires et tests de contrat des ports).
