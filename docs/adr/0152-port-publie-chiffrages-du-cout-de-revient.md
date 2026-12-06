# ADR 0152 — Port publié `ChiffragesPublies` : chiffrage par ingrédient du coût de revient

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-20](../stories/VF-20.md) · **Exigences :** EF-28
- **S'appuie sur :** [ADR 0121](0121-cout-previsionnel-par-convive-calcule-a-la-lecture.md) (port `CoutsPublies`),
  [ADR 0151](0151-simulation-de-scenarios-attribution-sequentielle-recalcul-a-la-lecture.md) (simulation de scénarios)

## Contexte

La simulation (ADR 0151) doit faire varier le prix d'une denrée, calculer les besoins d'achat par denrée face au stock et
valoriser les pertes. Le port publié `CoutsPublies` ne rend que le coût par portion d'une recette : il ne dit ni quelles
denrées elle consomme, ni en quelle quantité, ni à quel coût unitaire. Le module `menu` ne peut pas lire les tables du coût
ni du bottin (isolation des modules).

## Options

(a) Élargir `CoutsPublies` aux lignes : tous ses consommateurs (menu, pilotage) recevraient une vue plus lourde.
(b) Lire les compositions de `recette` et les prix de `tarification` depuis `menu` : la conversion d'unités et le choix de
l'offre seraient refaits hors du coût, au risque d'écarts.
(c) **Un second port publié, `ChiffragesPublies`**, qui expose le chiffrage déjà calculé par `ChiffrageDesRecettes` : par
recette, son nom, ses portions de base et, par ingrédient, la denrée, son nom, son unité principale, la quantité dans cette
unité et le coût unitaire de l'offre retenue.

## Décision

**(c).** `cout.application.port.ChiffragesPublies#chiffrages(LocataireId, CoutsPublies.Demande)` rend une liste de
`ChiffragePublieVue` ; il réutilise la `Demande` de `CoutsPublies` et donc sa borne (500 recettes, refus explicite au-delà) et
sa date des prix. L'adaptateur `ChiffragesPubliesAdaptateur` (infrastructure du coût) délègue à `ChiffrageDesRecettes`, le même
service que l'écran du coût : la quantité est celle de la ligne de coût (unité principale), le coût unitaire celui de
l'offre retenue (absent sans offre). Côté menu, la couche anticorruption `ChiffragesMenuAdaptateur` ramène la quantité à la
portion (division par les portions de base). La vue ne porte aucun prix fournisseur nominatif ni code produit.

## Conséquences

- Positives : une seule source de vérité pour les conversions et le choix de l'offre ; `CoutsPublies` reste inchangé.
- Négatives : un second port à maintenir dans `cout` ; un ingrédient inconvertible publie une quantité absente, que la
  simulation compte comme coût partiel.
- La lecture des coûts reste soumise à `cout.lire` : c'est le consommateur (`menu`) qui retire les montants à qui ne peut pas
  les lire, comme pour `CoutsPublies`.

## Complément — le stock disponible lu par la simulation

La simulation lit aussi le stock théorique des denrées du site. `inventaire` dépend déjà de `approvisionnement`, qui dépend de
`menu` : un adaptateur de `menu` qui lirait `inventaire` créerait un cycle entre modules. Le port `menu.application.port.StocksMenu`
appartient donc au consommateur (`menu`) et son implémentation, `inventaire.infrastructure.menu.adaptateur.StocksMenuAdaptateur`,
vit chez le fournisseur : elle somme par denrée les quantités de `StocksTheoriques` du site. C'est le même patron que
`CibleReprise` : le sens des dépendances entre modules est conservé, et ArchUnit (`aucunCycleEntreModules`) le vérifie.
