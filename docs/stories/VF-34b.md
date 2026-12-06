# VF-34b — Lectures composées du pilotage sous leur budget (correction de VF-34)

| | |
|---|---|
| Exigences | ENF-12 (lectures p95 < 300 ms ; 50 utilisateurs simultanés sans dégradation ; calculs lourds asynchrones) |
| Origine dans l'appel | Devis §4.10 |
| Modules | `pilotage` (lectures composées) ; ports publiés de `inventaire`, `production`, `audit`, `prevision` |
| Dépend de | VF-34 (tir de charge, [rapport](../performance/rapport-tir-charge-enf12.md) §5) ; VF-14, VF-24, VF-25, VF-31 |
| Décision | [ADR 0163](../adr/0163-lectures-composees-du-pilotage-multi-sites-en-une-transaction.md) : une lecture par source pour tous les sites, une transaction en lecture seule par lecture composée, références mémoïsées ; calcul asynchrone matérialisé en étape suivante |

## Récit

En tant que **gestionnaire du donneur d'ordre**, je veux que les alertes, les anomalies, le tableau de bord et le rapport de coûts
s'affichent en moins de deux secondes même quand 50 personnes travaillent en même temps, pour piloter tous mes sites sans
attendre.

## Critères d'acceptation

| # | Critère | Résultat |
|---|---|---|
| CA-1 | Les ports publiés consommés par le pilotage lisent tous les sites demandés en une requête par source, regroupée par site, sans briser l'isolation des modules ni la portée d'organisation. | Fait : inventaire (lots, congélations, positions, comptes, état), surplus, portions servies, saisies, présences réelles |
| CA-2 | Une lecture composée s'exécute dans une seule transaction en lecture seule ; le tenant et la RLS restent corrects ; une source en échec est annoncée sans éteindre les autres. | Fait : `LectureUniquePilotage` (alertes, anomalies, tableau de bord, rapport, export, évolution) |
| CA-3 | Les références ne sont lues qu'une fois par requête, sans cache partagé entre tenants. | Fait : `ReferencesDetection` (libellés des types de repas) ; désignations lues une fois par source |
| CA-4 | Les bornes restent énoncées par site (`@LectureComposeeBornee`) et un dépassement est refusé explicitement. | Fait : essais de dépassement par site (saisies, présences, portions, pertes) |
| CA-5 | Mesure avant/après à un utilisateur (instructions SQL, transactions, temps) et tir court `vf34-charge` à 50 utilisateurs. | Fait : les quatre lectures sous 2 s au p95 à 50 utilisateurs ; voir « Résultats » |

## Conception

