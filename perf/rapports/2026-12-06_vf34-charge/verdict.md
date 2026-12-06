# VF-34 — Tir de charge composite (ENF-12), 6 décembre 2026

Plan `vf34-charge` (six populations, réflexion de 3 à 7 s, montée de 120 s), API en profils `local,perf` sur une base neuve
`vinafood_perf` (jeu « volume »). Poste de mesure partagé avec d'autres chantiers : charge moyenne de 27 à 44 sur 12 cœurs
pendant les paliers. Synthèse et diagnostic : [rapport ENF-12](../../../docs/performance/rapport-tir-charge-enf12.md).

## Verdict

**ÉCHEC du verdict SLO**, sur les quatre lectures composées du module `pilotage` (classe T1, 2 s) seulement : alertes, anomalies,
tableau de bord et rapport de coûts. Tout le reste est tenu, aux deux paliers, sans aucune erreur.

| Cible ENF-12 | 50 utilisateurs | 100 utilisateurs |
|---|---|---|
| Lectures, p95 < 300 ms | **non tenue** : 1 183 ms (254 ms hors `pilotage`) | **non tenue** : 1 195 ms |
| Écritures, p95 < 800 ms | tenue : 227 ms | tenue : 194 ms |
| Sans dégradation à 50, marge | 0 erreur, aucune collecte complète, ≤ 14 connexions | 0 erreur ; débit doublé (17,8/s) sans hausse des centiles : marge ≥ 2× |

Verdicts SLO bruts (`verifier-slo`) : [`2026-12-06_130344_vf34-charge`](../2026-12-06_130344_vf34-charge/verdict.md) (50) et
[`2026-12-06_131930_vf34-charge`](../2026-12-06_131930_vf34-charge/verdict.md) (100). Les fichiers bruts (`resultats.jtl`,
`tableau-de-bord/`) restent sur le poste de mesure (`.gitignore`).

# Palier nominal : 50 utilisateurs (120 s de montée + 600 s)


- Durée : 717 s ; échantillons : 6447 ; débit moyen : 9.0 requêtes/s.
- Erreurs : 0 (0.00%)

### Cibles globales d'ENF-12

| Cible ENF-12 | Échantillons | p50 | p95 | p99 | Cible p95 | Statut |
|---|---:|---:|---:|---:|---:|---|
| Lectures (GET) | 5111 | 49 ms | 1183 ms | 2788 ms | < 300 ms | **Non tenu** |
| Écritures | 1336 | 66 ms | 227 ms | 326 ms | < 800 ms | Tenu |

### Par opération (de la plus lente à la plus rapide au p95)

