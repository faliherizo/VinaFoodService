# ADR 0108 — Conversions par denrée vers l'unité principale, en attendant les attributs des unités

- **Statut :** Accepté · **Date :** 2026-12-04 · **Story :** VF-02 · **Exigences :** EF-29, EF-30
- **Amende :** [ADR 0103](0103-quantites-unites-et-conversions.md) (mise en œuvre des conversions)

## Contexte
L'ADR 0103 retient des unités, référentiel du tenant, portant **leur dimension** (masse, volume, unité) et **leur facteur** vers
l'unité de base de la dimension ; seules les conversions **entre** dimensions (ml → g d'une denrée, caisse → unités) seraient des
conversions par denrée.

Au moment de VF-02 :
- les valeurs d'un catalogue du module `referentiel` n'ont que code, libellés, ordre et période de vigueur ; l'ADR 0106 reporte
  les attributs typés des valeurs (dimension, facteur) ;
- le catalogue doit pourtant convertir dès maintenant l'unité de commande d'un article (caisse de 18 kg) et les unités employées
  par les recettes (VF-04) vers l'unité dans laquelle la denrée se compte.

## Décision
- Chaque denrée a une **unité principale**, fixée à la création (conversions et articles s'y rapportent) ; elle ne se modifie pas.
- Une denrée porte au plus **20 conversions** « 1 unité = facteur × unité principale », facteur `BigDecimal` strictement positif,
  au plus 1 000 000, au plus 6 décimales ; l'unité principale ne se convertit pas en elle-même. Chaque conversion est une donnée
  du tenant, même entre unités d'une même dimension (1 g = 0,001 kg).
- Chaque **article** d'un fournisseur porte son propre facteur (unités principales par unité de commande) : deux fournisseurs
  vendent la même denrée en caisses de tailles différentes, une conversion « caisse » unique ne suffirait pas.
- Une conversion absente reste une erreur explicite (`catalogue.conversion-absente`, ADR 0103) quand un module en aura besoin.
- Une unité retirée de son catalogue reste admise dans une conversion qui la citait déjà ; tout nouveau choix doit être en vigueur.

## Options écartées
- **Ajouter dès maintenant la dimension et le facteur aux valeurs du référentiel** : change le contrat publié de `referentiel`
  et son écran, hors du périmètre de VF-02 ; reporté avec les attributs typés (ADR 0106).
- **Une table d'unités propre au catalogue** : dédoublerait le référentiel du tenant (ADR 0005) et ses écrans.
- **Facteur seulement sur la conversion de la denrée, pas sur l'article** : faux dès qu'un second fournisseur emballe autrement.

## Conséquences
- (+) Conversions exactes et explicites, sans flottant ; aucune supposition sur une unité inconnue.
- (−) Le tenant saisit aussi les conversions d'une même dimension (g ↔ kg) pour chaque denrée qui les emploie.
- Quand les valeurs du référentiel porteront dimension et facteur, les conversions d'une même dimension se déduiront et les
  conversions saisies resteront prioritaires ; aucune donnée saisie ne sera perdue.
