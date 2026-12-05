# ADR 0115 — Gabarit de recette : substituts déclarés par composante, variante lue sans être enregistrée

- **Statut :** Accepté · **Date :** 2026-12-04 · **Story :** [VF-05](../stories/VF-05.md) · **Exigences :** EF-02 (gabarit
  dont des composantes sont des catégories substituables, sans créer de recette ; la substitution recalcule coût et
  nutrition) ; ENF-24, ENF-35
- **S'appuie sur :** [ADR 0113](0113-versions-de-recette-immuables-allergenes-calcules-mise-a-l-echelle.md) (versions
  immuables, allergènes calculés à la lecture, un seul arrondi), [ADR 0108](0108-conversions-par-denree-vers-l-unite-principale.md)
  (unités convertibles par denrée), [ADR 0005](0005-configuration-dynamique-par-catalogues.md) (catégories du tenant)

## Contexte

Le client veut des recettes **gabarits** : « Sauté de protéines » se sert au poulet, au tofu ou à la dinde, et cela ne doit
pas multiplier les recettes du bottin. La substitution garde la recette et recalcule le coût et la nutrition. Les recettes
sont pourtant **standardisées** (EF-01) : une cuisine suit la quantité écrite. Deux questions sont à trancher :
- **quelles** denrées peuvent remplacer une composante, et en **quelle quantité** ;
- **où vit** le choix : dans la recette, dans une nouvelle recette ou dans la lecture.

## Facteurs de décision

- **Standardisation** : chaque variante servie est connue d'avance, avec sa quantité, et la conseillère l'approuve.
- **Exactitude** : une protéine ne remplace pas une autre à poids égal (1,2 kg de tofu pour 1,5 kg de poulet). La commande
  (VF-09) et le coût (VF-06) en dépendent.
- **Sécurité alimentaire** : les allergènes affichés sont ceux de la variante servie.
- **Aucune référence figée** : la « catégorie » est celle du catalogue du tenant.

## Options

1. **Catégorie libre** : la ligne désigne une catégorie, et toute denrée active de cette catégorie convient, à la même
   quantité.
2. **Substituts déclarés par composante** : la ligne garde sa denrée prévue et déclare au plus 10 substituts de la même
   catégorie, chacun avec sa quantité et son unité, approuvés avec la version.
3. **Une recette par variante**, liées entre elles.

## Décision

**Option 2.**
- `Ingredient` porte une liste de `Substitut(DenreeId, Quantite)`, d'au plus 10 éléments, distincts entre eux et de la
  denrée prévue. Une version qui en a au moins un est un **gabarit**.
- La **catégorie** se vérifie dans l'application (à la saisie et à l'activation) par le port `DenreesRecette`, qui publie la
  catégorie de la denrée. Elle appartient au catalogue : le domaine `recette` ne la connaît pas.
- Les substituts sont **immuables** avec leur version (table `recette.substitut`, même déclencheur que les ingrédients).
- La **variante** est une **lecture** : `GET …/versions/{n}?substitution=rang:denrée`. Le domaine calcule le contenu
  effectif (`ContenuVersion.substituer`), puis la mise à l'échelle et les allergènes s'appliquent à ce contenu. Rien n'est
  enregistré. Le coût (VF-06) et le menu (VF-08) liront le même contenu effectif.
- Le **bottin** (filtre d'allergène exclu) reste sur la composition prévue.

## Conséquences

- **Positives** : chaque variante est écrite, quantifiée et approuvée (EF-01 tient). Le bottin ne compte qu'une recette par
  mets (EF-02). Les allergènes suivent la variante, et un seul calcul sert la fiche, le coût et le menu.
- **Négatives** : la conseillère déclare les substituts un à un, et une nouvelle denrée de la catégorie n'est proposée
  qu'après une nouvelle version. Une lecture peut porter 60 choix (URL plus longue, bornée).
- **Suivi** : la nutrition (VF-05b) exige une unité de masse désignée par le tenant. Le filtre du bottin « exclure aussi les
  variantes » se décidera avec VF-08.

## Options écartées

- **Option 1** : une denrée ajoutée au catalogue entrerait dans les recettes sans approbation, et la quantité supposée
  identique fausserait commande, coût et nutrition. C'est contraire à la standardisation (EF-01).
- **Option 3** : contraire à la lettre d'EF-02 (« sans créer de recette ») ; le bottin, l'unicité du mets et les versions
  se compliqueraient.