- **Ports multi-sites** (ADR 0163 §1) : chaque critère de `pilotage` porte un ensemble de sites (`CriteresJoursSites`,
  `CriteresSaisiesPilotage`, `CriteresSurveillance`) ; chaque port rend `Map<site, List<…>>`. Les adaptateurs de `pilotage`
  traduisent par `ParSiteMappeur` (sites en texte à l'aller, clés UUID au retour).
- **SQL** : `site_id IN (:sites)` ; `ROW_NUMBER() OVER (PARTITION BY site_id …)` garde la borne de 100 échéances par site ;
  `DISTINCT ON (site_id, denree_id)` pour les derniers comptes. Les bornes « par lecture » sont lues à `borne × sites + 1` lignes,
  puis contrôlées site par site.
- **Sources et détecteurs** : reçoivent la liste des sites examinés et rendent les alertes ou anomalies de tous en un appel ;
  `CalculAlertes` et `CalculAnomalies` appellent chaque source une fois.
- **Transaction** : port applicatif `LectureUniquePilotage`, adaptateur `TransactionTemplate` en lecture seule (propagation
  `REQUIRED`), toujours annulé en fin de lecture : une source en échec marque la transaction à annuler sans faire échouer le
  `COMMIT` final.
- **Séquence** (alertes) : contrôleur → `AlertesGestionnaire` → `LectureUniquePilotage.lire` (BEGIN READ ONLY) → `CalculAlertes`
  → pour chaque source : un appel au port publié (set_config du tenant, une requête) → accusés → page → ROLLBACK.
- **MCD** : inchangé (aucune table, aucun changeset).
- **Contrat d'API** : inchangé (OpenAPI identique).
- **OWASP** : aucune entrée nouvelle ; les sites passés aux ports sont ceux de la portée d'organisation, filtrés avant l'appel ;
  un identifiant de site mal formé est ignoré, jamais interpolé (paramètres liés) ; RLS forcée vérifiée dans la transaction
  partagée (`LectureUniquePilotageAdaptateurTest`).

## Tests

- Intégration PostgreSQL : `SurveillanceInventairePublieeAdaptateurTest` (nouveau), `PortionsServiesPublieesAdaptateurTest`
  (nouveau), `LectureUniquePilotageAdaptateurTest` (nouveau), `SurplusPubliesAdaptateurTest`, `SaisiesPublieesAdaptateurTest`,
  `PresencesReellesPublieesAdaptateurTest`, `AdaptateursAnomaliesTest` (multi-sites, sites mal formés, bornes par site).
- Unitaires : `AlertesPilotageTest` (une lecture par source pour tous les sites, une transaction, dépassement des agrégats de
  pertes), `AnomaliesPilotageTest` (saisies et libellés lus sans répétition par site), `LecturesMultiSitesPilotageTest`.
- BDD : scénario « ENF-12 — Les alertes de tous les sites se lisent en une fois » de
  [`46-alertes.md`](../../backend/src/bdd/scenarios/46-alertes.md), requête « les alertes de tous les sites » de `alertes.json`.

## Résultats

Synthèse : [rapport ENF-12, « Correction VF-34b »](../performance/rapport-tir-charge-enf12.md#9-correction-vf-34b) ; tir court :
[`perf/rapports/2026-12-06_vf34b/verdict.md`](../../perf/rapports/2026-12-06_vf34b/verdict.md).

| Lecture | Un utilisateur : instructions / transactions, avant → après | 50 utilisateurs : p95 VF-34 → VF-34b |
|---|---|---|
| Alertes | 2 353 / 568 → 85 / 7 | 7 017 → 577 ms ✔ |
| Anomalies | ≈ 1 400 / ≈ 350 → 54 / 7 | 4 063 → 640 ms ✔ |
| Tableau de bord (gestionnaire) | ≈ 1 820 / ≈ 410 → ≈ 690 / 7 | 4 784 → 1 179 ms ✔ |
| Rapport de coûts (axe site) | ≈ 310 / ≈ 77 → 168 / 7 | 5 031 → 1 303 ms ✔ |

À un utilisateur : alertes 0,69 à 0,85 s, anomalies 0,35 à 0,60 s, tableau de bord 1,0 à 1,8 s, rapport 0,25 à 0,37 s (poste
partagé, charge 17,7). Tir court à 50 utilisateurs : 0 erreur ; écritures p95 157 ms ; lectures p95 483 ms (222 ms hors
`pilotage`) : la cible globale ENF-12 des lectures reste **non tenue**, portée par le tableau de bord et le rapport de coûts.

## Écarts

- Cible « idéalement < 500 ms à un utilisateur » atteinte pour les anomalies seulement ; alertes à 0,7 à 0,85 s, tableau de bord
  à 1,0 à 1,8 s ; la cible globale des lectures d'ENF-12 (p95 < 300 ms) reste non tenue (483 ms).
- Termes encore proportionnels au nombre de sites : présences prévues du tableau de bord (`PrevisionsPubliees`, ≈ 20 requêtes par
  site) et coûts du rapport (une lecture par site) ; ils partagent désormais la transaction unique. Prochaine cible, avant le
  calcul asynchrone (ADR 0163, étape suivante).
- Une source en échec perd désormais tous ses sites, et non un seul (ADR 0163, conséquences).
- Mesures sur un poste partagé avec le test d'intrusion VF-35 : le tir de recette complet se rejoue en fin de série.
- Aucun écran touché : pas d'écart de maquette, pas de ligne nouvelle à la matrice des opérations par rôle.
