## Synthèse du tir

- Durée : 177 s ; échantillons : 376 ; débit moyen : 2.1 requêtes/s.
- Erreurs : 0 (0.00%)

### Cibles globales d'ENF-12

| Cible ENF-12 | Échantillons | p50 | p95 | p99 | Cible p95 | Statut |
|---|---:|---:|---:|---:|---:|---|
| Lectures (GET) | 301 | 88 ms | 1101 ms | 1615 ms | < 300 ms | **Non tenu** |
| Écritures | 75 | 108 ms | 164 ms | 215 ms | < 800 ms | Tenu |

### Par opération (de la plus lente à la plus rapide au p95)

| Opération | Échantillons | Débit (/s) | p50 | p95 | p99 | Max | Erreurs |
|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/v1/pilotage/alertes` | 5 | 0.03 | 1618 ms | 1627 ms | 1627 ms | 1627 ms | 0 |
| `GET /api/v1/pilotage/rapports/couts` | 5 | 0.03 | 1428 ms | 1594 ms | 1594 ms | 1594 ms | 0 |
| `GET /api/v1/pilotage/anomalies` | 6 | 0.03 | 1082 ms | 1224 ms | 1224 ms | 1224 ms | 0 |
| `GET /api/v1/pilotage/tableau-de-bord` | 6 | 0.03 | 973 ms | 1176 ms | 1176 ms | 1176 ms | 0 |
| `GET /api/v1/menu/cycles/{id}/controles` | 6 | 0.03 | 266 ms | 306 ms | 306 ms | 306 ms | 0 |
| `GET /api/v1/finance/budgets/previsionnel` | 5 | 0.03 | 172 ms | 234 ms | 234 ms | 234 ms | 0 |
| `GET /api/v1/inventaire/sites/{siteId}/denrees` | 9 | 0.05 | 197 ms | 230 ms | 230 ms | 230 ms | 0 |
| `POST /api/v1/tarification/listes-prix` | 9 | 0.05 | 150 ms | 215 ms | 215 ms | 215 ms | 0 |
| `GET /api/v1/menu/cycles/{id}/cout-previsionnel` | 6 | 0.03 | 198 ms | 209 ms | 209 ms | 209 ms | 0 |
| `POST /api/v1/inventaire/sites/{siteId}/ajustements` | 18 | 0.10 | 125 ms | 158 ms | 158 ms | 158 ms | 0 |
| `GET /api/v1/pilotage/alertes/parametres` | 5 | 0.03 | 84 ms | 152 ms | 152 ms | 152 ms | 0 |
| `PUT /api/v1/production/productions` | 11 | 0.06 | 96 ms | 142 ms | 142 ms | 142 ms | 0 |
| `GET /api/v1/couts/recettes` | 7 | 0.04 | 129 ms | 137 ms | 137 ms | 137 ms | 0 |
| `GET /api/v1/production/pertes` | 10 | 0.06 | 81 ms | 137 ms | 137 ms | 137 ms | 0 |
| `POST /api/v1/menu/cycles` | 6 | 0.03 | 83 ms | 133 ms | 133 ms | 133 ms | 0 |
| `GET /api/v1/traiteur/demandes/{id}` | 8 | 0.05 | 80 ms | 132 ms | 132 ms | 132 ms | 0 |
| `GET /api/v1/inventaire/sites/{siteId}` | 18 | 0.10 | 110 ms | 129 ms | 129 ms | 129 ms | 0 |
| `POST /api/v1/production/pertes` | 9 | 0.05 | 118 ms | 128 ms | 128 ms | 128 ms | 0 |
| `GET /api/v1/inventaire/sites/{siteId}/lots` | 9 | 0.05 | 114 ms | 126 ms | 126 ms | 126 ms | 0 |
| `GET /api/v1/recette/recettes` | 8 | 0.05 | 99 ms | 125 ms | 125 ms | 125 ms | 0 |
| `GET /api/v1/acces/roles` | 6 | 0.03 | 83 ms | 123 ms | 123 ms | 123 ms | 0 |
| `GET /api/v1/audit/saisies` | 6 | 0.03 | 88 ms | 120 ms | 120 ms | 120 ms | 0 |
| `POST /api/v1/traiteur/demandes` | 8 | 0.05 | 91 ms | 107 ms | 107 ms | 107 ms | 0 |
| `GET /api/v1/production/references` | 11 | 0.06 | 93 ms | 105 ms | 105 ms | 105 ms | 0 |
| `GET /api/v1/finance/budgets/consommation` | 5 | 0.03 | 96 ms | 104 ms | 104 ms | 104 ms | 0 |
| `GET /api/v1/prevision/previsions` | 6 | 0.03 | 90 ms | 104 ms | 104 ms | 104 ms | 0 |
| `GET /api/v1/menu/cycles/{id}/calendrier` | 6 | 0.03 | 80 ms | 97 ms | 97 ms | 97 ms | 0 |
| `GET /api/v1/production/journee` | 12 | 0.07 | 88 ms | 96 ms | 96 ms | 96 ms | 0 |
| `GET /api/v1/tarification/contrats` | 12 | 0.07 | 82 ms | 94 ms | 94 ms | 94 ms | 0 |
| `GET /api/v1/tarification/references` | 21 | 0.12 | 82 ms | 94 ms | 94 ms | 94 ms | 0 |
| `GET /api/v1/traiteur/mes-demandes` | 9 | 0.05 | 83 ms | 93 ms | 93 ms | 93 ms | 0 |
| `GET /api/v1/tarification/listes-prix` | 22 | 0.12 | 85 ms | 93 ms | 142 ms | 142 ms | 0 |
| `GET /api/v1/recette/recettes/{id}/versions/{numero}` | 7 | 0.04 | 84 ms | 93 ms | 93 ms | 93 ms | 0 |
| `GET /api/v1/recette/recettes/{id}` | 8 | 0.05 | 83 ms | 92 ms | 92 ms | 92 ms | 0 |
| `GET /api/v1/synchronisation/sites/{siteId}/paquet` | 9 | 0.05 | 88 ms | 91 ms | 91 ms | 91 ms | 0 |
| `GET /api/v1/traiteur/references` | 9 | 0.05 | 81 ms | 90 ms | 90 ms | 90 ms | 0 |
| `GET /api/v1/menu/cycles` | 6 | 0.03 | 79 ms | 90 ms | 90 ms | 90 ms | 0 |
| `POST /api/v1/referentiels/catalogues/{id}/valeurs` | 5 | 0.03 | 86 ms | 90 ms | 90 ms | 90 ms | 0 |
| `POST /api/v1/synchronisation/lots` | 9 | 0.05 | 85 ms | 90 ms | 90 ms | 90 ms | 0 |
| `GET /api/v1/tarification/quarantaine` | 10 | 0.06 | 78 ms | 89 ms | 89 ms | 89 ms | 0 |
| `GET /api/v1/acces/utilisateurs` | 6 | 0.03 | 81 ms | 88 ms | 88 ms | 88 ms | 0 |
| `GET /api/v1/synchronisation/sites` | 3 | 0.02 | 79 ms | 86 ms | 86 ms | 86 ms | 0 |
| `GET /api/v1/finance/controle-prix` | 5 | 0.03 | 83 ms | 86 ms | 86 ms | 86 ms | 0 |
| `GET /api/v1/approvisionnement/receptions` | 9 | 0.05 | 80 ms | 84 ms | 84 ms | 84 ms | 0 |

