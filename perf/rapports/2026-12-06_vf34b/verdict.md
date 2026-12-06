# VF-34b — Lectures composées du pilotage après correction (ENF-12), 6 décembre 2026

Correction : [ADR 0163](../../../docs/adr/0163-lectures-composees-du-pilotage-multi-sites-en-une-transaction.md) (une lecture
par source pour tous les sites, une transaction en lecture seule par lecture composée, références mémoïsées). API en profils
`local,perf` sur le port 8121, base `vinafood_perf` (jeu « volume », 22 sites dans le tenant de mesure). Synthèse :
[rapport ENF-12, §9](../../../docs/performance/rapport-tir-charge-enf12.md#9-correction-vf-34b).

## Verdict

**SLO tenus** pour les quatre lectures composées de `pilotage` (T1, 2 s), à 50 utilisateurs, sans erreur. La cible globale
d'ENF-12 en lecture (p95 < 300 ms, tous GET confondus) reste **non tenue** : 483 ms, portés par le tableau de bord et le rapport de
coûts (222 ms hors `pilotage`).

## Un utilisateur : instructions SQL, transactions et temps

Méthode du rapport ENF-12 (§5) : `log_statement = all` pour le rôle applicatif sur `vinafood_perf` (réglage retiré ensuite),
trois appels par lecture, instructions et `BEGIN` comptés dans le journal de PostgreSQL pendant l'appel. Les comptes incluent
l'authentification, la résolution des permissions et les tâches planifiées qui tombent pendant l'appel (la relève des
notifications : une transaction, d'où l'alternance de 7 et 13 transactions après correction).

| Lecture | Avant : instructions / transactions / temps | Après : instructions / transactions / temps |
|---|---|---|
| `GET /api/v1/pilotage/alertes` | 2 353 / 568 / 2,95 à 4,12 s | 85 à 110 / 7 à 13 / 0,69 à 0,85 s (2,53 s au premier appel, JVM froide) |
| `GET /api/v1/pilotage/tableau-de-bord?profil=GESTIONNAIRE` | 1 800 à 1 829 / 405 à 411 / 2,34 à 2,70 s | 668 à 697 / 7 à 13 / 1,01 à 1,82 s |
| `GET /api/v1/pilotage/anomalies` | 1 360 à 1 497 / 339 à 372 / 1,54 à 1,95 s | 54 à 80 / 7 à 13 / 0,35 à 0,60 s |
| `GET /api/v1/pilotage/rapports/couts` (axe site) | 304 à 330 / 75 à 81 / 0,26 à 0,52 s | 168 à 194 / 7 à 13 / 0,25 à 0,37 s |

Charge du poste (`uptime`, 1/5/15 min) : 47,9 / 65,3 / 45,2 avant ; 17,7 / 22,3 / 25,1 après. Le poste est partagé avec le test
d'intrusion VF-35 : les temps avant et après ne sont pas pris sous la même charge, les nombres d'instructions et de transactions
le sont.

Reste par site (tableau de bord) : 22 × ≈ 14 requêtes — présences prévues (`PrevisionsPubliees`) et coûts de l'indicateur
financier, désormais dans la transaction unique (ADR 0163, termes encore linéaires).

## Tir court : `vf34-charge`, 50 utilisateurs, 120 s de montée + 300 s

`perf/outils/executer.sh vf34-charge 50 300` ; verdict brut :
[`2026-12-06_160410_vf34-charge`](../2026-12-06_160410_vf34-charge/verdict.md). Charge du poste pendant le tir : 11,5 à 19,1
(moyenne sur 1 min ; 12 cœurs). Durée 297 s, 2 416 échantillons, 8,1 requêtes/s, **0 erreur**.

| Opération | VF-34 (50 util., p95) | VF-34b (50 util.) p50 | p95 | p99 | Statut (T1, 2 s) |
|---|---:|---:|---:|---:|---|
| `GET /api/v1/pilotage/alertes` | 7 017 ms | 474 ms | 577 ms | 639 ms | Tenu |
| `GET /api/v1/pilotage/anomalies` | 4 063 ms | 418 ms | 640 ms | 1 054 ms | Tenu |
| `GET /api/v1/pilotage/tableau-de-bord` | 4 784 ms | 803 ms | 1 179 ms | 1 256 ms | Tenu |
| `GET /api/v1/pilotage/rapports/couts` | 5 031 ms | 1 106 ms | 1 303 ms | 1 367 ms | Tenu |

| Cible ENF-12 | VF-34 (50 util.) | VF-34b (50 util.) |
|---|---|---|
| Lectures, p95 < 300 ms | non tenue : 1 183 ms (254 ms hors `pilotage`) | **non tenue** : 483 ms (222 ms hors `pilotage`) |
| Écritures, p95 < 800 ms | tenue : 227 ms | tenue : 157 ms |

Le tir est plus court (300 s au lieu de 600 s) et la charge du poste plus faible (11 à 19 au lieu de 27 à 44) que celui de VF-34 :
le tir de recette complet (`vf34-charge 50 720 -Jmontee=120`, puis 100) se rejoue en fin de série, idéalement sur la préproduction.

## Écart de méthode

Le premier lancement a échoué dès la préparation (409 sur la création du catalogue de traiteur) : le suffixe des codes du tir est
la minute de lancement (`TIR=$(date +%M)`), et la minute 03 avait déjà servi au tir de VF-34 sur la même base. Relancé à la
minute 04, sans autre changement.
