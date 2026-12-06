# ADR 0134 — Transfert intersite en deux temps, verrous d'un seul site par transaction, séparation des tâches au-delà d'un seuil

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-23](../stories/VF-23.md) · **Exigence :** EF-54
- **S'appuie sur :** [ADR 0003](0003-cqrs-sans-event-sourcing.md) (CQRS), [ADR 0005](0005-configuration-dynamique-par-catalogues.md)
  (référentiels du tenant), [ADR 0101](0101-portee-d-organisation-donneur-prestataire-fournisseur.md) (portée d'organisation),
  [ADR 0123](0123-journal-des-mouvements-d-inventaire-en-ajout-seul.md) (journal en ajout seul, verrou consultatif par site),
  [ADR 0124](0124-valorisation-de-l-inventaire-au-cout-moyen-pondere.md) (coût moyen pondéré),
  [ADR 0135](0135-module-finance-charges-internes-et-production-centralisee.md) (module `finance`)

## Contexte

EF-54 demande de transférer des denrées, ou des mets d'une production centralisée, d'un site à un autre du même donneur d'ordre,
et d'en tirer une charge interne pour le site qui reçoit. Un transfert touche deux inventaires et deux équipes : l'envoi et la
réception n'ont lieu ni au même endroit ni au même moment. L'inventaire sérialise déjà les écritures d'un site par un verrou
consultatif (ADR 0123). Il faut décider du cycle de vie d'un transfert, de l'instant où l'inventaire bouge, du coût retenu, de
l'ordre des verrous et du contrôle d'un transfert de forte valeur.

## Options

Cycle de vie : (a) un seul acte — sortie et entrée dans la même transaction ; (b) **deux temps** — expédition par l'émetteur
(sortie), réception par le bénéficiaire (entrée et charge interne) ; (c) trois temps avec un brouillon modifiable.

Verrous : (1) prendre les verrous des deux sites dans une même transaction, dans un ordre canonique ; (2) **jamais deux verrous
de site dans une même transaction** — chaque jambe écrit sous le verrou de son seul site.

Coût d'entrée au bénéficiaire : (α) son propre coût moyen ; (β) **le coût unitaire figé à l'expédition** (coût moyen pondéré de
l'émetteur pour les denrées).

Contrôle : (i) aucun ; (ii) approbation de chaque transfert ; (iii) **approbation au-delà d'un seuil du tenant**, par une autre
personne que l'expéditeur.

## Décision

**(b), (2), (β), (iii).**

- **États :** `A_APPROUVER` → `EN_TRANSIT` (approuvé) ou `REFUSE` (motif exigé) ; `EN_TRANSIT` → `RECU`. Sous le seuil, ou sans
  seuil, l'envoi expédie aussitôt. Aucun brouillon : la saisie vit dans la modale jusqu'à l'envoi.
- **Expédition :** la sortie de l'inventaire de l'émetteur (nature `TRANSFERT`, origine le transfert) fige le coût unitaire et la
  valeur de chaque ligne. L'estimation faite avant l'unité de travail ne sert qu'à décider de l'approbation.
- **Réception :** le bénéficiaire saisit les quantités reçues (0 à la quantité envoyée) ; un écart exige un motif. L'entrée porte
  le coût de l'expédition ; la charge interne vaut la valeur reçue et porte le type désigné `finance.types-charge-interne`.
- **Idempotence :** la clé d'une jambe d'inventaire est (transfert, site) ; une seconde écriture de la même jambe est refusée
  (`TransfertDejaEcrit`), et la version lue (`If-Match`) du transfert refuse la seconde réception.
- **Ordre des verrous**, dans chaque unité de travail :
  1. envoi : ligne du compteur des numéros (UPDATE), puis verrou consultatif du site émetteur (sortie), puis INSERT du transfert ;
  2. approbation : verrou consultatif du site émetteur (sortie), puis UPDATE conditionnel du transfert sur sa version ;
  3. réception : verrou consultatif du site bénéficiaire (entrée), puis UPDATE conditionnel du transfert et INSERT de la charge.

  Une transaction ne tient jamais deux verrous de site ; le verrou consultatif précède toujours l'UPDATE conditionnel du
  transfert. Deux transferts croisés (A → B et B → A) ne peuvent donc pas s'interbloquer.
- **Seuil :** `finance.parametres` du tenant, vide par défaut (aucune approbation), remplacé sur la version lue par
  `finance.parametrer`. L'expéditeur ne peut ni approuver ni refuser son transfert (409 `finance.transfert.approbation-par-l-auteur`).
- **Portée (ADR 0101) :** l'émetteur doit être dans la portée de l'utilisateur pour envoyer, approuver ou refuser ; le
  bénéficiaire doit être dans sa portée pour recevoir ; le bénéficiaire d'un envoi doit seulement exister et être ouvert dans le
  tenant. Un transfert hors portée ou d'un autre tenant rend 404.

## Conséquences

- Les deux jambes d'un transfert sont deux mouvements `TRANSFERT` distincts du journal, chacun valorisé ; la valeur en transit est
  lisible (envoyé, non reçu) sans table supplémentaire.
- Un écart de réception reste au site émetteur (sortie entière) et n'entre pas au bénéficiaire : la perte en transit est visible
  dans les deux inventaires, et la charge interne ne porte que ce qui a été reçu.
- Un transfert refusé ne touche jamais l'inventaire. Un transfert en transit ne s'annule pas : un retour est un nouveau transfert.
- L'imputation budgétaire (VF-22) n'est pas décidée : voir ADR 0135.
