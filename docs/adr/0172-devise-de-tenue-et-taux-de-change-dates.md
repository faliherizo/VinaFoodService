# ADR 0172 — Devise de tenue du tenant et taux de change datés : conversion à la date de la facture

- **Statut :** Accepté (hypothèse de travail, Q-33 ouverte) · **Date :** 2026-12-19 · **Story :** VF-44 · **Exigences :** EF-43,
  EF-51, EF-52
- **Précise :** [ADR 0159](0159-budgets-par-site-revisions-approuvees-et-seuils-du-tenant.md) (budgets) et
  [ADR 0160](0160-journal-budgetaire-abonnes-apres-validation-et-previsionnel-calcule.md) (journal budgétaire)

## Contexte

Les budgets, les factures, les demandes de crédit et les écritures portent déjà une devise ISO 4217, CAD par défaut. Trois
calculs l'ignorent pourtant :
- l'imputation d'un achat inscrit ses écritures en CAD, quelle que soit la devise ;
- la consommation d'un budget additionne les écritures du site, quelle que soit leur devise ;
- la vue d'ensemble additionne les budgets de tous les sites.

Une facture en dollars américains fausse donc en silence le budget consommé et le contrôle des prix. La question Q-33 (factures
ou budgets en devise étrangère ?) reste sans réponse.

## Options

1. **Refuser toute devise autre que le CAD.** Écarté : un fournisseur hors Canada (équipement, denrées importées) suffit à rendre
   la saisie impossible.
2. **Additionner par devise et afficher plusieurs totaux.** Écarté : un budget et son écart n'ont de sens que dans une seule
   devise ; les seuils du tenant ne s'appliquent pas à des totaux juxtaposés.
3. **Taux lu chez un service public de taux (Banque du Canada) au moment du calcul.** Écarté : dépendance réseau dans un calcul
   budgétaire, et résultat non reproductible si le taux publié est corrigé.
4. **Devise de tenue du tenant et taux datés, donnée du tenant, appliqués une fois à la saisie.** Retenu.

## Décision

- **Devise de tenue** : paramètre versionné de la finance (`deviseTenue`, CAD par défaut). Un budget est saisi dans la devise de
  tenue ; un autre code est refusé (`finance.budget.devise-non-tenue`). Un budget reçu du système comptable dans une autre devise
  va en quarantaine.
- **Taux de change** : référentiel du tenant, `finance.taux_change`, en ajout seul :
  - contenu : devise source, date d'effet, taux vers la devise de tenue (décimal positif, 10 décimales au plus), source
    (`SAISIE` ou `COMPTABLE`), acte ;
  - unicité : devise et date d'effet, le dernier ajout fait foi pour la même date ;
  - saisi sous la permission `finance.parametrer` et inscrit au journal de configuration.
- **Taux en vigueur** : celui dont la date d'effet est la plus récente qui ne dépasse pas la date de la pièce. Le domaine le
  porte sous la forme d'un objet valeur `TauxApplique` (devise, date d'effet, taux) et d'un service pur `Conversion` :
  - montant converti = montant × taux, arrondi au cent, demi vers le haut ;
  - **une ligne de facture est convertie, puis les lignes converties sont additionnées**, pour que le total converti égale la
    somme des lignes affichées.
- **Saisie d'une facture étrangère** :
  - sans taux en vigueur, elle est refusée (`finance.taux.introuvable`, champ `devise`) ;
  - sinon la facture garde sa devise et ses montants d'origine, et enregistre le taux appliqué ;
  - les écritures (compte à payer, débours, ajustements) sont inscrites **dans la devise de tenue**, avec le montant d'origine
    et le taux en référence (facteurs publiés, ADR 0104).
- **Imputation d'un achat** : l'engagement d'une commande est inscrit dans la devise de tenue. Les prix convenus sont déjà dans
  la devise du tenant.
- **Contrôle des prix** : le prix facturé est converti avant d'être comparé au prix convenu. L'écart publie le taux.
- **Lecture** : chaque facture étrangère publie sa devise, son montant d'origine, son taux, sa date d'effet et son montant
  converti. Les consommations et les vues d'ensemble ne voient que la devise de tenue.
- **Écran** : onglet « Devises » de la page des budgets, sous `finance.parametrer` ; la lecture des paramètres financiers
  (`GET /api/v1/finance/parametres`) est ouverte à ce droit en plus de `finance.lire`, pour que la devise de tenue s'y lise sans
  le droit des transferts. Les prix d'une ligne du contrôle sont publiés dans la devise de tenue ; la devise et le prix
  d'origine sont dans sa conversion.

## Conséquences

- Positives :
  - les budgets, écarts et seuils sont justes, quelle que soit la devise de la facture ;
  - le taux est figé à la saisie : un rapport rejoué donne le même résultat ;
  - le comportement est inchangé pour un tenant sans devise étrangère, puisque CAD est la devise de tenue et qu'aucun taux n'est
    nécessaire.
- Négatives :
  - une facture étrangère ne peut pas être saisie avant que son taux le soit. L'erreur dit quel taux manque ;
  - les factures déjà saisies en devise étrangère avant cette story gardent leurs écritures en CAD au taux 1. Aucune n'existe
    dans les données de démonstration ; la migration le vérifie et échoue sinon, plutôt que de convertir en silence ;
  - le gain ou la perte de change entre la facture et son paiement n'est pas calculé : la comptabilité du client le porte.
- **Si le client répond autrement** :
  - taux fournis par SAP : une source `COMPTABLE` alimentée par le connecteur (VF-47) ;
  - aucune devise étrangère : rien à faire.
