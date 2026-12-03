# ADR 0012 — Unité de travail pour une commande qui écrit dans plusieurs modules

- **Statut :** Accepté · **Date :** 2026-11-11

## Contexte
Jusqu'à la réception des messages ADT, chaque commande n'écrivait que dans son module, et la transaction était portée par l'adaptateur de persistance
(`@Transactional`). La réception d'un message ADT (module `integration`) inscrit un patient (`patient`) **puis** ouvre un
séjour (`parcours`) par leurs ports publiés : si le séjour est refusé (numéro de visite déjà utilisé, chronologie invalide),
le patient déjà inscrit resterait seul, sans message pour le justifier. La couche application n'importe aucun cadriciel
(règle 3 de CLAUDE.md) et ne peut donc pas porter `@Transactional`.

## Options
1. `@Transactional` sur le contrôleur de réception : rejeté (la frontière de cohérence est une décision du cas d'utilisation,
   pas du protocole ; elle disparaîtrait pour une réception par file de messages).
2. Saga avec compensation (retirer le patient inscrit) : rejeté (complexité ; un patient « fantôme » resterait visible entre
   deux étapes ; inutile dans un monolithe modulaire à base unique, ADR 0001).
3. Événement de domaine et traitement différé par module : reporté (pertinent quand les modules seront séparés ; ici il
   retarderait l'admission visible par la VinaFoodService).
4. **Port d'application `UniteDeTravail` (`<T> T executer(Supplier<T>)`), implanté en infrastructure par `TransactionTemplate`.**

## Décision
Option 4, déclarée par le module qui orchestre (`integration.application.port.UniteDeTravail`). Le gestionnaire de réception
exécute le traitement de l'événement dans l'unité ; les adaptateurs appelés (patient, parcours) s'y joignent et appliquent
chacun `PorteeLocataire` (RLS). Toute exception annule l'ensemble ; la **trace** du message (statut `EXCEPTION`, motif codé)
est écrite **après**, hors de l'unité annulée.

## Conséquences
- (+) Tout ou rien vérifié sur PostgreSQL réel (`IntegrationControllerTest#doitAnnulerToutLeTraitementQuandLeSejourEstRefuse`).
- (+) L'application reste sans cadriciel ; la doublure de test compte les exécutions.
- (−) Les modules concernés doivent partager la même base (vrai aujourd'hui, ADR 0001) ; une séparation future imposera
  l'option 3, par un nouvel ADR.
- Un autre module qui orchestre plusieurs écritures déclare son propre port de même forme (pas de port transversal tant
  qu'un seul module en a besoin).
