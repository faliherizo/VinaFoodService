# Verdict SLO

| Opération | Classe | Échantillons | p95 | p99 | SLO p95 | 5xx | Statut |
|---|---|---:|---:|---:|---:|---:|---|
| `GET /api/v1/installations/parametres` | L2 | 1062 | 26 ms | 40 ms | 300 ms | 0.00% | Tenu |
| `GET /api/v1/installations/types` | L2 | 571 | 17 ms | 31 ms | 300 ms | 0.00% | Tenu |
| `GET /api/v1/referentiels/catalogues` | L2 | 572 | 14 ms | 22 ms | 300 ms | 0.00% | Tenu |
| `GET /api/v1/referentiels/catalogues/{id}/correspondances` | L2 | 572 | 94 ms | 150 ms | 300 ms | 0.00% | Tenu |
| `GET /api/v1/referentiels/catalogues/{id}/valeurs` | L2 | 572 | 21 ms | 32 ms | 300 ms | 0.00% | Tenu |
| `GET /api/v1/referentiels/resolutions` | L1 | 8318 | 11 ms | 18 ms | 150 ms | 0.00% | Tenu |
| `POST /api/v1/installations/parametres` | E1 | 491 | 24 ms | 43 ms | 500 ms | 0.00% | Tenu |
| `POST /api/v1/referentiels/catalogues` | E1 | 490 | 14 ms | 20 ms | 500 ms | 0.00% | Tenu |
| `POST /api/v1/referentiels/catalogues/{id}/correspondances` | E1 | 490 | 27 ms | 39 ms | 500 ms | 0.00% | Tenu |
| `POST /api/v1/referentiels/catalogues/{id}/correspondances/{correspondanceId}/remplacement` | E1 | 490 | 29 ms | 45 ms | 500 ms | 0.00% | Tenu |
| `POST /api/v1/referentiels/catalogues/{id}/valeurs` | E1 | 490 | 20 ms | 28 ms | 500 ms | 0.00% | Tenu |
| `POST /api/v1/referentiels/catalogues/{id}/valeurs/{valeurId}/retrait` | E1 | 490 | 19 ms | 33 ms | 500 ms | 0.00% | Tenu |
| `PUT /api/v1/referentiels/catalogues/{id}/valeurs/{valeurId}` | E1 | 490 | 21 ms | 33 ms | 500 ms | 0.00% | Tenu |

Opérations engagées non exercées par ce tir : `GET /api/v1/installations`, `GET /api/v1/installations/{id}/unites`, `GET /api/v1/patients/{id}`, `GET /api/v1/referentiels/types-identifiant`, `POST /api/v1/installations`, `POST /api/v1/installations/{id}/fermeture`, `POST /api/v1/installations/{id}/unites`, `POST /api/v1/patients`, `POST /api/v1/patients/recherches`, `POST /api/v1/patients/{id}/identifiants/{identifiantId}/demasquage`, `POST /api/v1/referentiels/types-identifiant`, `POST /api/v1/referentiels/types-identifiant/{id}/activation`, `POST /api/v1/referentiels/types-identifiant/{id}/desactivation`

**Verdict : SLO TENUS**
