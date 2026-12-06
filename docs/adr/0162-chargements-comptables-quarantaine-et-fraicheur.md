# ADR 0162 — Chargements comptables : import par les ports de la finance, quarantaine ligne à ligne, fraîcheur publiée

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-27](../stories/VF-27.md) · **Exigences :** EF-56, ENF-04 (et EF-43,
  EF-51 servis par les données reçues)
- **S'appuie sur :** [ADR 0161](0161-connecteur-financier-strategies-correspondances-et-boite-d-envoi-comptable.md) (connecteur,
  correspondances, hypothèses SAP), [ADR 0136](0136-reprise-des-donnees-cibles-publiees-par-les-modules-lots-rejouables.md) (cibles
  publiées par les modules), [ADR 0147](0147-controle-des-prix-factures-calcule-a-la-lecture.md) (factures),
  [ADR 0159](0159-budgets-par-site-revisions-approuvees-et-seuils-du-tenant.md) (budgets et révisions approuvées)

## Contexte

Les budgets, factures et paiements reçus du système comptable doivent entrer dans la finance sans contourner ses règles (budget
approuvé par une autre personne que son auteur, contrôle des prix d'une facture, débours borné au solde). Une ligne au code inconnu
ou invalide ne doit pas bloquer les autres ; l'administratrice doit savoir quoi corriger. L'écran des budgets affichait une
fraîcheur provisoire (dernière écriture du journal, VF-22) en attendant le connecteur, et la maquette 18 demande le bandeau
« données comptables du … ; l'échange suivant a échoué ».

## Options

Entrée dans la finance : (a) écriture directe des tables de la finance par `integration` ; (b) **port publié `CibleComptable`**
déclaré par `integration` et implémenté par la finance, qui appelle ses propres gestionnaires.

Granularité : (i) un chargement, une transaction (tout ou rien) ; (ii) **une transaction par ligne**, lignes refusées mises de côté.

Fraîcheur : (1) calculée par la finance depuis son journal ; (2) **publiée par `integration`** (port `DonneesComptables`) et lue par
la finance au travers d'une couche anticorruption.

## Décision

**(b), (ii), (2).**

- **Déclenchement** : la tâche planifiée réserve les chargements échus selon les fréquences du connecteur (bail de 5 min) ; une
  administratrice peut charger à la demande (`POST /api/v1/integration/financier/chargements?type=`). La lecture se fait hors
  transaction, par la stratégie du connecteur, au travers du disjoncteur ; seules les lignes modifiées depuis le **début du dernier
  chargement réussi** du même type sont demandées (H4).
- **Traduction** : chaque code (centre de coûts, fournisseur, article) est traduit par les correspondances du tenant ; un code sans
  correspondance met la ligne en quarantaine (`centre-couts-inconnu`, `fournisseur-inconnu`, `article-inconnu`) sans appeler la
  finance.
- **Import** (`CibleComptableFinanceAdaptateur`, finance) : chaque ligne dans sa transaction, par les gestionnaires de la finance
  agissant pour tout le tenant :
  - **budget** : saisi en **brouillon** s'il n'existe pas pour ce site et cet exercice (prestataire : celui qui dessert le site),
    sinon révisé en brouillon s'il diffère de la révision courante, ignoré s'il est identique ; **une personne l'approuve ensuite** ;
  - **facture** : saisie par la saisie de la finance (mêmes contrôles qu'à l'écran), une seule fois par numéro et fournisseur, le
    fournisseur comptable devant être celui de la commande réglée (`finance.facture.fournisseur-discordant`) ;
  - **paiement** : débours de la facture retrouvée par fournisseur et numéro, unique par fait (dérivé de la référence du document),
    jamais au-delà du solde.
- **Quarantaine** : une ligne refusée (code inconnu, validation, règle de la finance) est consignée avec son rang, la référence de
  son document et le **code du motif** (première erreur d'une validation), qui dit quoi corriger ; les suivantes continuent. Aucun
  contenu reçu n'est gardé : seulement compteurs (lues, importées, déjà présentes, rejetées), références et motifs, en ajout seul.
  Un chargement échoué (réseau, refus, disjoncteur) est consigné avec son code et aucune ligne.
- **Fraîcheur** : `integration` publie, par `DonneesComptables`, l'activation du connecteur, la fin du dernier chargement réussi et
  du dernier échoué, et le retard (l'échec est le plus récent). Les références des budgets la portent (`donneesComptables`) ; l'écran
  date ses données du dernier chargement réussi d'un connecteur actif, sinon de la dernière écriture du journal, et affiche le
  bandeau quand l'échange suivant a échoué.

## Conséquences

- **Positives** :
  - aucune règle de la finance n'est contournée : le double contrôle des budgets, le contrôle des prix et la borne des débours
    s'appliquent aux données reçues comme aux saisies ;
  - une ligne fautive n'arrête pas un chargement ; rejouer un chargement ne duplique rien (budget identique ignoré, facture et débours
    uniques) ;
  - `integration` ne lit aucune table de la finance, la finance ne voit aucun type d'`integration` hors de son adaptateur.
- **Négatives** :
  - un budget reçu reste en brouillon tant qu'une personne ne l'a pas approuvé : la consommation se mesure sur la dernière révision
    approuvée ;
  - un chargement de 5 000 lignes fait 5 000 transactions courtes (acceptable ; le volume réel est à mesurer avec le client) ;
  - la quarantaine ne se rejoue pas ligne par ligne : on corrige la correspondance, puis on recharge (les lignes déjà importées sont
    comptées « déjà présentes »), ce qui suppose que le système comptable rende à nouveau la ligne (filtre H4 sur la date de
    modification : un nouveau chargement sans `depuis` peut être nécessaire, à confirmer avec le client).
