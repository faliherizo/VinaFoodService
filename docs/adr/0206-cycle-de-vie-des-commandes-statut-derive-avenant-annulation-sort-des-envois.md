# ADR 0206 — Cycle de vie des commandes : états enregistrés et statut dérivé, avenant en ajout seul, annulation qui libère l'engagement, sort des envois consigné par canal

- **Statut :** Accepté · **Date :** 2026-12-24 · **Story :** [VF-92](../stories/VF-92.md) · **Exigences :** EF-36, EF-37, EF-51
- **Prolonge :** [ADR 0122](0122-commandes-fournisseurs-besoins-a-la-lecture-commande-figee-validation-et-avis.md) (commande figée,
  validation, avis), [ADR 0157](0157-connecteurs-fournisseurs-strategies-secrets-au-coffre-ssrf-et-envoi-differe.md) (envoi par API
  différé), [ADR 0160](0160-journal-budgetaire-abonnes-apres-validation-et-previsionnel-calcule.md) (engagement par abonné),
  [ADR 0203](0203-reception-par-livraison-reliquat-substitut-et-photo-de-non-conformite.md) (réceptions successives, reliquat),
  [ADR 0014](0014-notifications-par-boite-d-envoi.md) (boîte d'envoi)

## Contexte

La commande ne connaît que `BROUILLON`, `A_VALIDER` et `ENVOYEE` (ADR 0122). L'audit du 24 décembre relève, pour EF-36 et EF-37 :
aucune annulation, aucun avenant d'un bon envoyé (« un bon validé ne se modifie plus, un changement crée un avenant tracé »), aucun
état Confirmée, Reçue partiellement, Reçue ou Annulée, et un envoi en échec qui ne se voit que dans l'administration (boîte d'envoi
des courriels, journal des envois par API), avec une relance limitée à l'API.

Trois contraintes : la réception est un autre agrégat, une livraison par réception (ADR 0203) ; l'engagement budgétaire est inscrit
par un abonné de la finance qui recalcule les cibles d'une commande (ADR 0160) ; `notification` dépend déjà de l'approvisionnement
(abonné de `BonDeCommandeEmis`) et l'approvisionnement de `integration` (port `EnvoisBons`) : aucun cycle entre modules n'est permis.

## Options

| Sujet | Options | Retenue |
|---|---|---|
| Reçue partiellement, Reçue | A. États enregistrés, posés par la réception · B. **Statut dérivé à la lecture** de l'état enregistré, des échecs d'envoi et des réceptions attestées | B : la réception reste la seule source ; aucune double écriture entre agrégats |
| Avenant | A. Rouvrir la commande en brouillon d'avenant, puis revalider · B. **Avenant atomique** (motif et quantités en une requête), versionné en ajout seul, quantités de la commande mises à jour | B : aucune commande à moitié modifiée chez le fournisseur ; l'historique garde avant et après |
| Libération de l'engagement | A. Écriture directe de la finance · B. **Événement `CommandeAnnulee`**, lu par l'abonné qui engage, qui recalcule la cible (engagement nul) | B : même mécanique et même reprise que l'envoi, la réception et la facture |
| Sort des envois | A. Lu à chaque lecture dans les modules d'envoi · B. **Consigné sur la commande, par canal**, par un événement d'`integration` et par un port publié appelé par `notification` | B : filtrable en SQL (« Envoi en échec ») sans lire d'autres schémas ; respecte le sens des dépendances |

## Décision

- **États enregistrés** : `BROUILLON`, `A_VALIDER`, `ENVOYEE`, `CONFIRMEE`, `ANNULEE`. Le domaine garde les transitions (409
  `transition-invalide`) ; le déclencheur `commande_transition` les refuse aussi. `CONFIRMEE` vaut `ENVOYEE` partout où une commande
  envoyée est lue (réception, quantités en attente, portail, avis de livraison, factures, indicateur).
- **Statut dérivé** (`StatutCommandeFournisseur.de`) : `BROUILLON`, `A_VALIDER`, `ANNULEE` tels quels ; puis `RECUE` (une
  réception attestée sans reliquat attendu), `RECUE_PARTIELLEMENT` (une réception attestée laisse un reliquat attendu), `CONFIRMEE`,
  `ENVOI_EN_ECHEC`, `ENVOYEE`. Le filtre de la liste reproduit la règle par des clauses HQL fixes ; une suite de contrat prouve
  qu'ils rendent le même ensemble.
