# ADR 0168 — Registres hors ligne : version lue par instant de dernière saisie, durée hors ligne paramétrable, purge des clés

- **Statut :** Accepté · **Date :** 2026-12-19 · **Story :** VF-40 · **Exigences :** EF-38, EF-58, ENF-15
- **Précise :** [ADR 0153](0153-synchronisation-de-la-tablette-ports-d-ecriture-publies-journal-des-cles-stockage-chiffre.md)
  (ports d'écriture publiés, journal des clés) ; applique l'[ADR 0040](0040-edition-concurrente-verrou-optimiste.md) à la durée
  hors ligne

## Contexte

VF-15 a livré la file de synchronisation pour deux types de saisie (constat de réception, compte d'inventaire). Trois points
restaient ouverts :
1. étendre la saisie hors ligne aux registres de production et de congélation et aux lots reçus, sans écraser en silence ce
   qu'une autre personne a saisi ;
2. rendre la durée hors ligne modifiable par le tenant ;
3. borner le journal des clés d'idempotence, qui ne fait que croître.

Les tables du registre de production (`production.production`) et du registre de congélation
(`inventaire.retrait_congelation`) ne portent pas de version : une production est remplacée par mets et par repas, une sortie
est ajoutée à l'historique du surplus congelé.

## Options

**Conflit d'une production ou d'une sortie du congélateur**
1. Ajouter une colonne `version` aux tables cibles et un verrou optimiste. Écarté : changement de schéma et des commandes en
   ligne de deux modules, pour un besoin propre à la tablette ; les écrans en ligne n'en ont pas l'usage.
2. Dernier écrit gagne. Écarté : ENF-15 et l'ADR 0102 exigent qu'aucune donnée ne soit écrasée sans choix explicite.
3. **Instant de dernière saisie lu** (`luLe`), comme le compte d'inventaire de VF-15 :
   - production : la tablette envoie l'instant de dernière saisie du mets qu'elle a lu dans les données du site ; le port refuse
     si une **autre personne** a saisi ce mets après cet instant (ou dès qu'une autre personne l'a saisi si `luLe` est absent) ;
   - sortie du congélateur : la tablette envoie l'instant du téléchargement ; le port refuse si une autre personne a sorti des
     portions du même surplus après cet instant.
   La même personne qui rejoue ses propres saisies n'est jamais en conflit avec elle-même.

**Saisies qui ajoutent** (surplus, mise au congélateur, lot) : elles créent une ligne sans en remplacer aucune ; aucune version
n'est lue. Leurs refus (lieu inconnu, portions dépassées) restent ceux des commandes.

**Durée hors ligne**
1. Paramètre de configuration de déploiement. Écarté : la durée dépend du site et des rotations du client, c'est une donnée du
   tenant (ADR 0005).
2. **Paramètre du tenant versionné** dans `synchronisation.parametres` (1 à 720 h, 72 h par défaut), remplacé sous `If-Match`,
   inscrit au journal de configuration, permission administrative distincte `synchronisation.parametrer` (une personne qui
   synchronise ne fixe pas sa propre fenêtre).

**Purge du journal des clés**
1. Partitionnement par date et suppression de partitions. Écarté : volume faible par tenant, complexité d'exploitation.
2. **Purge planifiée par tenant**, sur le planificateur du socle : pour chaque tenant actif, effacer les clés reçues avant
   `maintenant − durée du tenant − 5 min` (la tolérance d'horloge de la fenêtre), au plus 5 000 par passage, les plus anciennes
   d'abord ; horloge injectée ; un échec n'arrête pas les tenants suivants.

## Décision

- Trois ports d'écriture publiés : `production.RegistresProductionHorsLigne`, `inventaire.CongelationsHorsLigne`,
  `inventaire.LotsHorsLigne`. Chacun lit ce que la tablette doit télécharger et délègue l'écriture à la commande existante du
  module. Un `ExecutantOperation` par type, inscrit au registre de la configuration de `synchronisation`.
- Conflit des productions et des sorties par instant de dernière saisie lu (option 3).
- Données du site au moindre privilège : chaque bloc n'est joint qu'à qui détient la permission d'écriture du module cible sur le
  site (le registre de congélation exige aussi `inventaire.lire`, puisqu'il expose le registre du site).
- Durée hors ligne versionnée (option 2) et purge planifiée bornée (option 2), désactivable par
  `VINAFOOD_SYNCHRONISATION_PURGE_ACTIVE`, intervalle `VINAFOOD_SYNCHRONISATION_INTERVALLE` (1 h par défaut).

## Conséquences

- Positives : aucun changement de schéma des modules cibles ; mêmes règles et mêmes refus qu'en ligne ; le journal des clés reste
  borné par la fenêtre du tenant.
- Négatives :
  - La détection par instant compare des horloges du serveur (instant de saisie enregistré) : elle ne dépend pas de l'horloge de
    la tablette, mais deux saisies dans la même milliseconde ne sont pas départagées.
  - **Rejeu après purge** : si l'administrateur allonge la durée après une purge, une saisie plus ancienne que l'ancienne fenêtre
    mais dans la nouvelle, dont la réponse aurait été perdue, peut être appliquée une seconde fois. Le risque est limité aux
    saisies qui ajoutent ; les productions et sorties restent protégées par la version lue, les constats par la version de la
    réception. À rappeler sur l'écran d'administration (aide) et à arbitrer avec le client si une durée plus longue est prévue.
  - Le registre de congélation téléchargé est borné à 100 surplus congelables et 100 surplus au congélateur par site ; les
    denrées à inscrire en lot, à 500.
