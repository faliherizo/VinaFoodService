# ADR 0161 — Connecteur financier : stratégies comptables, correspondances du tenant, boîte d'envoi rejouable et hypothèses SAP BTP

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-27](../stories/VF-27.md) · **Exigences :** EF-56, ENF-04
- **S'appuie sur :** [ADR 0005](0005-configuration-dynamique-par-catalogues.md) (aucune référence figée),
  [ADR 0157](0157-connecteurs-fournisseurs-strategies-secrets-au-coffre-ssrf-et-envoi-differe.md) (stratégies, secrets au coffre,
  hôtes autorisés, boîte d'envoi, disjoncteur), [ADR 0148](0148-demandes-de-credit-et-de-charge-machine-a-etats-et-double-controle.md)
  (demandes de crédit et de charge), [ADR 0160](0160-journal-budgetaire-abonnes-apres-validation-et-previsionnel-calcule.md)
  (journal budgétaire)
- **Complété par :** [ADR 0162](0162-chargements-comptables-quarantaine-et-fraicheur.md) (chargements, quarantaine, fraîcheur)

## Contexte

Le client tient ses budgets, ses factures et ses paiements dans un progiciel de gestion intégré joint par une plateforme
d'intégration infonuagique (SAP BTP vers SAP S/4). La solution doit en recevoir les budgets, les factures et les paiements, et
lui envoyer les engagements (commandes) et les demandes de crédit ou de charge (EF-56), par une interface normalisée (ENF-04).
La spécification de l'interface du client n'est pas connue (question Q-06) : ensembles, champs, authentification et sémantique
des erreurs sont des **hypothèses**, qui doivent rester confinées pour qu'un changement ne touche qu'une classe.

Les codes du système comptable (centre de coûts, fournisseur, article) ne sont pas ceux de la solution ; ils changent d'un client
à l'autre et ne peuvent pas être écrits dans le code (ADR 0005). Un envoi ne doit jamais se perdre si le système comptable est
indisponible, ni être reçu deux fois s'il est rejoué ; aucun appel réseau ne doit se faire dans une transaction d'affaires.

## Options

Connecteur : (a) un adaptateur SAP câblé ; (b) **un port `PasserelleComptable` à stratégies** au registre (`demonstration`,
`sap-btp-odata`), choisies par le réglage du tenant, sur le modèle des connecteurs fournisseurs (ADR 0157).

Codes : (i) colonnes « code comptable » ajoutées aux sites, fournisseurs et denrées ; (ii) **table de correspondances du tenant**
dans `integration` (type, code externe, identifiant interne), unique dans les deux sens.

Envois : (1) appel synchrone depuis l'action d'affaires ; (2) abonné après validation qui appelle ; (3) **boîte d'envoi écrite
avant la validation** de la transaction qui publie le fait, expédiée par la tâche planifiée hors transaction.

## Décision

**(b), (ii), (3).**

- **Connecteur, donnée du tenant** (un par tenant) : stratégie, adresse du service et du serveur de jetons (`https://` sur un hôte
  autorisé du tenant, revérifiées à chaque appel), **nom** du secret au coffre (jamais sa valeur ni un jeton en base, en journal ou
  en réponse), échanges assurés (`BUDGETS`, `FACTURES`, `PAIEMENTS`, `ENGAGEMENTS`, `DEMANDES`), fréquences des budgets et des
  factures-paiements (0 à 168 h, 0 : à la demande), activation ; réglage sur la version lue (`If-Match`), journalisé au journal de
  configuration. Une fréquence exige l'échange qu'elle planifie ; une stratégie réseau exige adresse, serveur de jetons et secret.
- **Correspondances** : `CENTRE_COUTS → site`, `FOURNISSEUR → fournisseur`, `ARTICLE → denrée`, au plus 5 000 par tenant, code
  `[A-Za-z0-9][A-Za-z0-9._/-]{0,39}` ; un objet interne n'a qu'un code par type. Sites et fournisseurs proposés sont lus par des
  ports de l'organisation et des partenaires ; la denrée se désigne par son identifiant (`integration` ne lit pas le catalogue).
- **Boîte d'envoi** : `EnvoisComptablesEcouteur` (finance) écoute `BonDeCommandeEmis`, `DemandeCreditEmise` et `DemandeChargeEmise`
  en `BEFORE_COMMIT` et programme l'envoi par le port publié `EnvoisComptables` : le fait et son envoi sont validés ou annulés
  ensemble. Unicité par (type, fait) (`ON CONFLICT DO NOTHING`) : un fait rejoué ne programme rien. Rien n'est programmé sans
  connecteur actif assurant l'échange. La tâche planifiée réserve les envois dus (`FOR UPDATE SKIP LOCKED`, bail de 5 min, 20 par
  passage) et les expédie **hors transaction** ; les codes comptables sont résolus **à l'essai** (une correspondance ajoutée après
  coup suffit à débloquer l'envoi). Reprises 1, 2, 4, 8, 16 min, abandon au sixième échec, relance par une administratrice ;
  disjoncteur ouvert 15 min après 3 échecs consécutifs (l'envoi est différé sans compter d'essai).
