# ADR 0203 — Réception complète : une réception par livraison, reliquat soldé avec motif, substitut catalogué, lieu de stockage et photo de non-conformité

- **Statut :** Accepté · **Date :** 2026-12-24 · **Story :** VF-91 · **Exigences :** EF-39, EF-41 (et EF-42 pour l'entrée en stock)
- **Prolonge :** [ADR 0130](0130-reception-des-commandes-attestation-et-entree-en-inventaire.md) (réception attestée figée), [ADR 0132](0132-lots-imputations-en-ajout-seul-premier-perime-premier-sorti.md)
  (lot identifiable), [ADR 0131](0131-abonnes-de-l-inventaire-a-la-production-et-aux-pertes.md) (entrée en inventaire par événement),
  [ADR 0169](0169-suites-finance-unicite-en-base-pieces-jointes-reprise-des-imputations.md) (stockage de binaires), [ADR 0160](0160-journal-budgetaire-abonnes-apres-validation-et-previsionnel-calcule.md) (engagement)

## Contexte

L'audit du 24 décembre relève quatre écarts de la réception par rapport à EF-39 et EF-41 :

1. aucune **photo** ne documente une non-conformité constatée au quai ;
2. le **lieu de stockage** n'est choisi qu'après coup, à l'inventaire ;
3. une **substitution** n'est qu'un libellé et un prix : le produit livré à la place entre en stock sous la denrée commandée ;
4. une **livraison partielle** solde la commande à l'attestation : rien ne permet d'attendre le reliquat, ni de le solder
   explicitement.

La réception est un agrégat figé à l'attestation (ADR 0130), avec une réception au plus par commande (`reception_commande_uk`).
Les constats hors ligne de la tablette (VF-15, VF-40, VF-55) rejouent la commande de constat : ils doivent rester admis.

## Options

| Option | Pour | Contre | Retenue |
|---|---|---|---|
| A. Rouvrir la réception attestée pour la livraison suivante | Une seule réception par commande | Rompt ADR 0130 (attestation figée, demande de remboursement émise) ; deux attestations sur un même agrégat | Non |
| B. **Une réception par livraison** (`rang`), reliquat porté par la réception attestée | Chaque attestation reste figée et produit ses entrées et sa demande ; le reliquat est explicite ; les lecteurs prennent la dernière réception | Les lecteurs qui supposaient une réception par commande sont à revoir (finance, hors ligne, besoins) | **Oui** |
| C. Reliquat porté par la commande | État unique côté commande | La commande ne connaît pas les quantités livrées ; deux agrégats à écrire dans la même transaction | Non |

Pour la substitution : un **produit figé au constat** (denrée, nom, unité, article, conditionnement, prix convenu à la date du bon)
plutôt qu'une référence vivante au catalogue, pour que l'entrée en stock et l'écart publié ne changent pas si l'offre change ensuite.

## Décision

- **Une réception par livraison** : `reception.rang` (1 pour la première), unicité `(locataire_id, commande_id, rang)`. La route
  `/commandes/{id}/reception` désigne la **dernière** réception. L'attestation accepte `reliquatAttendu` (faux par défaut : la commande
  est soldée comme avant) ; le reliquat vaut `AUCUN`, `ATTENDU` ou `SOLDE`. Une réception suivante n'attend que le reliquat
  (attendu − livré, au moins zéro ; les retours ne sont pas remplacés), figé dans `article_attendu` à son commencement.
- **Solde explicite** (`POST …/reception/reliquat/solde`, `If-Match`) avec un motif de 1 à 500 caractères ; seule transition permise
  après l'attestation, vérifiée aussi par le déclencheur `reception_transition` (ATTENDU → SOLDE, attestation inchangée).
- **Lieu de stockage** au constat (`lieuStockageId`) : un lieu du site de la commande (couche anticorruption vers `organisation`), qui
  exige une péremption ou un numéro de lot (le lot reste identifiable, ADR 0132 ; contrainte `constat_reception_lieu_ck`). Il suit
  par `ReceptionAttestee.Entree.lieu` jusqu'au lot créé par l'inventaire (ADR 0131).
- **Substitution par une autre denrée** : `denreeId` et `articleId` d'une offre en vigueur du fournisseur à la date du bon. Acceptée,
  elle entre en stock sous la denrée, l'unité principale et le facteur du substitut, au prix effectif (saisi, sinon convenu du
  substitut, sinon commandé). La lecture publie l'écart (prix et facteurs, prix unitaires) : recommandation explicable (ADR 0104).
  Les achats publiés comptent le substitut sous sa propre denrée.
  Une denrée n'entre qu'une fois en inventaire par réception (`mouvement_origine_uk`) : le substitut ne peut être ni une autre
  denrée attendue dans la réception, ni la denrée déjà substituée à un autre article (409 `substitut-deja-attendu`) ; ce qui est
  livré d'une denrée commandée se constate sur son propre article.
- **Photo de non-conformité** : binaire brut JPEG ou PNG, 5 Mio au plus, 3 au plus par article, sur un article dont le dernier
  constat porte un retour, réception en cours. Le service de domaine `AdmissionPhoto` lit la structure de bout en bout, borne les
  dimensions (12 000 pixels de côté, 50 mégapixels : 400 `photo-dimensions-invalides`) et **ne garde que ce qui fait l'image**
  (liste blanche) : en JPEG, tables, trames, passes et leurs données, APP0 JFIF sans vignette et les 12 octets utiles de
  l'APP14 Adobe, une trame exigée avant toute passe, coupure à la **première** fin d'image (images secondaires MPF ou cartes
  de gain retirées, métadonnées entre les passes d'un JPEG progressif aussi) ; en PNG, IHDR, PLTE, IDAT, IEND, tRNS, gAMA, cHRM, sRGB, pHYs, sBIT et bKGD, un morceau critique inconnu étant illisible.
  Il garde l'empreinte SHA-256. La portée est vérifiée avant toute lecture des octets ; si l'inscription échoue après le dépôt du
  binaire, celui-ci est retiré (aucun orphelin). Le binaire va au `StockageBinaires` du socle (fichiers ou objet, configuration
  `vinafood.photos-reception.*`) sous une clé faite des seuls identifiants, purgée à la destruction du tenant. La lecture du contenu
  exige `approvisionnement.lire` et la visibilité de la commande ; réponse `inline`, `nosniff`, `Cache-Control: private`. Le
  déclencheur `photo_constat_ouverte` verrouille la réception et refuse une photo d'une réception attestée ou au-delà de trois.
- **Lecteurs revus** : état de la liste d'après la dernière réception ; réceptions publiées (finance) : gardé cumulé des réceptions
  attestées, jour le plus récent ; hors ligne : réception en cours seulement, quantités figées du reliquat ; quantités en attente :
  reliquat (commandé − livré attesté) tant qu'il est attendu.

## Conséquences

- Les constats hors ligne existants restent admis : les nouveaux champs sont facultatifs ; leur saisie hors ligne relève de VF-94a.
- L'engagement de la finance tombe à zéro à la **première** attestation (ADR 0160 inchangé) : un reliquat attendu n'est plus engagé.
  Écart consigné au fichier des hypothèses.
- `ArticlesRecusPubliesAdaptateur` additionne toujours tous les rangs de constat d'une denrée (défaut antérieur, hors du périmètre).
- Un binaire déposé dont l'inscription échoue reste orphelin jusqu'à la purge du tenant (pas de donnée lisible : aucune ligne ne le
  désigne).
