# Verdict SLO

| Opération | Classe | Échantillons | p95 | p99 | SLO p95 | 5xx | Statut |
|---|---|---:|---:|---:|---:|---:|---|
| `GET /api/v1/patients/{id}` | L1 | 742 | 552 ms | 799 ms | 150 ms | 0.00% | **ÉCHEC : p95 > 150 ms, p99 > 400 ms** |
| `GET /api/v1/referentiels/types-identifiant` | L2 | 735 | 515 ms | 795 ms | 300 ms | 0.00% | **ÉCHEC : p95 > 300 ms** |
| `POST /api/v1/patients` | E1 | 745 | 1387 ms | 2070 ms | 500 ms | 0.00% | **ÉCHEC : p95 > 500 ms, p99 > 1000 ms** |
| `POST /api/v1/patients/recherches` | L2 | 1481 | 642 ms | 1432 ms | 300 ms | 0.00% | **ÉCHEC : p95 > 300 ms, p99 > 800 ms** |
| `POST /api/v1/patients/{id}/identifiants/{identifiantId}/demasquage` | L1 | 737 | 982 ms | 1452 ms | 150 ms | 0.00% | **ÉCHEC : p95 > 150 ms, p99 > 400 ms** |
| `POST /api/v1/referentiels/types-identifiant` | E1 | 143 | 950 ms | 1784 ms | 500 ms | 0.00% | **ÉCHEC : p95 > 500 ms, p99 > 1000 ms** |
| `POST /api/v1/referentiels/types-identifiant/{id}/activation` | E1 | 142 | 910 ms | 1481 ms | 500 ms | 0.00% | **ÉCHEC : p95 > 500 ms, p99 > 1000 ms** |
| `POST /api/v1/referentiels/types-identifiant/{id}/desactivation` | E1 | 142 | 960 ms | 1555 ms | 500 ms | 0.00% | **ÉCHEC : p95 > 500 ms, p99 > 1000 ms** |

Opérations engagées non exercées par ce tir : aucune

**Verdict : ÉCHEC**
