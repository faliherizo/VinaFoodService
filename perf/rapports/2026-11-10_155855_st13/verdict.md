# Verdict SLO

| Opération | Classe | Échantillons | p95 | p99 | SLO p95 | 5xx | Statut |
|---|---|---:|---:|---:|---:|---:|---|
| `GET /api/v1/patients/{id}` | L1 | 102 | 146 ms | 222 ms | 150 ms | 0.00% | Tenu |
| `GET /api/v1/referentiels/types-identifiant` | L2 | 102 | 180 ms | 355 ms | 300 ms | 0.00% | Tenu |
| `POST /api/v1/patients` | E1 | 102 | 266 ms | 484 ms | 500 ms | 0.00% | Tenu |
| `POST /api/v1/patients/recherches` | L2 | 204 | 172 ms | 320 ms | 300 ms | 0.00% | Tenu |
| `POST /api/v1/patients/{id}/identifiants/{identifiantId}/demasquage` | L1 | 102 | 265 ms | 361 ms | 150 ms | 0.00% | **ÉCHEC : p95 > 150 ms** |
| `POST /api/v1/referentiels/types-identifiant` | E1 | 282 | 186 ms | 362 ms | 500 ms | 0.00% | Tenu |
| `POST /api/v1/referentiels/types-identifiant/{id}/activation` | E1 | 282 | 241 ms | 326 ms | 500 ms | 0.00% | Tenu |
| `POST /api/v1/referentiels/types-identifiant/{id}/desactivation` | E1 | 282 | 210 ms | 388 ms | 500 ms | 0.00% | Tenu |

Opérations engagées non exercées par ce tir : aucune

**Verdict : ÉCHEC**
