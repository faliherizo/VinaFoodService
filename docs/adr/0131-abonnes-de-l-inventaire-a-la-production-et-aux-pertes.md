# ADR 0131 — Abonnés de l'inventaire à la production et aux pertes : sortie à l'échelle des portions, correction par annulation

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-10](../stories/VF-10.md) (intégration production → inventaire) ·
  **Exigences :** EF-33, EF-35, EF-45, EF-46
- **S'appuie sur :** [ADR 0123](0123-journal-des-mouvements-d-inventaire-en-ajout-seul.md) (point d'entrée idempotent),
  [ADR 0125](0125-production-et-registres-en-ajout-seul-evenements-pour-l-inventaire.md) (événements `ProductionEnregistree`,
  `PerteEnregistree`)

## Contexte

VF-13 publie `ProductionEnregistree` (portions produites d'un mets, avec les portions de la déclaration précédente quand elle est
corrigée) et `PerteEnregistree` (perte d'une denrée ou d'un mets, avec la perte qu'elle corrige). L'inventaire théorique (EF-33)
doit en tenir compte : la production consomme les ingrédients de la recette, la perte d'une denrée la retire du stock. Les
registres de la production sont en ajout seul : une correction est une nouvelle écriture qui remplace la précédente.

## Options

Production : (a) sortie de la nouvelle quantité totale sous une origine unique (impossible : l'origine est unique par denrée) ;
(b) **sortie de la différence de portions**, sous une origine dérivée de la production et des deux déclarations.

Correction de perte : (i) différence entre la nouvelle perte et ce que la perte corrigée a écrit (fausse dès la deuxième
correction : la perte corrigée n'a écrit qu'une différence) ; (ii) **chaque perte écrit sa propre quantité ; la correction annule
ce que la perte corrigée a écrit** sous une origine dérivée « annulation ».

Composition de la recette : lue par le port publié `recette.application.port.CompositionsRecettes` (composition prévue de la
version active), derrière un port d'`inventaire` (`CompositionsInventaire`).

## Décision

**(b), (ii)**, abonnés synchrones dans la transaction de l'écriture du registre.
- Production : ingrédient × |différence| ÷ portions de base, 3 décimales, dans l'unité de la recette (convertie par le point
  d'entrée) ; `SORTIE_PRODUCTION` si la différence est positive, `AJUSTEMENT` positif si elle est négative. Origine `PRODUCTION`,
  identifiant `nameUUIDFromBytes(production:précédentes:portions)`. Un ingrédient que l'inventaire refuse (denrée retirée, unité
  inconvertible) est laissé de côté plutôt que de bloquer la saisie de la production.
- Perte de denrée : `PERTE` de toute la quantité, origine `PERTE` et identifiant de la perte. Correction : `AJUSTEMENT` qui rend ce
  que la perte corrigée a écrit (lu par `MouvementsOrigineLecture`), origine `PERTE` et identifiant
  `nameUUIDFromBytes(annulation:<perte corrigée>)`, puis `PERTE` de la nouvelle quantité. Une perte de mets n'écrit rien (la
  production a déjà sorti ses ingrédients).
- Auteur des mouvements : `registre-production` (l'événement ne nomme pas la personne).

## Conséquences

- **Positives** : un événement rejoué n'écrit rien ; une suite de corrections reste juste ; `inventaire` ne dépend que des
  événements et des ports publiés.
- **Négatives** : la sortie suit la composition **prévue** de la recette, pas la consommation réelle ; deux déclarations identiques
  (mêmes portions précédentes et nouvelles) d'une même production partagent une origine — la seconde n'écrit rien (cas d'un aller-retour
  20 → 10 → 20 → 10).
- **À suivre** : consommation réelle saisie par la cuisine ; auteur réel transporté par l'événement ; ingrédients écartés signalés
  au tableau de bord.
