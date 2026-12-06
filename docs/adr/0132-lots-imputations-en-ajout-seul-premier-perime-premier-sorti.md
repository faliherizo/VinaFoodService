# ADR 0132 — Lots de denrées par imputations en ajout seul, consommation du premier périmé, sans valorisation propre

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-12](../stories/VF-12.md) · **Exigences :** EF-34, EF-44
- **S'appuie sur :** [ADR 0123](0123-journal-des-mouvements-d-inventaire-en-ajout-seul.md) (journal en ajout seul, verrou du
  site), [ADR 0124](0124-valorisation-de-l-inventaire-au-cout-moyen-pondere.md) (coût moyen pondéré),
  [ADR 0005](0005-configuration-dynamique-par-catalogues.md) (paramètres du tenant)

## Contexte

EF-34 demande la date de péremption des denrées en inventaire, par site. Une même denrée arrive en plusieurs livraisons, chacune
avec sa péremption ; il faut savoir ce qui reste de chacune et laquelle utiliser d'abord. Le journal des mouvements est en ajout
seul (ADR 0123) et la valeur du stock vient du coût moyen pondéré de la position (ADR 0124). Le MCD pose
`LOT {id, denree_id, peremption, congele_le, quantite_restante}`, `LOT }o--|| LIEU_STOCKAGE` et `LOT ||--o{ MOUVEMENT`.

## Options

1. **Quantité restante mise à jour** sur la ligne du lot (UPDATE) à chaque sortie.
2. **Imputations en ajout seul** : la quantité restante d'un lot est la somme de ses imputations signées (création, mouvement,
   congélation), chacune rattachée au mouvement du journal qui l'a produite.
3. **Lot porté par chaque mouvement** : chaque sortie désigne le lot qu'elle consomme (saisie du lot à chaque utilisation).

Pour l'ordre de consommation : (a) premier entré, premier sorti ; (b) **premier périmé, premier sorti** (FEFO) ; (c) choix du
lot par la personne à chaque sortie.

Pour la valeur : (i) coût d'achat propre à chaque lot (FIFO valorisé) ; (ii) **aucune valeur propre**, le lot ne porte que
quantité et péremption.

## Décision

**Option 2, ordre (b), valeur (ii).**
- `inventaire.lot` (écrit une fois) et `inventaire.imputation_lot` : SELECT et INSERT seulement pour le rôle applicatif, RLS forcée,
  clé `(locataire_id, id)`. Le `quantite_restante` du MCD est **calculé** (somme des imputations), jamais stocké.
- Un lot n'existe que s'il porte une péremption ou un numéro de lot du fournisseur ; il peut nommer son lieu de stockage (port
  publié `organisation.RepertoireLieuxStockage`). Une entrée sans l'un ni l'autre reste **hors lot**.
- Points d'entrée qui créent un lot : `EnregistrerMouvementCommande.Mouvement.lot` (facultatif) pour une entrée qui porte un coût
  — l'abonné de la réception (VF-10) le renseignera — et `POST …/sites/{siteId}/lots` pour inscrire en lot une partie du stock
  déjà présent hors lot (péremption exigée, quantité ≤ position − somme des lots), sans mouvement au journal.
- Chaque mouvement négatif (sortie, perte, ajustement négatif, écart de prise) est imputé aux lots du site **sous le verrou du
  site** par la stratégie `PolitiqueConsommationLots` ; la seule offerte, `PolitiqueConsommationPremierPerime`, prend la
  péremption la plus proche, les lots sans péremption en dernier, puis le plus ancien, puis l'identifiant (ordre total). Ce que les
  lots ne couvrent pas est pris hors lot.
- Un ajustement positif reste hors lot : on ne devine pas la péremption d'un stock retrouvé.
- Le lot ne porte **aucune valeur** : la valeur reste celle de la position au coût moyen pondéré (ADR 0124). Valoriser par lot
  imposerait un FIFO valorisé, contredirait la valeur déjà figée sur chaque mouvement et donnerait deux valeurs différentes du même
  stock selon l'écran.
- « Approche de l'échéance » : péremption ≤ aujourd'hui + **délai d'échéance du tenant** (1 à 90 jours, 3 par défaut), ajouté
  aux paramètres de l'inventaire (`delaiEcheanceJours`, versionnés). Les alertes (VF-14) liront la même règle ; VF-12 n'expose
  que la lecture `GET …/lots?aEcheance=true`.

## Conséquences

- **Positives** : historique complet de chaque lot, sans UPDATE ; la saisie d'une sortie n'exige pas de choisir un lot ;
  l'ordre FEFO réduit les pertes par péremption ; la valeur du stock ne change pas avec l'arrivée des lots.
- **Négatives** : la quantité restante se calcule (index `(locataire_id, lot_id)`) ; l'ordre physique réel peut différer de
  l'ordre FEFO — une prise d'inventaire le corrige par ses ajustements. Un lot n'est jamais « rouvert » : une erreur se corrige
  par un mouvement compensatoire.
- **Ouvert** : l'abonné de réception (VF-10) doit passer péremption et numéro de lot au point d'entrée ; d'autres stratégies
  (choix manuel du lot) pourront s'ajouter derrière le même port.