- **Confirmation** : `confirmer(origine)` ; l'origine `INTERNE` est posée par la route de l'approvisionnement, l'origine
  `FOURNISSEUR` est réservée à l'espace fournisseur (VF-93). Elle lève l'échec d'envoi.
- **Annulation** : motivée, avant toute réception commencée (au-delà, le reliquat se solde, ADR 0203). Une commande envoyée annulée
  publie `CommandeAnnulee` ; l'abonné de la finance recalcule la commande (`RegularisationAchat` : engagement cible nul si elle est
  annulée) avec l'annulation comme fait ; le fournisseur est avisé (`COMMANDE_ANNULEE`).
- **Avenant** : sur une commande envoyée ou confirmée sans réception commencée ; numéro suivant, motif, lignes changées (avant,
  après) en ajout seul (`avenant_commande`, `ligne_avenant`) ; la commande revient à `ENVOYEE` ; le déclencheur des lignes n'admet
  un changement d'une commande envoyée que s'il reprend la quantité « après » du dernier avenant. `AvenantEmis` avise le fournisseur,
  programme l'envoi API de l'avenant (`envoi_bon` unique par commande **et avenant**, clé `numéro-An`) et recalcule l'engagement.
  Le bon JSON transmis porte `avenant` seulement pour un avenant : le bon d'origine garde le format d'ADR 0157.
- **Bons dépassés** : un avenant retire (`RETIRE`) les envois sans accusé des bons précédents, une annulation tous ceux de la
  commande (`EnvoisBons.retirer`, dans la transaction de l'action) : un bon remplacé ou annulé ne part plus. Un envoi déjà réservé
  par l'expédition peut encore partir ; son accusé est alors sans effet sur la commande (voir le sort par avenant).
- **Sort des envois** : `integration` publie `EnvoiBonAbandonne` et `EnvoiBonAccuse` (événements de son domaine, avec le numéro
  d'avenant du bon), écoutés par l'approvisionnement ; `notification` garde la référence de la commande et le rang du bon (numéro
  d'avenant) sur l'avis et, à son passage en échec, appelle le port publié `SortEnvoisCommandes`. Le sort d'un bon qui n'est plus en
  vigueur est ignoré. L'échec est daté par canal (`echec_courriel_le`, `echec_api_le`), consigné seulement sur une commande
  `ENVOYEE`, **après la validation** de la transaction de l'appelant et dans une transaction propre (conflit de version retenté
  trois fois) : une écriture concurrente de la commande ne défait pas le lot d'expédition des courriels. « Renvoyer » lève l'échec et publie `BonDeCommandeRenvoye` pour les seuls canaux en échec ; `EnvoisBons.relancer`
  relance l'envoi abandonné ou le programme s'il manque.

## Conséquences

- La liste et le détail montrent les huit statuts sans écrire dans la réception ; un statut ajouté demande une valeur, une branche
  de la dérivation et une clause du filtre (exhaustivité vérifiée par le compilateur et par la suite de contrat).
- Les requêtes « commande envoyée » des autres lectures passent de `= 'ENVOYEE'` à `in ('ENVOYEE', 'CONFIRMEE')`.
- L'historique des avenants garde la trace de chaque changement ; le bon téléchargé est celui de la version courante, marqué de son
  avenant. Les versions antérieures se lisent dans l'historique (quantités avant), pas en PDF.
- L'engagement suit l'annulation et chaque avenant ; le connecteur comptable (ADR 0161) ne reçoit que l'engagement initial :
  libération et avenants vers l'ERP restent à décider (hypothèse VF-92).
- Une annulation n'est pas transmise par API (aucune stratégie de connecteur ne l'offre) : le fournisseur la voit au portail et par
  courriel.

## Options écartées

- **États de réception enregistrés sur la commande** : deux agrégats écriraient le même fait ; une réception rejouée hors ligne
  (VF-15) devrait aussi écrire la commande.
- **Brouillon d'avenant** : la commande serait lisible par le fournisseur pendant qu'elle change ; une seconde validation par une
  autre personne n'est pas demandée par l'appel (hypothèse VF-92).
- **Lecture du sort des envois dans `notification`** : l'approvisionnement dépendrait de `notification`, qui dépend de lui (cycle).
