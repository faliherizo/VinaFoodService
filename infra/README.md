# Infrastructure — VinaFoodService

Terraform AWS, région **ca-central-1** (Montréal) — conception : [06_deploiement.md](../docs/dossier-analyse/03_architecture/06_deploiement.md),
sécurité : [10_securite.md](../docs/dossier-analyse/03_architecture/10_securite.md). La variante sur site
(Q-07) réemploie les mêmes images et le même `docker-compose.yml` sans la démonstration.

| Fichier | Ressources |
|---|---|
| `reseau.tf` | VPC, trois étages par zone (public, applicatif, données), NAT par zone, journaux de flux |
| `securite.tf` | Clé KMS de l'organisme (rotation), groupes de sécurité en refus par défaut (flux F1, F2) |
| `base.tf` | PostgreSQL 17 Multi-AZ chiffré, TLS imposé, PITR ; mot de passe du propriétaire géré par RDS |
| `stockage.tf` | Seau des documents (privé, KMS, versionné, TLS seulement) et seau des journaux d'accès (ALB et accès aux documents ; SSE-S3, politique de livraison, conservation 365 jours, VF-82) |
| `calcul.tf` | ECS Fargate ARM64 : `api` (HTTP 8121) et `web` (nginx, relaie `/api` par Service Connect) |
| `repartiteurs.tf` | ALB HTTPS (TLS 1.2/1.3) + WAF (règles gérées, limite par adresse) ; seul point d'entrée (récepteur MLLP hérité retiré, ADR 0164) |
| `secrets_echanges.tf` | Secrets des connecteurs (VF-61, [ADR 0188](../docs/adr/0188-secrets-des-connecteurs-lus-a-chaud-au-coffre.md)) : clé KMS propre (rotation), lecture par la tâche de l'API limitée à `…/echanges/*` ; secrets déposés par l'exploitation ([procédure](../docs/exploitation/rotation-des-secrets-des-connecteurs.md)) |
| `sauvegardes.tf` | AWS Backup (quotidienne 35 j, mensuelle 1 an), coffre verrouillé en production ; copie de chaque sauvegarde vers la relève ; avis d'échec |
| `releve.tf` | Relève en veille réduite dans `ca-west-1` ([ADR 0110](../docs/adr/0110-releve-inter-regions-en-veille-reduite-et-bascule-decidee.md)) : clé KMS, VPC sans NAT, réplique de lecture chiffrée, seau des documents répliqué (RTC 15 min), coffre de sauvegarde |
| `surveillance.tf` | Tableau d'exploitation ; alarmes SLO (budget d'erreurs), sonde synthétique depuis la relève, latence, saturation de l'API et de la base, retard de la réplique ; sujets SNS des deux régions, destinataires en variable sensible ([catalogue](../docs/exploitation/catalogue-alertes.md)) |
| `modules/configuration_api/` | Variables et secrets de l'API, partagés avec la racine de bascule |
| `sonde/` | Script de la sonde de disponibilité (CloudWatch Synthetics) |
| `releve/` | **Racine de bascule** : NAT, ECS, ALB, WAF et alarmes dans `ca-west-1`, état dans `ca-west-1`, sans appel à la région principale ([plan de relève](../docs/exploitation/plan-de-releve.md)) |
| `tests/`, `releve/tests/` | `terraform test` à fournisseurs simulés : invariants de sécurité, de disponibilité et de relève |

## Vérifier (CI, job `infra`)

```bash
cd infra/terraform
terraform fmt -check -recursive && terraform init -backend=false && terraform validate && terraform test
cd releve && terraform init -backend=false && terraform validate && terraform test
```

## Relève et alertes

- La production exige `releve_inter_regions = true` : Terraform refuse sinon.
- Les destinataires des alertes (`destinataires_alertes` : courriel, SMS, HTTPS vers la billetterie) ne sont jamais versionnés.
  Ils se fixent par `TF_VAR_destinataires_alertes` ou par un fichier `*.auto.tfvars` non versionné.
- La bascule suit [plan-de-releve.md](../docs/exploitation/plan-de-releve.md) ; elle est exercée chaque année
  ([exercice-de-releve.md](../docs/exploitation/exercice-de-releve.md)).

## Déployer

Les images se désignent **par empreinte** (`image_api`, `image_web` : `…@sha256:<64 hexadécimaux>`, refus de Terraform sinon) : celles
du résumé du passage « Publication » du flux DevSecOps ([ADR 0200](../docs/adr/0200-images-publiees-signees-sans-cle-et-verifiees-par-empreinte.md)).
Avant tout plan, vérifier leur signature et leurs attestations (cosign v2 et `gh` requis), et que le flux `CI` du même commit est vert :

```bash
python3 scripts/verifier_images.py --depot <propriétaire>/<dépôt> infra/terraform/environnements/recette.tfvars   # depuis la racine du dépôt
```

Tout code non nul arrête le déploiement (1 : vérification refusée ; 2 : image par étiquette, outil ou fichier introuvable). Puis :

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

Les valeurs `a-remplacer` des `environnements/*.tfvars` (certificat nominatif, empreintes des images signées, émetteur OIDC de
l'établissement) se fixent à l'adjudication.
