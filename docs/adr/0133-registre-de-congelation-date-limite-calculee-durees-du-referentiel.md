# ADR 0133 — Registre de congélation : date limite calculée, durées de conservation du référentiel du tenant, denrée congelée en lot enfant

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-12](../stories/VF-12.md) · **Exigences :** EF-44
- **S'appuie sur :** [ADR 0132](0132-lots-imputations-en-ajout-seul-premier-perime-premier-sorti.md) (lots),
  [ADR 0005](0005-configuration-dynamique-par-catalogues.md) (référentiels du tenant),
  [ADR 0125](0125-production-et-registres-en-ajout-seul-evenements-pour-l-inventaire.md) (surplus de production)

## Contexte

EF-44 demande un registre de congélation : date, durée de conservation, quantités, emplacement, **date limite d'utilisation
calculée**, traçabilité. On congèle des denrées (viande reçue, pain) et des surplus de production (mets en portions, VF-13). Les
durées dépendent des pratiques du client : elles ne peuvent pas être figées dans le code.

## Options

Durée : (a) nombre de jours saisi à chaque congélation ; (b) **valeur d'un catalogue du référentiel désigné pour
`inventaire.durees-conservation`, dont le code est une période ISO 8601** (« P3M », « P14D ») ; (c) durée par famille d'aliments.

Denrée congelée : (i) simple mention au registre, sans effet sur les lots ; (ii) **nouveau lot, enfant du lot d'origine**, dont la
péremption devient la date limite d'utilisation.

Sortie du congélateur : (x) modifier l'inscription ; (y) **retraits en ajout seul** pour un surplus ; mouvements de l'inventaire
pour une denrée.

## Décision

**(b), (ii), (y).**
- `inventaire.congelation` et `inventaire.retrait_congelation` : SELECT et INSERT seulement, RLS forcée. L'inscription fige le
  nom du produit, le nom du lieu, le code de la durée et la date limite `congele_le + durée` (jamais saisie).
- Durée : valeur en vigueur du catalogue désigné ; seules les valeurs dont le code est une période positive d'au plus 24 mois
  sont proposées et acceptées (`inventaire.duree.inconnue` sinon). Le libellé reste celui du tenant (fr-CA, en-CA).
- Jour de congélation : aujourd'hui par défaut, au plus 7 jours en arrière, jamais dans le futur.
- **Denrée** : prise d'un lot du site (non déjà congelé) ou du stock hors lot, dans la limite de ce qui reste ; un lot enfant est
  créé au congélateur (lieu de stockage du site), péremption = date limite, imputations `CONGELATION` −q au parent, +q à
  l'enfant, sous le verrou du site. La valeur et la quantité de la position ne changent pas. Le lot congelé se consomme ensuite
  par les mouvements, en premier périmé (ADR 0132) ; un retrait au registre est refusé (409
  `inventaire.congelation.retrait-par-inventaire`).
- **Surplus** : action explicite du chef, lu par le port publié `production.SurplusPublies` ; refusé s'il est périmé au jour de
  congélation ; portions congelées ≤ portions du surplus (toutes congélations comprises). Les retraits sont en ajout seul,
  jamais au-delà du reste. Un surplus n'entre pas dans la valeur de l'inventaire (sa valeur est au registre de production).
- Le registre se lit par date limite croissante ; « au congélateur » exclut ce qui ne reste plus ; l'échéance (dépassée,
  proche) suit le délai du tenant (ADR 0132).

## Conséquences

- **Positives** : la date limite ne peut pas être mal calculée ; les durées suivent les pratiques du client sans code ; la
  congélation d'une denrée garde la traçabilité vers son lot d'origine.
- **Négatives** : un code de catalogue non ISO est ignoré (la valeur n'est pas proposée) ; le registre fige le nom du lieu.
- **Ouvert** : congélation automatique d'un surplus à l'inscription (abonnement à l'événement de VF-13) — non retenue : le chef
  décide ; le hors-ligne de la tablette (VF-15) reprendra ces commandes dans sa file.
