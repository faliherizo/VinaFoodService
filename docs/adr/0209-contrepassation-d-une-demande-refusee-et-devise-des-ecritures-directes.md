# ADR 0209 — Contrepassation d'une demande refusée ou acceptée en partie ; devise des écritures directes vérifiée à l'inscription

- **Statut :** Accepté (hypothèse de travail, Q-06 et clôture des périodes ouvertes) · **Date :** 2026-12-25 · **Story :**
  [VF-97](../stories/VF-97.md) · **Exigences :** EF-40, EF-43, EF-51, EF-56
- **Précise, sans les réécrire :** [ADR 0160](0160-journal-budgetaire-abonnes-apres-validation-et-previsionnel-calcule.md)
  (abonnés du journal : un de plus), [ADR 0172](0172-devise-de-tenue-et-taux-de-change-dates.md) (devise des écritures
  directes), [ADR 0174](0174-reponse-du-fournisseur-par-le-portail.md) (l'événement de réponse porte l'écart à contrepasser)
- **S'appuie sur :** [ADR 0169](0169-suites-finance-unicite-en-base-pieces-jointes-reprise-des-imputations.md) (unicité en base,
  file de reprise)

## Contexte

À l'émission d'une demande de crédit ou de charge, `ImputationFinanceEcouteur` inscrit un `AJUSTEMENT` au site livré : un crédit
réduit le réalisé et le solde à payer, une charge les augmente. Le fournisseur répond ensuite (ADR 0174). `ReponseFournisseurDonnee`
n'était écoutée que par la notification : un refus laissait au journal un crédit qui ne viendra jamais. La réponse était binaire :
un fournisseur qui accepte une partie seulement ne pouvait pas être consigné.

Par ailleurs, quatre maillons de la finance écrivaient `Devise.CAD` en dur. Vérification faite, l'inscription des écritures
directes **ignore** la devise du fait et écrit la devise de tenue : le journal était juste, mais aucune garde n'empêchait
d'additionner un montant d'une autre devise, la file de reprise gardait « CAD », et deux sorties étaient fausses pour un tenant
non CAD : l'engagement envoyé au système comptable et la devise proposée à la saisie d'une facture.

## Options

1. **Contrepasser à la date de la réponse.** Écarté : le crédit a réduit le réalisé de la période d'émission ; contrepasser dans
   une autre période fausse les deux périodes (une baisse puis une hausse qui n'ont jamais eu lieu).
2. **Supprimer ou modifier l'écriture d'émission.** Écarté : une écriture est une pièce immuable (ADR 0160) ; la trace serait
   perdue.
3. **Écriture opposée, source `REPONSE`, à la date de l'imputation d'origine.** Retenu.
4. Pour la devise : **convertir** un fait d'une autre devise au taux en vigueur. Écarté : la devise de tenue est figée dès la
   première pièce (ADR 0172), le cas ne naît que d'une incohérence, et une écriture directe n'a pas de place pour publier le taux
   (ADR 0104). **Refuser** explicitement : retenu.

## Décision

- **Contrepassation** : l'abonné `ImputationFinanceEcouteur.contrepasser` écoute `ReponseFournisseurDonnee` après la validation
  (comme les autres imputations, transaction propre, file de reprise en cas d'échec). Il inscrit une écriture `AJUSTEMENT` :
  - source **`REPONSE`**, fait = l'identifiant de la demande, référence = son numéro ;
  - site livré de la demande, montant **opposé** à l'imputation d'origine, pour l'écart à contrepasser seulement ;
  - **date d'effet = jour UTC de l'émission**, c'est-à-dire la date de l'écriture contrepassée : même exercice, même période ;
  - idempotence par l'unicité `(locataire, source, fait, nature, site)` ; une demande n'a qu'une réponse.
- **Écart à contrepasser**, calculé par le domaine (`DemandeAjustement.montantContrepasse`) et publié dans l'événement
  (`ReponseFournisseurDonnee.Ecart` : site, crédit ou charge, montant, devise, instant d'émission) :
  - refus : le montant demandé ;
  - acceptation partielle : montant demandé − montant accepté ;
  - acceptation totale : zéro, aucune écriture.
- **Acceptation partielle** : `montantAccepte`, facultatif, avec `acceptee: true`, strictement entre 0 et le montant demandé, au
  cent ; égal au montant demandé, c'est une acceptation totale. Il est enregistré (`reponse_montant_accepte`), publié au détail, et
  la demande suit le même cycle (acceptée, puis réglée pour le montant accepté). Le motif reste propre au refus.
- **Période close** : la finance n'a aucune clôture de période aujourd'hui. Quand elle en aura une, la contrepassation d'une
  période close sera datée du **premier jour de la période ouverte suivante**, jamais refusée : refuser laisserait au journal un
  crédit fantôme.
- **Devise des écritures directes** : chaque abonné passe la devise dans laquelle ses montants sont exprimés — devise de tenue lue à
  la publication pour une charge interne et un service de traiteur (`DeviseTenuePubliee`), devise de la demande pour un ajustement
  et sa contrepassation. `InscrireEcrituresGestionnaire` **refuse** un fait dont la devise n'est pas la devise de tenue
  (`DeviseNonTenue`, `finance.ecriture.devise-non-tenue`) : le fait va à la file de reprise, où le refus se lit.
- **Sorties** : l'engagement envoyé au connecteur comptable porte la devise de tenue ; les références du contrôle des prix
  publient la devise de tenue comme devise proposée à la saisie d'une facture.

## Conséquences

- Positives :
  - le réalisé et le solde à payer d'un site reviennent juste après un refus, dans la période d'origine ;
  - une acceptation partielle se consigne et ne contrepasse que l'écart ;
  - aucune devise n'est écrite en dur dans la finance ; un montant d'une autre devise ne s'additionne jamais en silence.
- Négatives :
  - les imputations déjà consignées en reprise avec « CAD » dans un tenant non CAD seraient refusées au rejeu. Aucune n'existe dans
    les données de démonstration ; elles se lisent dans la file et s'abandonnent ;
  - le refus n'est pas transmis au système comptable : la demande de crédit y est partie, sa contrepassation non ;
  - si la devise de tenue ne peut être lue au moment d'imputer une charge interne ou un service de traiteur, le fait ne peut être
    construit : il n'est ni inscrit ni consigné en reprise, seulement journalisé en erreur, comme une consignation impossible
    (ADR 0169). La lecture se fait dans la même base que la consignation : une panne qui l'empêche empêcherait aussi la consignation.
- **Si le client répond autrement** :
  - le système comptable doit recevoir la contrepassation (Q-06) : une nature `CONTREPASSATION_DEMANDE` au port
    `EnvoisComptables`, programmée par le même événement, et son traitement dans chaque profil de connecteur ;
  - contrepassation à la date de la réponse : changer la date de la référence dans l'abonné ;
  - le fournisseur ne peut pas accepter en partie : refuser `montantAccepte` dans `DecisionFournisseur`.
