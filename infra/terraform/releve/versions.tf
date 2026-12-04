/**
 * Racine de bascule (VF-33, ADR 0110) : déploie l'application dans la région de relève, sur décision, après la promotion de
 * la réplique (docs/exploitation/plan-de-releve.md).
 *
 * Elle n'appelle jamais la région principale : son état est conservé dans la région de relève, et elle retrouve le réseau,
 * la base promue, la clé, les secrets et le sujet des alertes par leur nom (créés en veille par infra/terraform/releve.tf).
 */
terraform {
  required_version = ">= 1.9"

  required_providers {
    aws = { source = "hashicorp/aws", version = "~> 5.70" }
  }

  # État dans la région de relève : il doit rester lisible quand la région principale ne l'est plus. Le seau est un prérequis
  # créé une fois, comme celui de la région principale (plan-de-releve.md § 6). Clé par défaut : la recette, jamais la production.
  #   terraform init -backend-config="key=vinafood/<environnement>-releve.tfstate"
  backend "s3" {
    bucket       = "vinafood-tfstate-ca-west-1"
    key          = "vinafood/recette-releve.tfstate"
    region       = "ca-west-1"
    encrypt      = true
    use_lockfile = true
  }
}

provider "aws" {
  region = var.region

  default_tags {
    tags = {
      Produit     = "VinaFoodService"
      Organisme   = var.organisme
      Environment = var.environnement
      Residence   = "Canada"
      Role        = "releve"
      GereePar    = "terraform"
    }
  }
}
