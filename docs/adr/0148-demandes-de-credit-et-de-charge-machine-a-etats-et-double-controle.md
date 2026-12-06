# ADR 0148 — Demandes de crédit et de charge : machine à états du domaine, numéros par nature, double contrôle au-delà d'un seuil

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-21](../stories/VF-21.md) · **Exigence :** EF-43
- **S'appuie sur :** [ADR 0003](0003-cqrs-sans-event-sourcing.md) (CQRS),
  [ADR 0101](0101-portee-d-organisation-donneur-prestataire-fournisseur.md) (portée d'organisation),
  [ADR 0104](0104-recommandations-explicables-par-strategies.md) (facteurs publiés),
  [ADR 0134](0134-transfert-intersite-en-deux-temps-verrous-et-separation-des-taches.md) (séparation des tâches au-delà d'un seuil),
  [ADR 0147](0147-controle-des-prix-factures-calcule-a-la-lecture.md) (contrôle des prix facturés)

## Contexte

Un écart du contrôle des prix (ADR 0147) se règle avec le fournisseur : une demande de crédit pour une surfacturation ou une
quantité facturée au-delà de la reçue, une demande de charge pour une sous-facturation. La demande engage de l'argent, passe par
le fournisseur et doit plus tard alimenter le suivi budgétaire (VF-22) et SAP (VF-27). Il faut décider de son cycle de vie, de ce
qu'elle fige, de sa numérotation, de son contrôle et de qui la voit.

## Options

Contenu : (a) une demande qui relit le contrôle courant ; (b) **une demande qui fige ses lignes et leurs facteurs à la
préparation**.

Cycle de vie : (1) un statut libre ; (2) **une machine à états du domaine** : `BROUILLON` → `EMISE` → `ACCEPTEE` → `REGLEE`, ou
`EMISE` → `REFUSEE` avec le motif du fournisseur.

Numérotation : (α) un numéro unique tous types confondus ; (β) **`CR-AAAA-nnnn` et `CH-AAAA-nnnn`, par tenant, par nature et par
année**, réservés par `INSERT … ON CONFLICT DO UPDATE … RETURNING` sur `finance.compteur_demande`.

Contrôle : (i) aucun ; (ii) l'émission par une autre personne toujours ; (iii) **au-delà du seuil de double contrôle du tenant,
l'émission par une autre personne que l'auteur de la préparation**.

Unicité d'une ligne en demande : (A) contrainte en base ; (B) **vérification applicative à la préparation**.

## Décision

**(b), (2), (β), (iii), (B).**

- **Préparation :** à partir des lignes `EN_ECART` d'une facture, recontrôlées à l'instant de la préparation ; la nature se déduit
  du signe des écarts (des natures mêlées sont refusées : `finance.demande.natures-melangees`). Les lignes (`finance.ligne_ajustement`)
  et le montant, somme des valeurs absolues des écarts, sont en **ajout seul** ; seul le suivi de la demande change, sur la version
  lue (`If-Match`).
- **Transitions :** chaque méthode du domaine (`emettre`, `consignerReponse`, `regler`) vérifie l'état de départ et lève
  `TransitionDemandeInvalide` (409) sinon. Un refus exige le motif du fournisseur (1 à 500 caractères).
- **Double contrôle :** `seuilDoubleControle` de `finance.parametres_controle`, vide par défaut. Au-delà, l'auteur de la
  préparation ne peut pas émettre (409 `finance.demande.emission-par-l-auteur`) ; la permission `finance.controle.emettre` est
  distincte de `finance.controle.saisir`.
- **Événements :** l'émission publie `DemandeCreditEmise` ou `DemandeChargeEmise` (demande, numéro, fournisseur, site, montant,
  devise, instant) dans l'unité de travail. Aucun abonné aujourd'hui ; VF-22 et VF-27 s'y abonneront.
- **Une demande non refusée par ligne :** une ligne de facture déjà portée par une demande en cours ne peut entrer dans une
  seconde (409 `finance.demande.ligne-deja-demandee`) ; un refus la libère.
- **Portée (ADR 0101) :** le fournisseur rattaché ne détient que `finance.controle.lire` ; il ne voit que ses demandes, jamais un
  brouillon. Le prestataire voit celles de ses sites.

## Options écartées

- **(a) relire le contrôle :** le montant demandé changerait sous les pieds du fournisseur dès qu'un prix est corrigé.
- **(1) statut libre :** aucune garantie qu'une demande réglée ait été acceptée.
- **(α) numéro unique :** le client distingue les crédits des charges dans ses pièces comptables.
- **(ii) double contrôle systématique :** alourdit les petits montants, que la tolérance et le seuil absorbent déjà.
- **(A) contrainte en base :** la règle porte sur les demandes *non refusées* ; un index partiel sur une jointure demande–ligne
  exigerait de dénormaliser l'état dans chaque ligne figée.

## Conséquences

- **Course possible (point ouvert) :** deux préparations simultanées sur la même ligne peuvent toutes deux passer la vérification
  applicative. L'impact est borné (une demande en double, visible et refusable) ; un verrou par facture ou une contrainte
  dénormalisée pourra la fermer.
- Le compteur sérialise les préparations d'une même nature dans un tenant le temps d'une transaction courte.
- Les facteurs figés rendent chaque demande explicable même si le contrat change ensuite.
- L'imputation budgétaire des crédits et des charges reste à décider avec VF-22.
