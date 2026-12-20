# ADR 0175 — Profil OData paramétrable du connecteur comptable : collections, champs, filtre incrémental, envoi du secret

- **Statut :** Accepté (hypothèse de travail, Q-06 ouverte) · **Date :** 2026-12-19 · **Story :** VF-47 · **Exigences :** EF-56,
  ENF-04
- **Précise :** [ADR 0161](0161-connecteur-financier-strategies-correspondances-et-boite-d-envoi-comptable.md) (connecteur
  financier, stratégies, correspondances)

## Contexte

Le connecteur SAP BTP de VF-27 suit les hypothèses H1 à H6. Plusieurs éléments sont des **constantes du code** :
- les collections : `Budgets`, `SupplierInvoices?$expand=Items`, `SupplierPayments`, `Commitments`, `CreditChargeRequests` ;
- les noms des champs lus et écrits ;
- le champ du filtre incrémental, `LastChangeDateTime` ;
- le mode d'envoi du secret au point de jeton : HTTP Basic.

Une plateforme BTP réelle expose ses services sous des noms propres au client : une extension CAP, un service de l'API Business
Hub ou une vue CDS. Le moindre écart impose donc une livraison. La question Q-06 (spécifications de la plateforme) reste sans
réponse.

## Options

1. **Attendre la spécification.** Écarté : l'intégration est imposée par l'appel, et l'écart se découvrirait à la mise en
   service.
2. **Mappage libre par expressions (JSONPath, gabarits).** Écarté : surface d'injection dans les URL et `$filter`, et un
   mappage impossible à valider à la saisie.
3. **Profil OData typé : noms validés comme identifiants OData, structure fixe.** Retenu.

## Décision

- **Profil OData**, donnée du tenant versionnée, rattachée à un connecteur comptable du protocole `SAP_BTP`. Il contient :
  - **collections** : budgets, factures, lignes de facture (propriété de navigation développée), paiements, engagements,
    demandes de crédit ou de charge ;
  - **champs** : pour chaque champ logique lu ou écrit par l'adaptateur (document, centre de coût, exercice, montants mensuels,
    devise, fournisseur, numéro de facture, date, commande, article, quantité, prix net, montant, date de paiement, référence,
    nature, date d'imputation), le nom distant ;
  - **filtre incrémental** : nom du champ de dernière modification ;
  - **envoi du secret** au point de jeton : `BASIC` (défaut, H2) ou `CORPS` (`client_id` et `client_secret` dans le formulaire,
    RFC 6749 § 2.3.1).
- **Défauts** : un connecteur sans profil enregistré utilise le profil H1 à H6. Le comportement actuel reste donc le défaut.
- **Validation** à la saisie, champ par champ :
  - chaque nom doit être un identifiant OData simple, `[A-Za-z_][A-Za-z0-9_]{0,127}` (`integration.profil.nom-invalide`), sans
    point, barre, espace, guillemet ni paramètre ;
  - un nom ne peut pas servir à deux champs logiques d'une même collection (`integration.profil.champ-en-double`).
  - L'adaptateur compose les URL et le `$filter` à partir de ces noms et encode chaque valeur : aucune chaîne saisie n'est
    concaténée sans validation.
- **Lecture et écriture** :
  - `GET` et `PUT /api/v1/integration/comptable/connecteurs/{id}/profil`, sous `integration.connecter` et `If-Match` ;
  - chaque remplacement est inscrit au journal de configuration ;
  - l'essai du connecteur (jeton, puis `GET $metadata`) vérifie en plus que **chaque collection du profil** figure dans les
    métadonnées, et nomme celles qui manquent ;
  - un onglet « Profil OData » dans l'écran du connecteur comptable.
- **Hors périmètre** :
  - un protocole autre qu'OData : fichier déposé, SOAP ou IDoc. Il prendra la forme d'une nouvelle passerelle inscrite au
    registre des stratégies de l'ADR 0161 ;
  - les taux de change lus de SAP : source `COMPTABLE` de l'ADR 0172, à brancher sur ce profil.

## Conséquences

- Positives :
  - un écart de nommage se règle sans livraison ;
  - l'essai du connecteur détecte une collection absente avant la mise en service ;
  - les défauts conservent les essais de contrat existants.
- Négatives :
  - un profil mal saisi échoue à l'échange, pas à la saisie, si les noms sont valides mais faux. L'essai du connecteur couvre
    les collections, pas encore les champs, faute d'analyse complète du document `$metadata` ;
  - une structure de réponse différente, par exemple des montants mensuels en douze champs plutôt qu'en tableau, demande
    toujours une nouvelle version de l'adaptateur.
- **Si le client répond autrement** : le profil du tenant est rempli à partir de sa spécification ; un protocole différent
  appelle une nouvelle passerelle.

## Précisions de l'implémentation (VF-47)

- **Route** : le connecteur comptable est unique par tenant et publié sous `/api/v1/integration/financier/connecteur` depuis
  VF-27. Le profil en est une sous-ressource sans identifiant : `GET` et `PUT /api/v1/integration/financier/connecteur/profil`.
- **Version** : `ETag` `"0"` tant que le défaut s'applique ; un remplacement sur une version dépassée rend 409 (ADR 0040).
- **Champs** : un nom distant par champ logique, partagé par les collections où il figure ; le doublon est jugé collection par
  collection (`champs.<CHAMP>`). Un code inconnu est refusé (`integration.profil.code-inconnu`), un envoi inconnu aussi
  (`integration.profil.envoi-invalide`).
- **Essai** : une collection est tenue pour déclarée si `$metadata` contient `Name="<nom>"` (CSDL XML) ou la clé `"<nom>":`
  (CSDL JSON). Les absentes sont rendues dans `absentes` du résultat de l'essai.
- **Stockage** : `integration.profil_odata`, listes `CODE=Nom` contrôlées en base, RLS forcée, sans suppression.