| Opération | Échantillons | Débit (/s) | p50 | p95 | p99 | Max | Erreurs |
|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/v1/pilotage/alertes` | 74 | 0.10 | 2213 ms | 7017 ms | 8341 ms | 8341 ms | 0 |
| `GET /api/v1/pilotage/rapports/couts` | 73 | 0.10 | 1509 ms | 5031 ms | 6217 ms | 6217 ms | 0 |
| `GET /api/v1/pilotage/tableau-de-bord` | 74 | 0.10 | 1347 ms | 4784 ms | 5710 ms | 5710 ms | 0 |
| `GET /api/v1/pilotage/anomalies` | 104 | 0.15 | 1358 ms | 4063 ms | 4785 ms | 5291 ms | 0 |
| `GET /api/v1/menu/cycles/{id}/controles` | 128 | 0.18 | 303 ms | 710 ms | 888 ms | 1072 ms | 0 |
| `GET /api/v1/inventaire/sites/{siteId}/denrees` | 194 | 0.27 | 223 ms | 603 ms | 739 ms | 800 ms | 0 |
| `GET /api/v1/finance/budgets/previsionnel` | 73 | 0.10 | 190 ms | 548 ms | 807 ms | 807 ms | 0 |
| `GET /api/v1/menu/cycles/{id}/cout-previsionnel` | 128 | 0.18 | 218 ms | 520 ms | 641 ms | 725 ms | 0 |
| `POST /api/v1/production/pertes` | 195 | 0.27 | 98 ms | 328 ms | 632 ms | 802 ms | 0 |
| `GET /api/v1/couts/recettes` | 132 | 0.18 | 90 ms | 277 ms | 301 ms | 364 ms | 0 |
| `POST /api/v1/tarification/listes-prix` | 164 | 0.23 | 101 ms | 266 ms | 302 ms | 475 ms | 0 |
| `PUT /api/v1/production/productions` | 197 | 0.27 | 60 ms | 242 ms | 317 ms | 326 ms | 0 |
| `POST /api/v1/inventaire/sites/{siteId}/ajustements` | 135 | 0.19 | 64 ms | 239 ms | 264 ms | 330 ms | 0 |
| `GET /api/v1/recette/recettes` | 136 | 0.19 | 66 ms | 225 ms | 328 ms | 972 ms | 0 |
| `GET /api/v1/production/references` | 197 | 0.27 | 54 ms | 216 ms | 250 ms | 411 ms | 0 |
| `GET /api/v1/inventaire/sites/{siteId}` | 136 | 0.19 | 59 ms | 189 ms | 218 ms | 256 ms | 0 |
| `GET /api/v1/prevision/previsions` | 128 | 0.18 | 56 ms | 189 ms | 228 ms | 269 ms | 0 |
| `GET /api/v1/inventaire/sites/{siteId}/lots` | 190 | 0.27 | 58 ms | 168 ms | 233 ms | 247 ms | 0 |
| `POST /api/v1/menu/cycles` | 127 | 0.18 | 41 ms | 168 ms | 231 ms | 319 ms | 0 |
| `POST /api/v1/referentiels/catalogues/{id}/valeurs` | 102 | 0.14 | 49 ms | 162 ms | 208 ms | 214 ms | 0 |
| `POST /api/v1/traiteur/demandes` | 229 | 0.32 | 46 ms | 160 ms | 195 ms | 387 ms | 0 |
| `GET /api/v1/finance/budgets/consommation` | 73 | 0.10 | 60 ms | 155 ms | 250 ms | 250 ms | 0 |
| `GET /api/v1/synchronisation/sites/{siteId}/paquet` | 187 | 0.26 | 40 ms | 153 ms | 221 ms | 241 ms | 0 |
| `GET /api/v1/traiteur/references` | 230 | 0.32 | 42 ms | 151 ms | 211 ms | 218 ms | 0 |
| `GET /api/v1/menu/cycles/{id}/calendrier` | 132 | 0.18 | 40 ms | 148 ms | 243 ms | 293 ms | 0 |
| `POST /api/v1/synchronisation/lots` | 187 | 0.26 | 40 ms | 143 ms | 192 ms | 198 ms | 0 |
| `GET /api/v1/tarification/listes-prix` | 259 | 0.36 | 36 ms | 141 ms | 190 ms | 201 ms | 0 |
| `GET /api/v1/recette/recettes/{id}/versions/{numero}` | 133 | 0.19 | 42 ms | 140 ms | 171 ms | 217 ms | 0 |
| `GET /api/v1/tarification/quarantaine` | 167 | 0.23 | 33 ms | 137 ms | 173 ms | 174 ms | 0 |
| `GET /api/v1/tarification/contrats` | 91 | 0.13 | 39 ms | 136 ms | 229 ms | 229 ms | 0 |
| `GET /api/v1/production/pertes` | 195 | 0.27 | 35 ms | 136 ms | 199 ms | 202 ms | 0 |
| `GET /api/v1/finance/controle-prix` | 73 | 0.10 | 33 ms | 127 ms | 211 ms | 211 ms | 0 |
| `GET /api/v1/recette/recettes/{id}` | 135 | 0.19 | 37 ms | 126 ms | 183 ms | 234 ms | 0 |
| `GET /api/v1/traiteur/mes-demandes` | 233 | 0.33 | 34 ms | 124 ms | 170 ms | 265 ms | 0 |
| `GET /api/v1/acces/roles` | 106 | 0.15 | 33 ms | 123 ms | 178 ms | 279 ms | 0 |
| `GET /api/v1/production/journee` | 199 | 0.28 | 35 ms | 122 ms | 178 ms | 299 ms | 0 |
| `GET /api/v1/traiteur/demandes/{id}` | 228 | 0.32 | 33 ms | 121 ms | 158 ms | 191 ms | 0 |
| `GET /api/v1/tarification/references` | 256 | 0.36 | 33 ms | 117 ms | 149 ms | 196 ms | 0 |
| `GET /api/v1/menu/cycles` | 132 | 0.18 | 30 ms | 117 ms | 184 ms | 271 ms | 0 |
| `GET /api/v1/acces/utilisateurs` | 107 | 0.15 | 32 ms | 114 ms | 168 ms | 201 ms | 0 |
| `GET /api/v1/synchronisation/sites` | 15 | 0.02 | 32 ms | 112 ms | 112 ms | 112 ms | 0 |
| `GET /api/v1/pilotage/alertes/parametres` | 103 | 0.14 | 30 ms | 111 ms | 128 ms | 182 ms | 0 |
| `GET /api/v1/approvisionnement/receptions` | 187 | 0.26 | 30 ms | 109 ms | 167 ms | 217 ms | 0 |
| `GET /api/v1/audit/saisies` | 103 | 0.14 | 35 ms | 97 ms | 181 ms | 255 ms | 0 |

### Ressources

| Ressource | Moyenne | Maximum |
|---|---:|---:|
| Charge du poste (1 min, 12 cœurs) | 44 | 94 |
| CPU de l'API (% d'un cœur) | 42 | 217 |
| Mémoire résidente de l'API (Mo) | 743 | 894 |
| Tas JVM utilisé (Mo) | 221 | 293 |
| Connexions actives à la base | 0 | 1 |
| Connexions ouvertes à la base | 11 | 14 |
| Collectes du tas pendant le tir (jeunes / complètes) | 173 | 0 |

68 échantillons, toutes les 10 s, de 13:03:45 à 13:15:57.


# Palier de dépassement : 100 utilisateurs (120 s de montée + 600 s)


- Durée : 717 s ; échantillons : 12792 ; débit moyen : 17.8 requêtes/s.
- Erreurs : 0 (0.00%)

### Cibles globales d'ENF-12

| Cible ENF-12 | Échantillons | p50 | p95 | p99 | Cible p95 | Statut |
|---|---:|---:|---:|---:|---:|---|
| Lectures (GET) | 10146 | 43 ms | 1195 ms | 2824 ms | < 300 ms | **Non tenu** |
| Écritures | 2646 | 56 ms | 194 ms | 306 ms | < 800 ms | Tenu |

### Par opération (de la plus lente à la plus rapide au p95)

| Opération | Échantillons | Débit (/s) | p50 | p95 | p99 | Max | Erreurs |
|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/v1/pilotage/rapports/couts` | 145 | 0.20 | 1784 ms | 5420 ms | 6606 ms | 6764 ms | 0 |
| `GET /api/v1/pilotage/alertes` | 149 | 0.21 | 2062 ms | 5364 ms | 6752 ms | 7132 ms | 0 |
| `GET /api/v1/pilotage/tableau-de-bord` | 150 | 0.21 | 1396 ms | 4185 ms | 5140 ms | 5323 ms | 0 |
| `GET /api/v1/pilotage/anomalies` | 209 | 0.29 | 1331 ms | 3902 ms | 4174 ms | 4431 ms | 0 |
| `GET /api/v1/finance/budgets/previsionnel` | 143 | 0.20 | 180 ms | 556 ms | 734 ms | 826 ms | 0 |
| `GET /api/v1/menu/cycles/{id}/controles` | 255 | 0.36 | 283 ms | 544 ms | 663 ms | 766 ms | 0 |
| `GET /api/v1/inventaire/sites/{siteId}/denrees` | 386 | 0.54 | 203 ms | 450 ms | 585 ms | 637 ms | 0 |
| `GET /api/v1/menu/cycles/{id}/cout-previsionnel` | 255 | 0.36 | 207 ms | 385 ms | 578 ms | 663 ms | 0 |
| `POST /api/v1/production/pertes` | 387 | 0.54 | 87 ms | 276 ms | 370 ms | 562 ms | 0 |
| `POST /api/v1/tarification/listes-prix` | 321 | 0.45 | 108 ms | 263 ms | 405 ms | 495 ms | 0 |
| `GET /api/v1/couts/recettes` | 259 | 0.36 | 84 ms | 219 ms | 307 ms | 328 ms | 0 |
| `PUT /api/v1/production/productions` | 392 | 0.55 | 51 ms | 175 ms | 262 ms | 402 ms | 0 |
| `GET /api/v1/finance/budgets/consommation` | 143 | 0.20 | 52 ms | 166 ms | 205 ms | 297 ms | 0 |
| `POST /api/v1/inventaire/sites/{siteId}/ajustements` | 261 | 0.36 | 54 ms | 163 ms | 247 ms | 288 ms | 0 |
| `GET /api/v1/recette/recettes` | 267 | 0.37 | 57 ms | 154 ms | 213 ms | 1444 ms | 0 |
| `GET /api/v1/inventaire/sites/{siteId}/lots` | 384 | 0.54 | 56 ms | 151 ms | 206 ms | 216 ms | 0 |
| `GET /api/v1/prevision/previsions` | 253 | 0.35 | 50 ms | 151 ms | 234 ms | 239 ms | 0 |
| `GET /api/v1/production/references` | 395 | 0.55 | 47 ms | 146 ms | 180 ms | 242 ms | 0 |
| `GET /api/v1/inventaire/sites/{siteId}` | 263 | 0.37 | 54 ms | 145 ms | 198 ms | 341 ms | 0 |
| `POST /api/v1/referentiels/catalogues/{id}/valeurs` | 204 | 0.28 | 42 ms | 139 ms | 239 ms | 330 ms | 0 |
| `POST /api/v1/traiteur/demandes` | 455 | 0.63 | 42 ms | 133 ms | 194 ms | 226 ms | 0 |
| `GET /api/v1/traiteur/references` | 461 | 0.64 | 38 ms | 125 ms | 178 ms | 213 ms | 0 |
| `GET /api/v1/synchronisation/sites/{siteId}/paquet` | 379 | 0.53 | 35 ms | 122 ms | 197 ms | 230 ms | 0 |
| `POST /api/v1/menu/cycles` | 250 | 0.35 | 38 ms | 122 ms | 151 ms | 182 ms | 0 |
| `GET /api/v1/recette/recettes/{id}/versions/{numero}` | 260 | 0.36 | 37 ms | 119 ms | 157 ms | 181 ms | 0 |
| `GET /api/v1/tarification/contrats` | 177 | 0.25 | 34 ms | 113 ms | 180 ms | 185 ms | 0 |
| `GET /api/v1/menu/cycles/{id}/calendrier` | 257 | 0.36 | 38 ms | 113 ms | 152 ms | 160 ms | 0 |
| `GET /api/v1/production/journee` | 400 | 0.56 | 32 ms | 108 ms | 174 ms | 220 ms | 0 |
| `GET /api/v1/tarification/listes-prix` | 509 | 0.71 | 34 ms | 105 ms | 160 ms | 292 ms | 0 |
| `GET /api/v1/recette/recettes/{id}` | 264 | 0.37 | 34 ms | 105 ms | 143 ms | 428 ms | 0 |
| `GET /api/v1/traiteur/mes-demandes` | 465 | 0.65 | 31 ms | 104 ms | 161 ms | 190 ms | 0 |
| `GET /api/v1/tarification/quarantaine` | 325 | 0.45 | 29 ms | 104 ms | 150 ms | 295 ms | 0 |
| `POST /api/v1/synchronisation/lots` | 376 | 0.52 | 35 ms | 102 ms | 137 ms | 147 ms | 0 |
| `GET /api/v1/audit/saisies` | 208 | 0.29 | 30 ms | 100 ms | 138 ms | 141 ms | 0 |
| `GET /api/v1/tarification/references` | 496 | 0.69 | 30 ms | 99 ms | 129 ms | 184 ms | 0 |
| `GET /api/v1/production/pertes` | 390 | 0.54 | 33 ms | 99 ms | 157 ms | 270 ms | 0 |
| `GET /api/v1/menu/cycles` | 258 | 0.36 | 28 ms | 97 ms | 124 ms | 183 ms | 0 |
| `GET /api/v1/traiteur/demandes/{id}` | 454 | 0.63 | 30 ms | 94 ms | 133 ms | 361 ms | 0 |
| `GET /api/v1/finance/controle-prix` | 143 | 0.20 | 31 ms | 93 ms | 126 ms | 133 ms | 0 |
| `GET /api/v1/synchronisation/sites` | 30 | 0.04 | 30 ms | 90 ms | 107 ms | 107 ms | 0 |
| `GET /api/v1/approvisionnement/receptions` | 382 | 0.53 | 27 ms | 84 ms | 129 ms | 179 ms | 0 |
| `GET /api/v1/acces/utilisateurs` | 213 | 0.30 | 31 ms | 82 ms | 111 ms | 284 ms | 0 |
| `GET /api/v1/acces/roles` | 212 | 0.30 | 30 ms | 78 ms | 120 ms | 141 ms | 0 |
| `GET /api/v1/pilotage/alertes/parametres` | 207 | 0.29 | 26 ms | 78 ms | 93 ms | 95 ms | 0 |

