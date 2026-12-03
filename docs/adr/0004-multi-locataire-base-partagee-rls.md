# ADR 0004 — Multi-tenant : base partagée, schéma par module, RLS forcée

- **Statut :** Accepté · **Date :** 2026-11-09

## Contexte
La plateforme est un produit SaaS servant plusieurs organisations de santé (décision éditeur ; l'appel d'offres ne l'exige pas).
Le Contrat impose pour chaque client : renseignements de santé protégés, **export complet**, **destruction
irréversible**, droit de **vérification**. Règles fonctionnelles : [architecture de la solution](../SQCN-SRI-2026-5126-01_Dossier_Analyse/03_architecture/01_architecture_solution.md) et [référentiels dynamiques](../SQCN-SRI-2026-5126-01_Dossier_Analyse/03_architecture/08_referentiels_dynamiques.md).

## Options
| Option | Isolation | Exploitation | Export / destruction | Retenue |
|---|---|---|---|---|
| Base par tenant | Physique, forte | Migrations × N, coût élevé, pool de connexions × N | Triviales | Non (réservée à un client qui l'exigerait contractuellement) |
| Schéma par tenant | Logique forte | Migrations × N, catalogue PostgreSQL qui grossit | Simples | Non |
| **Base partagée + `locataire_id` + RLS forcée** | Logique, double rideau (application + base) | Une migration, un pool | Par requêtes filtrées + effacement cryptographique des sauvegardes | **Oui** |

## Décision
- Chaque table métier : `locataire_id NOT NULL`, clé primaire `(locataire_id, id)`, unicités et index commençant par `locataire_id`,
  **RLS activée et forcée**, politique `isolation_locataire` sur `current_setting('app.locataire_id')`.
- Chaque transaction applicative pose `set_config('app.locataire_id', …, true)` (portée transaction) via `PorteeLocataire`.
- Connexion applicative avec un rôle **non propriétaire**, sans `BYPASSRLS` ; Liquibase avec le rôle propriétaire.
- Le tenant provient **du jeton** (revendication `locataire`) ; un en-tête n'en est jamais la preuve ; ressource d'un autre tenant → 404.
- Clés de chiffrement des champs sensibles **propres à chaque tenant** (ADR 0006). Squelette : dérivées d'une clé maîtresse commune ;
  l'effacement cryptographique d'un seul tenant (sauvegardes comprises) exigera une clé maîtresse dédiée par tenant dans le coffre.
- Une base dédiée reste possible sans changer le code (même schéma, un seul tenant) si un client l'exige.

## Conséquences
- (+) Une seule version, une seule migration ; isolation prouvée par des tests (inspection du catalogue, suites d'isolation).
- (−) Un oubli de `PorteeLocataire` échoue **fermé** (aucune ligne visible) — c'est voulu, et détecté par les tests d'intégration.
- (−) Voisin bruyant : quotas et mesures par tenant (SLI) nécessaires.
