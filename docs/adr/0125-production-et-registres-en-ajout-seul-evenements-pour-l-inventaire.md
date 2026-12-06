# ADR 0125 — Production par repas et par mets en portions, registres des surplus et des pertes en ajout seul, événements publiés pour l'inventaire

- **Statut :** Accepté · **Date :** 2026-12-05 · **Story :** [VF-13](../stories/VF-13.md) · **Exigences :** EF-45, EF-46, EF-50, EF-63
- **S'appuie sur :** [ADR 0003](0003-cqrs-sans-event-sourcing.md) (CQRS), [ADR 0005](0005-configuration-dynamique-par-catalogues.md)
  (référentiels du tenant), [ADR 0040](0040-edition-concurrente-verrou-optimiste.md) (paramètres versionnés),
  [ADR 0103](0103-quantites-unites-et-conversions.md) (quantités décimales), [ADR 0116](0116-cout-de-revient-calcule-a-la-lecture-prix-du-fournisseur-du-site.md)
  (coût de revient, coût partiel)

## Contexte

Le chef d'un site saisit chaque jour ce qu'il a planifié, produit et servi (EF-45), ce qui reste en surplus et ce qui se perd
(EF-46), pertes classées par catégories et causes du tenant (EF-50) ; une perte supérieure à la production enregistrée est un
contrôle de cohérence (EF-63). Ces écritures alimenteront l'inventaire (sorties de production, mouvements de perte, VF-11), le
réemploi des surplus par le menu (EF-48, VF-19) et les alertes (VF-14), qui ne sont pas encore bâtis — et `production` ne doit
pas dépendre d'eux. La tablette hors ligne (VF-15) resynchronisera plus tard ces mêmes écritures.

## Options

Unité de la production : (a) unité de la recette (kg, L) ; (b) **portions**.

Correction d'une production : (i) nouvelle ligne à chaque saisie ; (ii) **une ligne par repas et par mets, corrigée sur place**
(écriture native `INSERT … ON CONFLICT DO UPDATE`, auteur et instant retenus).

Correction d'une perte ou d'un surplus : (α) mise à jour ; (β) **ajout seul : une perte se corrige par une nouvelle écriture
motivée qui la remplace** (`corrige_id`, une seule correction par perte, contrainte d'unicité) ; un surplus ne se corrige pas.

Valeur d'une perte : (1) calculée à la lecture ; (2) **figée à l'écriture** (coût par portion du mets au site et au jour, port
publié `cout.CoutsPublies`) ; denrée : non valorisée tant que le coût de lot n'existe pas (VF-11).

Diffusion : (A) appel direct de l'inventaire ; (B) **événements du domaine** publiés après l'écriture (`ProductionEnregistree`,
`SurplusDisponible`, `PerteEnregistree`), types du JDK seulement.

## Décision

**(b), (ii), (β), (2), (B).**
- Une production porte les portions planifiées, produites et servies d'un mets (recette ayant une version active) à un repas
  (site, jour, type de repas désigné pour `production.types-repas`). Le servi suppose le produit et ne le dépasse pas.
- L'écart |produit − planifié| / planifié × 100 au-delà du **seuil du tenant** (0 à 100 %, 10 % par défaut) — ou un mets non
  planifié produit — exige un motif (EF-27, EF-63).
- Un surplus se rattache à la production du même repas et du même mets si elle existe ; sa date limite vaut, sans saisie, le jour
  du repas plus la **durée de conservation du tenant** (1 à 30 jours, 2 par défaut) ; sa conservation découle du type du lieu de
  stockage choisi.
- Une perte de **mets** au-delà du produit du même mets (au même repas ; sans repas, sur la journée) exige `confirmerDepassement`
  ; la confirmation est retenue (`depassement_confirme`) pour l'écart production / consommation (VF-31).
- Seuil et durée sont les **paramètres de production du tenant**, versionnés (`ETag` / `If-Match`) et consignés au journal de
  configuration.
- La valeur d'une perte n'est rendue qu'à qui détient `cout.lire` sur le site.
- `ProductionEnregistree` porte les portions précédentes pour qu'un abonné ne sorte que la différence ; il n'est publié que si
  le produit change.

## Conséquences

- **Positives** : l'historique des pertes est intact (exigence d'architecture « historique en ajout seul ») ; une
  resynchronisation de la tablette corrige au lieu de dupliquer ; l'inventaire, le menu et les alertes s'abonneront sans toucher
  `production`.
- **Négatives** : la maquette montre des quantités en kg et en L pour la production — écart consigné ; la valeur figée d'une
  perte ne suit pas un prix corrigé après coup ; la publication synchrone, sans boîte d'envoi, peut perdre un événement si
  l'abonné échoue après l'écriture.
- **Suivi** : VF-11 s'abonne à `ProductionEnregistree` et `PerteEnregistree` (mouvements `SORTIE_PRODUCTION` et `PERTE`) ;
  VF-19 consomme `SurplusDisponible` ; une boîte d'envoi transactionnelle sera décidée avec le premier abonné.

## Options écartées

- **(a)** : une recette produit des portions ; convertir en kg ou en L suppose un rendement par recette que le bottin ne porte pas.
- **(i)** : chaque correction de la tablette doublerait la production du jour.
- **(α)** : effacerait la trace d'une perte déclarée puis contestée.
- **(1)** : la valeur d'une perte de juin changerait avec le prix de décembre.
- **(A)** : `production` dépendrait de modules à venir et les couplerait à leur ordre de livraison.
