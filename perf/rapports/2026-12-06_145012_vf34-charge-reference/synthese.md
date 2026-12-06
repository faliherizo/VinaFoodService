## Synthèse du tir

- Durée : 175 s ; échantillons : 383 ; débit moyen : 2.2 requêtes/s.
- Erreurs : 0 (0.00%)

### Cibles globales d'ENF-12

| Cible ENF-12 | Échantillons | p50 | p95 | p99 | Cible p95 | Statut |
|---|---:|---:|---:|---:|---:|---|
| Lectures (GET) | 307 | 27 ms | 967 ms | 1371 ms | < 300 ms | **Non tenu** |
| Écritures | 76 | 37 ms | 95 ms | 133 ms | < 800 ms | Tenu |

### Par opération (de la plus lente à la plus rapide au p95)

| Opération | Échantillons | Débit (/s) | p50 | p95 | p99 | Max | Erreurs |
|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/v1/pilotage/rapports/couts` | 6 | 0.03 | 1292 ms | 1537 ms | 1537 ms | 1537 ms | 0 |
| `GET /api/v1/pilotage/alertes` | 6 | 0.03 | 1356 ms | 1454 ms | 1454 ms | 1454 ms | 0 |
| `GET /api/v1/pilotage/tableau-de-bord` | 6 | 0.03 | 872 ms | 1136 ms | 1136 ms | 1136 ms | 0 |
| `GET /api/v1/pilotage/anomalies` | 6 | 0.03 | 863 ms | 982 ms | 982 ms | 982 ms | 0 |
| `GET /api/v1/menu/cycles/{id}/controles` | 6 | 0.03 | 220 ms | 304 ms | 304 ms | 304 ms | 0 |
| `GET /api/v1/inventaire/sites/{siteId}/denrees` | 10 | 0.06 | 144 ms | 192 ms | 192 ms | 192 ms | 0 |
| `GET /api/v1/menu/cycles/{id}/cout-previsionnel` | 6 | 0.03 | 145 ms | 180 ms | 180 ms | 180 ms | 0 |
| `GET /api/v1/finance/budgets/previsionnel` | 6 | 0.03 | 126 ms | 142 ms | 142 ms | 142 ms | 0 |
| `POST /api/v1/tarification/listes-prix` | 8 | 0.05 | 87 ms | 133 ms | 133 ms | 133 ms | 0 |
| `GET /api/v1/couts/recettes` | 7 | 0.04 | 67 ms | 81 ms | 81 ms | 81 ms | 0 |
| `POST /api/v1/production/pertes` | 10 | 0.06 | 60 ms | 78 ms | 78 ms | 78 ms | 0 |
| `POST /api/v1/inventaire/sites/{siteId}/ajustements` | 18 | 0.10 | 57 ms | 76 ms | 76 ms | 76 ms | 0 |
| `GET /api/v1/inventaire/sites/{siteId}` | 19 | 0.11 | 46 ms | 62 ms | 62 ms | 62 ms | 0 |
| `GET /api/v1/tarification/contrats` | 12 | 0.07 | 27 ms | 58 ms | 58 ms | 58 ms | 0 |
| `GET /api/v1/inventaire/sites/{siteId}/lots` | 9 | 0.05 | 44 ms | 57 ms | 57 ms | 57 ms | 0 |
| `GET /api/v1/finance/budgets/consommation` | 5 | 0.03 | 43 ms | 56 ms | 56 ms | 56 ms | 0 |
| `GET /api/v1/production/journee` | 12 | 0.07 | 21 ms | 49 ms | 49 ms | 49 ms | 0 |
| `GET /api/v1/recette/recettes` | 8 | 0.05 | 35 ms | 42 ms | 42 ms | 42 ms | 0 |
| `GET /api/v1/synchronisation/sites/{siteId}/paquet` | 9 | 0.05 | 29 ms | 42 ms | 42 ms | 42 ms | 0 |
| `PUT /api/v1/production/productions` | 10 | 0.06 | 32 ms | 41 ms | 41 ms | 41 ms | 0 |
| `GET /api/v1/production/references` | 11 | 0.06 | 33 ms | 39 ms | 39 ms | 39 ms | 0 |
| `POST /api/v1/synchronisation/lots` | 9 | 0.05 | 24 ms | 39 ms | 39 ms | 39 ms | 0 |
| `GET /api/v1/traiteur/references` | 9 | 0.05 | 25 ms | 37 ms | 37 ms | 37 ms | 0 |
| `POST /api/v1/traiteur/demandes` | 9 | 0.05 | 29 ms | 37 ms | 37 ms | 37 ms | 0 |
| `POST /api/v1/menu/cycles` | 6 | 0.03 | 27 ms | 37 ms | 37 ms | 37 ms | 0 |
| `GET /api/v1/traiteur/mes-demandes` | 10 | 0.06 | 19 ms | 36 ms | 36 ms | 36 ms | 0 |
| `GET /api/v1/audit/saisies` | 6 | 0.03 | 24 ms | 36 ms | 36 ms | 36 ms | 0 |
| `GET /api/v1/recette/recettes/{id}` | 7 | 0.04 | 25 ms | 35 ms | 35 ms | 35 ms | 0 |
| `GET /api/v1/recette/recettes/{id}/versions/{numero}` | 7 | 0.04 | 28 ms | 35 ms | 35 ms | 35 ms | 0 |
| `GET /api/v1/production/pertes` | 10 | 0.06 | 22 ms | 35 ms | 35 ms | 35 ms | 0 |
| `POST /api/v1/referentiels/catalogues/{id}/valeurs` | 6 | 0.03 | 29 ms | 35 ms | 35 ms | 35 ms | 0 |
| `GET /api/v1/tarification/quarantaine` | 9 | 0.05 | 22 ms | 34 ms | 34 ms | 34 ms | 0 |
| `GET /api/v1/prevision/previsions` | 6 | 0.03 | 29 ms | 34 ms | 34 ms | 34 ms | 0 |
| `GET /api/v1/menu/cycles/{id}/calendrier` | 7 | 0.04 | 19 ms | 32 ms | 32 ms | 32 ms | 0 |
| `GET /api/v1/tarification/listes-prix` | 21 | 0.12 | 24 ms | 30 ms | 40 ms | 40 ms | 0 |
| `GET /api/v1/traiteur/demandes/{id}` | 9 | 0.05 | 21 ms | 30 ms | 30 ms | 30 ms | 0 |
| `GET /api/v1/tarification/references` | 20 | 0.11 | 21 ms | 29 ms | 31 ms | 31 ms | 0 |
| `GET /api/v1/finance/controle-prix` | 5 | 0.03 | 20 ms | 29 ms | 29 ms | 29 ms | 0 |
| `GET /api/v1/pilotage/alertes/parametres` | 6 | 0.03 | 19 ms | 28 ms | 28 ms | 28 ms | 0 |
| `GET /api/v1/acces/roles` | 6 | 0.03 | 19 ms | 27 ms | 27 ms | 27 ms | 0 |
| `GET /api/v1/menu/cycles` | 7 | 0.04 | 21 ms | 26 ms | 26 ms | 26 ms | 0 |
| `GET /api/v1/approvisionnement/receptions` | 9 | 0.05 | 21 ms | 25 ms | 25 ms | 25 ms | 0 |
| `GET /api/v1/acces/utilisateurs` | 6 | 0.03 | 18 ms | 22 ms | 22 ms | 22 ms | 0 |
| `GET /api/v1/synchronisation/sites` | 3 | 0.02 | 17 ms | 18 ms | 18 ms | 18 ms | 0 |

