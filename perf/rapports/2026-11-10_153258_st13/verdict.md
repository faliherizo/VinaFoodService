# Verdict SLO

| Opération | Classe | Échantillons | p95 | p99 | SLO p95 | 5xx | Statut |
|---|---|---:|---:|---:|---:|---:|---|
| `GET /api/v1/patients/{id}` | L1 | 74 | 362 ms | 1100 ms | 150 ms | 0.00% | **ÉCHEC : p95 > 150 ms, p99 > 400 ms** |
| `GET /api/v1/referentiels/types-identifiant` | L2 | 65 | 499 ms | 976 ms | 300 ms | 0.00% | **ÉCHEC : p95 > 300 ms, p99 > 800 ms** |
| `POST /api/v1/patients` | E1 | 75 | 1102 ms | 1700 ms | 500 ms | 0.00% | **ÉCHEC : p95 > 500 ms, p99 > 1000 ms** |
| `POST /api/v1/patients/recherches` | L2 | 143 | 22022 ms | 23086 ms | 300 ms | 0.00% | **ÉCHEC : p95 > 300 ms, p99 > 800 ms** |
| `POST /api/v1/patients/{id}/identifiants/{identifiantId}/demasquage` | L1 | 66 | 1003 ms | 1488 ms | 150 ms | 0.00% | **ÉCHEC : p95 > 150 ms, p99 > 400 ms** |
| `POST /api/v1/referentiels/types-identifiant` | E1 | 110 | 692 ms | 3139 ms | 500 ms | 0.00% | **ÉCHEC : p95 > 500 ms, p99 > 1000 ms** |
| `POST /api/v1/referentiels/types-identifiant/{id}/activation` | E1 | 110 | 1160 ms | 6589 ms | 500 ms | 0.00% | **ÉCHEC : p95 > 500 ms, p99 > 1000 ms** |
| `POST /api/v1/referentiels/types-identifiant/{id}/desactivation` | E1 | 110 | 1025 ms | 6820 ms | 500 ms | 0.00% | **ÉCHEC : p95 > 500 ms, p99 > 1000 ms** |

Opérations engagées non exercées par ce tir : aucune

**Verdict : ÉCHEC**
