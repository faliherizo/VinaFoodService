# ADR 0187 — Prix facturé rapproché du prix convenu : sixième contrôle de cohérence, port publié de la finance

- **Statut :** Accepté · **Date :** 2026-12-20 · **Story :** [VF-60](../stories/VF-60.md) · **Exigences :** EF-63 (contrôles de
  cohérence, anomalies), EF-43 (prix facturés contre prix convenus) ; ENF-12 (lectures composées bornées)
- **Précise :** [ADR 0167](0167-exclusion-effective-des-donnees-et-controles-de-coherence.md) (contrôles de cohérence par
  registre), [ADR 0147](0147-controle-des-prix-factures-calcule-a-la-lecture.md) (contrôle des prix facturés calculé à la lecture),
  [ADR 0155](0155-anomalies-de-saisie-calculees-a-la-lecture-registre-de-detecteurs.md),
  [ADR 0163](0163-lectures-composees-du-pilotage-multi-sites-en-une-transaction.md), [ADR 0104](0104-recommandations-explicables-par-strategies.md)

## Contexte

VF-39 a ajouté le contrôle « prix reçu hors intervalle », qui ne compare que le prix de substitution saisi **à la réception**.
Le prix **facturé** (VF-21) est contrôlé chaque semaine par le conseiller aux achats dans `finance`, mais il n'apparaît pas parmi
les anomalies de saisie que le gestionnaire du donneur d'ordre examine, justifie ou exclut des calculs. VF-39 laissait ce point
ouvert (« À confirmer : comparer aussi le prix facturé ») ; il est livré sur une hypothèse de travail
([hypothèses de travail](../architecture/hypotheses-de-travail-questions-ouvertes.md)).

Contraintes :

- `pilotage` ne lit pas les tables de `finance`, de `tarification` ni d'`approvisionnement` ;
- le rapprochement d'une ligne de facture (réception attestée, prix de référence au jour de la livraison) existe déjà dans
  `finance` (`ControleFactures`, ADR 0147) : le refaire ailleurs donnerait deux vérités ;
- tolérances et activation sont des données du tenant, bornées (ADR 0005, patron `TypeAnomalie`) ;
- un détecteur s'ajoute au registre sans modifier de `switch` (ADR 0155) et lit sa source une fois pour tous les sites (ADR 0163).

## Options

1. **Port publié `finance.application.port.PrixFacturesPublies`**, implanté par `finance` en réutilisant `ControleFactures` ; une
   couche anticorruption `PrixFacturesPilotage` dans `pilotage` ; un détecteur de plus au registre.
2. `pilotage` lit les factures par un port de `finance`, les réceptions par `approvisionnement` et les prix par `tarification`, et
   refait le rapprochement : trois lectures, et une règle de prix de référence dupliquée qui divergerait de l'écran des prix facturés.
3. `finance` publie un événement « ligne en écart » à la saisie de la facture, projeté dans `pilotage` : le contrôle est calculé à
   la lecture (ADR 0147) — une réception attestée ou un prix corrigé après la saisie changerait le verdict sans nouvel événement.
4. Réutiliser le statut `EN_ECART` du contrôle hebdomadaire tel quel : ses tolérances sont celles du conseiller aux achats
   (`finance.parametrer`), et elles mêlent écart de prix et écart de quantité ; le réglage du contrôle de cohérence ne serait plus
   celui de l'écran des seuils des anomalies.

## Décision

**Option 1.**

- **Port publié** `PrixFacturesPublies.lignes(locataire, {sites, du, au})` : les lignes des factures **datées** dans la période,
  aux sites demandés, dont la réception de la commande est attestée et dont la référence au jour de la livraison est un **prix
  convenu au contrat** (un prix de liste n'est pas un accord du fournisseur). Chaque ligne publie la facture (numéro, date,
  fournisseur, commande, jour de livraison), la denrée, la quantité facturée, le prix facturé, le prix convenu, la tolérance
  négociée et le numéro du contrat. `@LectureComposeeBornee` : ≤ 1 500 factures (au-delà, `IllegalArgumentException`, jamais une
  lecture tronquée), commandes lues par lots de 300 (borne de `CommandesFacturation`), prix une lecture par facture. Aucune
  portée d'utilisateur n'y est appliquée : le lecteur applique la sienne.
