# Verdict SLO

| Opération | Classe | Échantillons | p95 | p99 | SLO p95 | 5xx | Statut |
|---|---|---:|---:|---:|---:|---:|---|
| `GET /api/v1/installations` | L2 | 24823 | 41 ms | 91 ms | 300 ms | 0.00% | Tenu |
| `GET /api/v1/installations/{id}/unites` | L2 | 24820 | 68 ms | 129 ms | 300 ms | 0.00% | Tenu |
| `POST /api/v1/installations` | E1 | 1447 | 45 ms | 91 ms | 500 ms | 0.00% | Tenu |
| `POST /api/v1/installations/{id}/fermeture` | E1 | 1446 | 71 ms | 150 ms | 500 ms | 0.00% | Tenu |
| `POST /api/v1/installations/{id}/unites` | E1 | 1446 | 76 ms | 136 ms | 500 ms | 0.00% | Tenu |

Opérations engagées non exercées par ce tir : `GET /api/v1/patients/{id}`, `GET /api/v1/referentiels/types-identifiant`, `POST /api/v1/patients`, `POST /api/v1/patients/recherches`, `POST /api/v1/patients/{id}/identifiants/{identifiantId}/demasquage`, `POST /api/v1/referentiels/types-identifiant`, `POST /api/v1/referentiels/types-identifiant/{id}/activation`, `POST /api/v1/referentiels/types-identifiant/{id}/desactivation`

**Verdict : SLO TENUS**
