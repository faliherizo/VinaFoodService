# ADR 0160 — Journal budgétaire alimenté par des abonnés après validation, régularisation idempotente, prévisionnel calculé à la lecture

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-22](../stories/VF-22.md) · **Exigences :** EF-51, EF-52, EF-53
- **S'appuie sur :** [ADR 0003](0003-cqrs-sans-event-sourcing.md) (CQRS), [ADR 0050](0050-lecture-composee-bornee.md) (lecture
  composée bornée), [ADR 0104](0104-recommandations-explicables-par-strategies.md) (facteurs publiés),
  [ADR 0131](0131-abonnes-de-l-inventaire-a-la-production-et-aux-pertes.md) (abonnés par événement),
  [ADR 0135](0135-module-finance-charges-internes-et-production-centralisee.md), [ADR 0147](0147-controle-des-prix-factures-calcule-a-la-lecture.md),
  [ADR 0148](0148-demandes-de-credit-et-de-charge-machine-a-etats-et-double-controle.md), [ADR 0159](0159-budgets-par-site-revisions-approuvees-et-seuils-du-tenant.md)

## Contexte

Les engagements, les comptes à payer et les débours (EF-51) naissent dans d'autres modules : la commande envoyée
(approvisionnement), la réception attestée (approvisionnement), la facture saisie (finance, VF-21), le transfert reçu entre sites
(finance, VF-23), les demandes de crédit et de charge émises (VF-21). Le prévisionnel hebdomadaire du prestataire (EF-52) dépend
des présences prévues (prévision), des menus approuvés (menu) et des coûts de revient (cout). Il faut décider comment la finance
apprend ces faits sans lire les tables des autres modules ni alourdir leurs transactions, et comment elle reste juste quand un
fait arrive deux fois ou dans le désordre.

## Options

Alimentation : (a) lecture à la volée des tables des autres modules ; (b) **journal d'écritures en ajout seul, alimenté par des
abonnés aux événements publiés, après validation de la transaction source, chacun dans sa propre transaction** ; (c) boîte
d'envoi transactionnelle (outbox) et relais.

Justesse des achats : (1) une écriture par événement ; (2) **régularisation : l'abonné relit l'achat (commande, réception,
facture) et inscrit l'écart entre ce que le journal devrait porter et ce qu'il porte**.

Prévisionnel : (α) saisi seulement ; (β) **calculé à la lecture (présences prévues × coût par convive du menu servi), remplaçable
semaine par semaine par une saisie du prestataire** ; (γ) calculé par lot et stocké.

## Décision

**(b), (2), (β).**

- **Journal** (`finance.ecriture`) : écritures datées au jour, signées, d'une nature — `ENGAGEMENT`, `COMPTE_A_PAYER`, `DEBOURS`,
  `CHARGE_INTERNE`, `AJUSTEMENT` — et d'une source — `COMMANDE`, `RECEPTION`, `FACTURE`, `DEBOURS`, `TRANSFERT`, `DEMANDE` — sur un
  site, avec le fait d'origine (commande, facture, transfert, demande) et une pièce lisible. Unique par (source, fait, nature,
  site) : un événement rejoué n'inscrit rien (`ON CONFLICT DO NOTHING`). RLS forcée, clé `(locataire_id, id)`.
- **Abonnés** (`ImputationAchatsEcouteur`, `ImputationFinanceEcouteur`) : `@TransactionalEventListener(AFTER_COMMIT,
  fallbackExecution = true)`, exécutés dans une transaction `REQUIRES_NEW` (`ImputationIsoleeAdaptateur`). Un échec n'annule
  jamais le fait source ; il est journalisé (type d'événement, tenant, classe de l'exception — aucune donnée personnelle).
- **Régularisation d'un achat** (`RegularisationAchat`, service du domaine) : sur `BonDeCommandeEmis`, `ReceptionAttestee` ou
  `FactureSaisie`, l'abonné relit l'achat par le port `AchatsFinance`. Engagement cible : 0 dès que l'achat est reçu ou facturé,
  sinon la valeur de la commande. Compte à payer cible : le montant facturé, sinon la valeur reçue. L'écart avec le journal est
  inscrit ; un ordre d'arrivée quelconque converge vers le même état.
- **Charges internes et ajustements :** un transfert reçu inscrit `CHARGE_INTERNE` +montant au site bénéficiaire et −montant au site
  d'origine ; une demande de crédit émise inscrit `AJUSTEMENT` −montant au site de la facture, une demande de charge +montant.
- **Débours** : saisis à la main sur une facture (`finance.budget.saisir`), date au plus aujourd'hui, montant positif ; ils ne
  dépassent jamais le solde à payer de la facture (409 `finance.debours.depasse-le-solde`).
- **Agrégats :** réalisé = comptes à payer + charges internes + ajustements ; à payer = comptes à payer + ajustements − débours ;
  engagé = engagements. Les cumuls se lisent agrégés par site et par jour, puis se découpent selon la fréquence (ADR 0159).
- **Prévisionnel hebdomadaire** (`CalculPrevisionnel`) : pour chaque repas prévu, convives × coût par convive du menu approuvé
  servi ce jour-là ; un convive prend un plat de chaque type offert, réparti également entre les recettes du type. Les lacunes sont
  publiées en facteurs (ADR 0104) : repas prévus sans menu, menus sans prévision, recettes non chiffrées, coûts partiels. Le
  prestataire peut **saisir** le montant d'une semaine (`finance.previsionnel.saisir`, sites de sa portée) ; la semaine affiche
  alors la source `SAISI`, sinon `CALCULE`. Au plus 20 sites par lecture (422 `finance.previsionnel.trop-de-sites`).
- **Lectures des autres modules** par ports publiés seulement : `PresencesFinance`, `MenusFinance`, `CoutsRecettesFinance`,
  `PrestatairesFinance`, `AchatsFinance` (couches anticorruption dans `finance.infrastructure`).

## Options écartées

- **(a) lecture à la volée :** violerait l'isolement des modules ; la consommation d'un exercice relirait toutes les commandes.
- **(c) outbox :** garantie de livraison plus forte, mais un relais et une table par module pour un besoin que la régularisation
  rattrape au fait suivant ; à reprendre avec l'intégration (VF-27).
- **(1) une écriture par événement :** un rejeu ou un désordre (facture avant réception) laisserait engagement et compte à payer
  faux.
- **(α) saisi seulement :** EF-52 attend un prévisionnel dérivé des menus et des présences.
- **(γ) lot stocké :** périmé dès qu'un menu ou une prévision change.

## Conséquences

- La finance reste cohérente à terme : après un échec d'abonné, le fait suivant du même achat rétablit le journal ; un achat
  sans fait suivant reste à reprendre (suite : outbox ou reprise, VF-27).
- Refuser une demande de crédit ou de charge n'annule pas l'ajustement inscrit à son émission (point ouvert).
- `ReceptionAttestee` porte désormais la commande reçue (`Origine`), champ neutre, sans changement pour l'inventaire.
- Le coût d'une lecture de consommation croît avec le nombre de sites et de jours écrits ; l'index (locataire, site, date) et
  l'agrégation SQL le tiennent dans le budget L3 (`docs/performance/sli-slo-sla.md`).