### Ressources

| Ressource | Moyenne | Maximum |
|---|---:|---:|
| Charge du poste (1 min, 12 cœurs) | 27 | 44 |
| CPU de l'API (% d'un cœur) | 77 | 254 |
| Mémoire résidente de l'API (Mo) | 745 | 891 |
| Tas JVM utilisé (Mo) | 206 | 280 |
| Connexions actives à la base | 0 | 3 |
| Connexions ouvertes à la base | 14 | 19 |
| Collectes du tas pendant le tir (jeunes / complètes) | 394 | 0 |

69 échantillons, toutes les 10 s, de 13:19:30 à 13:31:43.


# Géographie : 10 utilisateurs, 180 s, à travers `perf/outils/proxy-latence`

| Liaison simulée | Rapport | Lectures p50 / p95 | Écritures p95 | Erreurs |
|---|---|---|---|---:|
| Locale (référence) | `2026-12-06_145012_vf34-charge-reference` | 27 / 967 ms | 95 ms | 0 |
| 60 ms d'aller-retour | `2026-12-06_145320_vf34-charge-latence-60ms` | 88 / 1 101 ms | 164 ms | 0 |
| 600 ms d'aller-retour, 256 Kio/s | `2026-12-06_145726_vf34-charge-satellite-600ms` | 649 / 1 613 ms | 690 ms | 0 |

Analyse : [rapport ENF-12](../../../docs/performance/rapport-tir-charge-enf12.md) §6.
