# ADR 0147 — Contrôle des prix facturés calculé à la lecture, prix de référence à la date de livraison, tolérances du tenant

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-21](../stories/VF-21.md) · **Exigence :** EF-43
- **S'appuie sur :** [ADR 0003](0003-cqrs-sans-event-sourcing.md) (CQRS), [ADR 0005](0005-configuration-dynamique-par-catalogues.md)
  (aucune référence figée), [ADR 0050](0050-lecture-composee-bornee.md) (lecture composée bornée),
  [ADR 0101](0101-portee-d-organisation-donneur-prestataire-fournisseur.md) (portée d'organisation),
  [ADR 0104](0104-recommandations-explicables-par-strategies.md) (facteurs publiés),
  [ADR 0135](0135-module-finance-charges-internes-et-production-centralisee.md) (module `finance`)

## Contexte

EF-43 demande de contrôler chaque semaine les prix facturés par les fournisseurs contre les prix convenus, et d'en tirer des
demandes de crédit ou de charge. Le prix convenu appartient à la tarification (VF-03) ; la quantité réellement gardée, à la
réception de l'approvisionnement (VF-10). La facture du fournisseur, elle, n'existe nulle part encore. Il faut décider où vit la
facture, quand le contrôle se calcule, quel prix sert de référence, comment les petits écarts sont tolérés et comment le contrôle
reste borné.

## Options

Moment du contrôle : (a) **calculé à la lecture**, à partir des factures enregistrées ; (b) figé à la saisie de la facture, ligne
par ligne ; (c) traitement par lot hebdomadaire qui écrit un rapport.

Prix de référence : (1) le prix de la commande ; (2) **le prix convenu au contrat en vigueur à la date de livraison, sinon le prix
de la liste en vigueur ce jour-là** ; (3) le prix en vigueur à la date de la facture.

Tolérance : (α) aucune ; (β) un pourcentage fixé dans le code ; (γ) **un pourcentage et un montant en dollars, donnée du tenant
versionnée**, le pourcentage du contrat l'emportant sur celui du tenant pour un prix convenu.

Accès aux autres modules : (i) jointures SQL vers les tables de la tarification et de l'approvisionnement ; (ii) **ports publiés**
`PrixConvenusPublies` (tarification) et `ReceptionsPubliees` (approvisionnement), lus par des couches anticorruption du module
`finance`.

## Décision

**(a), (2), (γ), (ii).**

- **Facture fournisseur** (`finance.facture`, `finance.ligne_facture`) : en-tête (numéro unique par fournisseur, date, commande
  envoyée rattachée, devise) et 1 à 100 lignes (denrée de la commande, quantité facturée, prix unitaire facturé). Elle est en
  **ajout seul** ; le nom du fournisseur et la désignation des denrées sont figés à la saisie. La date de la facture ne dépasse pas
  « aujourd'hui », calculé en UTC (horloge injectée).
- **Contrôle à la lecture** (`ControlePrix`, service du domaine) : une facture entre dans la semaine ISO de sa date. Pour chaque
  ligne, `ecartPrix = qf × (pf − pc)` et `ecartQuantite = (qf − qr) × pc`, arrondis au cent, où `qr` est la quantité gardée à la
  réception attestée (livrée − retournée) et `pc` le prix de référence à la date de livraison.
- **Statuts :** `SUSPENDU` (réception non attestée : rien à comparer), `SANS_PRIX` (ni prix convenu ni prix de liste en vigueur),
  `CONFORME` (deux composantes nulles), `SOUS_LE_SEUIL` (composantes non nulles mais tolérées), `EN_ECART` (au moins une
  composante hors tolérance). La composante de prix est tolérée si `|pf − pc| × 100 ≤ pc × pourcentage` ou si son montant tient
  dans la tolérance en dollars ; la composante de quantité, si son montant tient dans la tolérance en dollars. L'écart retenu est
  la somme des composantes non tolérées ; son signe donne la suite : **crédit** s'il est positif, **charge** s'il est négatif.
- **Facteurs publiés (ADR 0104) :** chaque ligne rend le prix de référence et sa source (`CONTRAT` ou `LISTE_PRIX`), le prix
  facturé, les quantités facturée et reçue, les deux écarts, les tolérances appliquées et la demande en cours qui la porte.
- **Tolérances** (`finance.parametres_controle`) : pourcentage (0 à 100, au centième) et montant (0 à 100 000 $, au cent),
  remplacés sur la version lue par `finance.parametrer` et journalisés comme configuration. Par défaut : 0 % et 0 $.
- **Bornes (ADR 0050) :** au plus 300 factures par semaine filtrée ; au-delà, 422 `finance.controle.trop-de-factures` plutôt
  qu'un résultat tronqué. Les réceptions sont lues en une fois, les prix une fois par facture ; les lignes sont paginées en
  mémoire, les indicateurs valent pour toute la semaine filtrée.
- **Portée (ADR 0101) :** le donneur d'ordre voit tout le tenant, le prestataire ses sites, le fournisseur rattaché ses seules
  factures. Un fournisseur ou un site filtré hors portée rend une page vide.

## Options écartées

- **(b) figé à la saisie :** un prix convenu corrigé ou une réception attestée après la facture laisserait un contrôle périmé.
- **(c) lot hebdomadaire :** une table de résultats à tenir à jour et un ordonnanceur pour un volume que la lecture bornée sert.
- **(1) prix de la commande :** il peut lui-même être faux ; EF-43 vise le prix convenu.
- **(3) date de facture :** le prix applicable est celui du jour où la marchandise est livrée, pas celui du jour où elle est facturée.
- **(β) pourcentage fixé :** contraire à ADR 0005 ; chaque donneur d'ordre a sa politique de tolérance.
- **(i) jointures :** violeraient l'isolement des modules et la règle de résidence.

## Conséquences

- Le contrôle reflète toujours l'état courant des prix et des réceptions ; une demande, elle, fige les facteurs de son écart
  (ADR 0148).
- Le coût d'une lecture croît avec le nombre de factures de la semaine ; la borne de 300 et le filtre fournisseur/site le tiennent
  dans le budget L3 (`docs/performance/sli-slo-sla.md`).
- La tarification publie `PrixConvenusPublies` et l'approvisionnement `ReceptionsPubliees` ; leurs tables restent privées.
- Le chargement automatisé des factures (EDI, SAP — VF-27) remplira les mêmes tables par le même cas d'utilisation.
