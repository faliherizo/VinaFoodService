# Infrastructure — VinaFoodService

Terraform AWS, région **ca-central-1** (Montréal) — conception : [06_deploiement.md](../docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/03_architecture/06_deploiement.md),
sécurité : [10_securite.md](../docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/03_architecture/10_securite.md). La variante sur site
(Q-07) réemploie les mêmes images et le même `docker-compose.yml` sans la démonstration.

| Fichier | Ressources |
|---|---|
| `reseau.tf` | VPC, trois étages par zone (public, applicatif, données), NAT par zone, journaux de flux |
| `securite.tf` | Clé KMS de l'organisme (rotation), groupes de sécurité en refus par défaut (flux F1, F2) |
| `base.tf` | PostgreSQL 17 Multi-AZ chiffré, TLS imposé, PITR ; mot de passe du propriétaire géré par RDS |
| `stockage.tf` | Seau des documents (privé, KMS, versionné, TLS seulement) et seau des journaux d'accès |
| `calcul.tf` | ECS Fargate ARM64 : `api` (HTTP 8121 + MLLP 2575) et `web` (nginx, relaie `/api` par Service Connect) |
| `repartiteurs.tf` | ALB HTTPS (TLS 1.2/1.3) + WAF (règles gérées, limite par adresse) ; NLB MLLP/TLS 6661 |
| `sauvegardes.tf` | AWS Backup (quotidienne 35 j, mensuelle 1 an), coffre verrouillé en production |
| `surveillance.tf` | Alarmes base, 5xx, cibles saines → sujet SNS (abonnés hors dépôt) |
| `tests/` | `terraform test` à fournisseurs simulés : invariants de sécurité et de disponibilité |

## Vérifier (CI, job `infra`)

```bash
cd infra/terraform
terraform fmt -check -recursive && terraform init -backend=false && terraform validate && terraform test
```

## Déployer

```bash
terraform init -backend-config="key=vinafood/recette.tfstate"
terraform plan  -var-file=environnements/recette.tfvars -out plan.tfplan
terraform apply plan.tfplan
```

**Première mise en service — rôle applicatif.** L'API se connecte avec `vinafood_application` (non propriétaire, sans
`BYPASSRLS`, pour que la RLS s'applique toujours — ADR 0004). En local, `docker/postgres/initdb/01-roles-applicatifs.sql`
le crée ; sur RDS, une fois, avec le secret du propriétaire et celui de `…/db-application` (jamais affichés) :

```sql
CREATE ROLE vinafood_application LOGIN PASSWORD :'mot_de_passe' NOSUPERUSER NOCREATEDB NOCREATEROLE NOBYPASSRLS;
```

Liquibase applique ensuite le schéma au démarrage de l'API, avec le propriétaire.

Les valeurs `a-remplacer` des `environnements/*.tfvars` (certificat nominatif, images signées, émetteur OIDC de
l'établissement) se fixent à l'adjudication.
