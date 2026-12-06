# ADR 0130 — Réception des commandes : constats en ajout seul, attestation figée, entrée en inventaire par événement, stock lu par un port commun

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-10](../stories/VF-10.md) · **Exigences :** EF-39 (EM-12), EF-40, EF-41, EF-42
- **S'appuie sur :** [ADR 0003](0003-cqrs.md) (CQRS), [ADR 0005](0005-configuration-dynamique-par-catalogues.md) (référentiels du tenant),
  [ADR 0101](0101-portee-d-organisation-donneur-prestataire-fournisseur.md) (portée), [ADR 0103](0103-quantites-unites-et-conversions.md)
  (quantités avec unité), [ADR 0122](0122-commandes-fournisseurs-besoins-a-la-lecture-commande-figee-validation-et-avis.md) (commande figée,
  quantité en attente), [ADR 0123](0123-journal-des-mouvements-d-inventaire-en-ajout-seul.md) (journal et point d'entrée idempotent)

## Contexte

EF-39 (exigence minimale éliminatoire EM-12) demande que le chef cuisinier constate la qualité de chaque article livré et sa
conformité au bon de commande ; EF-40, les retours et la demande de remboursement (rien n'est remplacé : la livraison suivante est
dans deux semaines) ; EF-41, les substitutions et le numéro du bon de livraison ; EF-42, l'attestation par le chef. La réception
est une pièce justificative du paiement : rien ne doit s'y réécrire sans trace. La quantité « en attente » de l'ADR 0122 (commandes
envoyées non reçues) doit être soldée par la réception, et ce qui est gardé doit entrer en inventaire au prix convenu.

## Options

Saisie : (a) un formulaire unique soumis à la fin ; (b) **un constat par article, en ajout seul, le dernier faisant foi**, puis une
attestation qui fige.

Lien vers l'inventaire : (1) le gestionnaire de l'attestation appelle `inventaire` ; (2) **événement `ReceptionAttestee`** auquel
un abonné d'`inventaire` répond par le point d'entrée idempotent de l'ADR 0123.

Stock disponible des besoins : (i) `approvisionnement` lit `inventaire.application.port.StocksTheoriques` ; (ii) **port commun
`commun.application.port.StocksInventaire`** implémenté par `inventaire`.

Quantité en attente : (α) colonne « reçue » sur la commande ; (β) **une commande dont la réception est attestée n'est plus en
attente** (exclusion dans la requête de lecture).

## Décision

**(b), (2), (ii), (β).**
- Agrégat `Reception` (une au plus par commande `ENVOYEE`, unicité en base) : bon de livraison (1 à 40 caractères, livraison au
  plus aujourd'hui), articles attendus = lignes commandées non nulles, figés au commencement (prix convenu, facteur du
  conditionnement). Chaque écriture succède à la version lue (`If-Match` obligatoire, 428 sinon, 409 si périmée).
- Constat d'un article : quantité livrée (unités de commande, 0 à 99 999, 3 décimales), conforme ou non ; une non-conformité porte
  un **motif de retour du catalogue que le tenant désigne** (`approvisionnement.motifs-retour`, en vigueur) et une quantité
  retournée ≤ livrée ; une substitution porte sa description, son prix éventuel et la décision du chef — refusée, elle est
  retournée en entier ; date de péremption facultative. Le journal `constat_reception` est en ajout seul (rang par denrée), le
  dernier constat fait foi.
- Attestation (case cochée exigée) : tous les articles constatés ; la réception passe `ATTESTEE` et se fige ; elle publie, dans la
  même unité de travail, `ReceptionAttestee` (entrées : quantité gardée × facteur, en unité de la denrée ; coût = prix effectif ÷
  facteur à 6 décimales ; la péremption crée le lot à l'entrée, VF-12) et, s'il y a des retours, une demande de remboursement `R-AAAA-NNNN` (numéro de
  la commande, montant au cent) avec l'événement `DemandeRemboursementEmise`, qui place un avis `DEMANDE_REMBOURSEMENT` au courriel
  du canal du fournisseur (boîte d'envoi). L'abonné d'`inventaire` écrit un `ENTREE` d'origine `RECEPTION` par denrée ; il est
  synchrone : un refus de l'inventaire annule l'attestation, et un événement rejoué n'écrit rien.
- Une substitution acceptée entre en inventaire **comme la denrée commandée**, au prix de la substitution s'il est donné, sinon au
  prix convenu.
- Défense en profondeur : RLS forcée, rôle applicatif limité à `SELECT`/`INSERT` (plus `UPDATE` des seules colonnes du suivi de
  la réception) ; déclencheurs `reception_transition` (une réception attestée ne change plus) et `constat_reception_ouverte` (aucun
  constat après l'attestation). L'adaptateur écrit le suivi sur la version lue, puis les constats, puis l'attestation.
- Portée : le chef et le gérant voient les commandes des sites de leur portée ; le fournisseur rattaché voit la réception de ses
  bons envoyés, sans pouvoir constater (permission `approvisionnement.recevoir`).
- **Écart à la demande initiale (lecture directe de `StocksTheoriques`)** : `inventaire` dépend déjà d'`approvisionnement` par
  l'événement `ReceptionAttestee` ; une lecture inverse créerait un cycle entre modules, que la règle ArchUnit
  `aucunCycleEntreModules` refuse. Le port `commun.application.port.StocksInventaire` (au plus 6 000 denrées, `@ReferentielBorne`)
  est publié par `inventaire` et lu par l'adaptateur `StocksDisponiblesAdaptateur`, comme `DenombrementSites` avant lui. Un
  théorique négatif compte pour zéro dans les besoins.

## Conséquences

- **Positives** : chaque réception est explicable constat par constat ; la quantité en attente se solde sans écriture sur la
  commande ; l'inventaire est alimenté au prix convenu sans dépendance d'`approvisionnement` vers `inventaire` ; le besoin net
  retranche enfin le stock tenu (`estStockTenu` vrai).
- **Négatives** : une livraison partielle solde toute la commande (le reliquat n'est pas « en attente ») — conforme au besoin (rien
  n'est remplacé), à revoir si un tenant accepte les reliquats ; une substitution par une autre denrée du catalogue n'est pas
  modélisée.
- **À suivre** : numéro de lot du fournisseur et lieu de stockage saisis au constat (le lot de VF-12 est déjà créé à partir de la péremption) ; saisie hors ligne sur la
  tablette (VF-15) ; photo de la non-conformité ; facture et rapprochement (story financière).
