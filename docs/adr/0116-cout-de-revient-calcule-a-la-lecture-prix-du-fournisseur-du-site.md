# ADR 0116 — Coût de revient calculé à la lecture, au prix du fournisseur du site ; coût partiel ; bornes par type de plat

- **Statut :** Accepté · **Date :** 2026-12-04 · **Story :** [VF-06](../stories/VF-06.md) · **Exigences :** EF-08, EF-10, EF-12 ;
  ENF-11, ENF-24, ENF-35
- **S'appuie sur :** [ADR 0112](0112-prix-en-ajout-seul-listes-chargees-et-quarantaine.md) (prix en vigueur à une date),
  [ADR 0108](0108-conversions-par-denree-vers-l-unite-principale.md) (unité principale, facteur de l'article),
  [ADR 0113](0113-versions-de-recette-immuables-allergenes-calcules-mise-a-l-echelle.md) (version active immuable),
  [ADR 0104](0104-recommandations-explicables-par-strategies.md) (résultat expliqué), [ADR 0005](0005-configuration-dynamique-par-catalogues.md)

## Contexte

Le coût de revient d'une recette (EF-08) dépend de ses quantités, des coûts unitaires et du **fournisseur du site** (EF-10) :
deux sites desservis par des contrats différents n'ont pas le même coût pour la même recette. Les prix s'ajoutent sans cesse
(listes chargées, VF-03) et une version active ne change pas. Il reste à trancher :
- **quand** calculer : à l'écriture (coût enregistré) ou à la lecture ;
- **quel prix** retenir quand plusieurs fournisseurs du site vendent la même denrée, en conditionnements différents ;
- **que faire** d'un ingrédient sans prix ou d'une unité inconvertible ;
- **où vivent** les bornes des intervalles (EF-12), puisque « plat principal » n'est pas une notion du logiciel.

## Options

1. **Coût enregistré** à chaque changement de prix ou de version, par site.
2. **Coût calculé à la lecture**, pour un site et une date, par un service du domaine `cout`, depuis les ports publiés de
   `recette`, `catalogue`, `tarification` et `organisation`.

Prix d'une denrée : (a) le prix du contrat le plus récent ; (b) l'offre **la moins chère par unité principale** parmi les
articles actifs des fournisseurs qui desservent le site, ayant un prix en vigueur.

Ingrédient sans prix : (i) compté à 0 $ ; (ii) **coût partiel** signalé, exclu du classement ; (iii) recette sans coût.

Bornes : (α) deux bornes uniques du tenant ; (β) **bornes par type de plat**, données du tenant.

## Décision

**Option 2, prix (b), ingrédient (ii), bornes (β).**
- Aucun coût n'est stocké. La lecture est bornée : une page d'au plus 100 recettes, au plus 6 000 denrées.
- Coût unitaire d'une offre = prix de l'article ÷ facteur de son conditionnement (unités principales par unité de commande).
  La moins chère l'emporte, puis le plus petit identifiant de fournisseur, puis d'article. Chaque ligne publie le fournisseur,
  l'article et le prix retenus (ADR 0104).
- Les lignes sont sommées sans arrondi. Le coût de la recette et le coût par portion sont arrondis **une seule fois**, au cent
  (demi supérieur).
- Une ligne sans prix ou inconvertible n'est **jamais comptée à 0 $**. La recette est **partielle** : sa somme est un minimum
  (« au moins … »), et elle n'a pas d'intervalle.
- Les bornes sont fixées par **type de plat** (valeur du catalogue désigné `recette.types-plat`) dans `cout.bornes_intervalle`.
  Elles sont versionnées (ADR 0040) et consignées au journal de configuration. Un type sans bornes n'est pas classé : c'est
  ainsi que le tenant désigne ses « plats principaux ».

## Conséquences

- **Positives** : le coût suit immédiatement un nouveau prix ou une nouvelle version, sans recalcul planifié ni donnée
  périmée. Le calcul est expliqué ligne par ligne. Aucune notion de plat principal n'est figée dans le code. Le même service
  chiffrera le menu et la variante (VF-08).
- **Négatives** : chaque lecture relit prix et articles. C'est acceptable pour une page bornée (budget SLO du §4.1), mais un
  rapport sur des milliers de recettes (VF-24) demandera une agrégation dédiée. La « moins chère » ignore les quantités
  minimales de commande et la disponibilité.
- **Suivi** : VF-08 chiffrera la variante servie et le menu, et appliquera EF-22 (pas deux « plus cher » au même repas). Si
  le client veut un fournisseur **préféré** par site plutôt que le moins cher, ce sera une stratégie sélectionnable (ADR 0104).

## Options écartées

- **Option 1** : il faudrait recalculer à chaque liste de prix, pour chaque site et chaque recette. Un coût enregistré est
  périmé dès qu'un prix change, et l'écriture se multiplierait sans demande.
- **Prix (a)** : un site desservi par deux contrats aurait un prix arbitraire, et l'écart de conditionnement serait ignoré.
- **Ingrédient (i)** : sous-estime le coût en silence (annotation 1 de la maquette 07).
- **Ingrédient (iii)** : masque le coût connu et empêche de repérer l'ingrédient à chiffrer.
- **Bornes (α)** : un dessert et un plat principal n'ont pas la même échelle de coût, et EF-12 ne vise que les plats
  principaux.