- **Hypothèses SAP BTP** (stratégie `sap-btp-odata`, seules connues de `ConnecteurSapBtpAdaptateur` et `ClientODataComptable`) :
  - **H1 — transport** : OData v4 JSON sur HTTPS, une adresse de base par tenant ; mêmes délais, taille de réponse bornée, refus des
    redirections et des adresses internes que les connecteurs fournisseurs (ADR 0157).
  - **H2 — authentification** : OAuth 2.0 *client credentials* ; le secret au coffre vaut `client_id:client_secret` (sinon
    `secret-absent`), envoyé en HTTP Basic au serveur de jetons ; jeton demandé à chaque opération, jamais conservé.
  - **H3 — ensembles et champs lus** : `Budgets` (`Document`, `CostCenter`, `FiscalYear`, `MonthlyAmounts[12]`, `Currency`) ;
    `SupplierInvoices?$expand=Items` (`Document`, `Supplier`, `InvoiceNumber`, `DocumentDate`, `PurchaseOrder`, `Currency`,
    `Items[Material, Quantity, NetPrice]`) ; `SupplierPayments` (`Document`, `Supplier`, `InvoiceNumber`, `PaymentDate`, `Amount`).
    Décimaux en nombre JSON ou en texte (`IEEE754Compatible=true`) ; une valeur absente ou d'un autre type est rendue vide et la
    ligne va en quarantaine.
  - **H4 — lecture incrémentale** : `$filter=LastChangeDateTime ge <instant>` (début du dernier chargement réussi) ; pagination par
    `@odata.nextLink` sur le même schéma et la même autorité seulement, au plus 20 pages et 5 000 lignes.
  - **H5 — écritures** : `POST Commitments` (engagements) et `POST CreditChargeRequests` (demandes) avec `Reference`, `Nature`,
    `CostCenter`, `Supplier`, `PostingDate`, `Amount`, `Currency` et l'en-tête `Idempotency-Key` (dérivé du fait) ; 2xx ou 409
    (déjà reçue sous cette clé) valent accusé.
  - **H6 — erreurs et essai** : 401 et 403 rendent `authentification-refusee`, tout autre statut non 2xx `refus-systeme` ; l'essai de
    connexion obtient un jeton puis lit `$metadata`, sans effet dans le système comptable.
- **Permissions** : `integration.lire` (consulter) et `integration.connecter` (régler, tester, charger, correspondances, relancer),
  administratives, sur tout le tenant.

## Conséquences

- **Positives** :
  - une spécification réelle ne change que l'adaptateur SAP et, au besoin, les correspondances ; la stratégie `demonstration` sert la
    démonstration et les essais sans réseau ;
  - aucun envoi perdu ni dupliqué : la boîte d'envoi vit dans la transaction du fait, l'idempotence est assurée des deux côtés ;
  - aucun code comptable dans le code ni dans les tables des autres modules ; un autre tenant ne voit rien (RLS forcée, 404).
- **Négatives** :
  - les imputations budgétaires échouées de VF-22 restent traitées après validation (ADR 0160), hors de cette boîte d'envoi ;
  - l'existence d'une denrée désignée par une correspondance `ARTICLE` n'est pas vérifiée (le catalogue n'est pas lu par
    `integration`) : une erreur de saisie se révèle à l'import, en quarantaine ;
  - H1 à H6 sont à confirmer avec le client ; un écart (champs, filtre, idempotence) exige une nouvelle version de l'adaptateur ;
  - un jeton par opération ajoute un aller-retour au serveur de jetons (acceptable aux volumes visés, à revoir sinon).