- **Unités** (ADR 0103) : le prix facturé et le prix convenu sont tous deux exprimés **par unité de commande du même article**
  (l'article de la ligne de commande) : aucune conversion n'est nécessaire.
- **Contrat nommé** : `PrixReference` porte désormais le numéro du contrat (`accord`), rempli par l'adaptateur de la
  tarification ; le constructeur à trois arguments reste pour les prix de liste.
- **Type `PRIX_FACTURE_HORS_CONVENU`** au catalogue fermé, actif par défaut :

  | Réglage | Unité | Bornes | Défaut |
  |---|---|---|---|
  | seuil : tolérance en pourcentage du prix convenu | `POURCENTAGE` | 0 à 100 | 2 |
  | second réglage : tolérance en montant de la ligne | `MONTANT` (devise de tenue, entier) | 0 à 10 000 | 0 |

  Le second réglage n'est pas une fenêtre : son unité `MONTANT` le dit à l'écran (« Tolérance sur la ligne (montant) ») et son
  erreur de validation a son propre code (`pilotage.anomalies.montant-invalide`).
- **Règle** (`PolitiquePrixConvenu`, domaine pur) : une ligne est une anomalie quand l'écart de son prix unitaire, en hausse ou en
  baisse, dépasse la tolérance en pourcentage **et** que l'écart sur la ligne (quantité × écart unitaire) dépasse la tolérance en
  montant. La tolérance en pourcentage appliquée est **la plus large** de celle du tenant et de celle négociée au contrat : un prix
  que le contrat admet n'est jamais signalé. Gravité : avertissement, critique à trois fois la tolérance appliquée (arrondie à
  l'entier supérieur ; 30 % sans tolérance), comme les autres dépassements.
- **Donnée visée** : nature `FACTURE`, clé « facture|denrée », nom = désignation facturée ; jour = date de la facture ; écran de
  correction `PRIX_FACTURES` (contrôle des prix facturés de la semaine ISO de la facture, écarts seulement) ; analyse faussée :
  rapports de coûts. La facture n'est pas tracée au journal des saisies.
- **Facteurs publiés** (ADR 0104) : `FACTURE`, `FOURNISSEUR`, `COMMANDE`, `DENREE`, `ACCORD`, `LIVREE_LE`, `PRIX_CONVENU`,
  `PRIX_FACTURE`, `QUANTITE_FACTUREE`, `ECART_POURCENTAGE` (absolu), `ECART_MONTANT` (signé : positif si facturé au-dessus),
  `TOLERANCE_POURCENTAGE` (appliquée), `TOLERANCE_MONTANT`.
- **Permission** : le détecteur exige `finance.controle.lire` au site, en plus de `pilotage.anomalies.lire` ; aucune route ni
  permission nouvelle.

## Conséquences

- Positives : un seul rapprochement (celui de l'écran des prix facturés) ; le gestionnaire voit l'écart de prix parmi les autres
  incohérences, le justifie ou l'exclut des calculs, et se rend au contrôle de la semaine pour préparer la demande de crédit.
- Négatives : la détection lit les factures de la fenêtre (≤ 31 jours) et une lecture de prix par facture ; sur un très gros
  tenant, au-delà de 1 500 factures dans la fenêtre, ce détecteur est annoncé indisponible (les autres restent servis) — réduire
  la fenêtre ou filtrer par site.
- Le type s'ajoute au catalogue : les essais et specs qui énumèrent tous les types sont mis à jour.
- **Si le client répond autrement** : comparer aussi au prix de liste → retirer le filtre `estConvenu` dans
  `RapprochementPrixFactures` ; tolérances différentes → ce sont des données du tenant ; aucun contrôle → le tenant désactive le
  type. La définition de la clôture de période (VF-39) reste à confirmer, indépendamment.
