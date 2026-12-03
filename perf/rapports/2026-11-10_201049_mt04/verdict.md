# Verdict SLO

| Opération | Classe | Échantillons | p95 | p99 | SLO p95 | 5xx | Statut |
|---|---|---:|---:|---:|---:|---:|---|
| `GET /api/v1/installations/parametres` | L2 | 5474 | 76 ms | 97 ms | 300 ms | 0.00% | Tenu |
| `GET /api/v1/installations/types` | L2 | 5112 | 58 ms | 80 ms | 300 ms | 0.00% | Tenu |
| `GET /api/v1/referentiels/catalogues` | L2 | 5118 | 37 ms | 54 ms | 300 ms | 0.00% | Tenu |
| `GET /api/v1/referentiels/catalogues/{id}/correspondances` | L2 | 5117 | 157 ms | 234 ms | 300 ms | 0.00% | Tenu |
| `GET /api/v1/referentiels/catalogues/{id}/valeurs` | L2 | 5118 | 63 ms | 83 ms | 300 ms | 0.00% | Tenu |
| `GET /api/v1/referentiels/resolutions` | L1 | 57714 | 37 ms | 54 ms | 150 ms | 0.00% | Tenu |
| `POST /api/v1/installations/parametres` | E1 | 363 | 81 ms | 101 ms | 500 ms | 0.00% | Tenu |
| `POST /api/v1/referentiels/catalogues` | E1 | 363 | 40 ms | 72 ms | 500 ms | 0.00% | Tenu |
| `POST /api/v1/referentiels/catalogues/{id}/correspondances` | E1 | 363 | 85 ms | 120 ms | 500 ms | 0.00% | Tenu |
| `POST /api/v1/referentiels/catalogues/{id}/correspondances/{correspondanceId}/remplacement` | E1 | 363 | 85 ms | 105 ms | 500 ms | 0.00% | Tenu |
| `POST /api/v1/referentiels/catalogues/{id}/valeurs` | E1 | 363 | 66 ms | 89 ms | 500 ms | 0.00% | Tenu |
| `POST /api/v1/referentiels/catalogues/{id}/valeurs/{valeurId}/retrait` | E1 | 362 | 65 ms | 98 ms | 500 ms | 0.00% | Tenu |
| `PUT /api/v1/referentiels/catalogues/{id}/valeurs/{valeurId}` | E1 | 363 | 63 ms | 87 ms | 500 ms | 0.00% | Tenu |

Opérations engagées non exercées par ce tir : `GET /api/v1/installations`, `GET /api/v1/installations/{id}/unites`, `GET /api/v1/patients/{id}`, `GET /api/v1/referentiels/types-identifiant`, `POST /api/v1/installations`, `POST /api/v1/installations/{id}/fermeture`, `POST /api/v1/installations/{id}/unites`, `POST /api/v1/patients`, `POST /api/v1/patients/recherches`, `POST /api/v1/patients/{id}/identifiants/{identifiantId}/demasquage`, `POST /api/v1/referentiels/types-identifiant`, `POST /api/v1/referentiels/types-identifiant/{id}/activation`, `POST /api/v1/referentiels/types-identifiant/{id}/desactivation`

**Verdict : SLO TENUS**
