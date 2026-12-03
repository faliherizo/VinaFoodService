# ADR 0003 — CQRS sans event sourcing

- **Statut :** Accepté · **Date :** 2026-11-09

## Contexte
Les écrans VinaFoodService lisent beaucoup (registres, chronologies, tableaux de bord) et écrivent peu ; les lectures traversent souvent
plusieurs agrégats.

## Options
1. Même modèle pour lire et écrire (agrégats chargés pour afficher des listes) : requêtes N+1, agrégats déformés par l'affichage.
2. **CQRS** : commandes sur des agrégats, requêtes sur des projections SQL ; même base.
3. CQRS + event sourcing : historique natif, mais complexité (versionnement d'événements, reconstruction) disproportionnée.

## Décision
Option 2. Une **commande** = un record `…Commande` + un `…Gestionnaire` (méthode `traiter`) qui charge l'agrégat par un port
`…Repository`. Une **requête** = un record `…Requete` + un `…Gestionnaire` qui lit une **vue** par un port `…Lecture`, sans jamais
charger d'agrégat. L'historique exigé est assuré par des tables d'historique et le journal d'audit.

## Conséquences
- (+) Lectures paginées optimisées et indexées ; agrégats petits.
- (−) Deux chemins de code par entité ; les tests de contrat de port gardent les deux cohérents.
- Une opération de lecture à effet de bord **d'audit** (démasquage) reste une requête : elle publie un événement de domaine que le
  module `audit` consigne avant que la valeur ne soit rendue.
