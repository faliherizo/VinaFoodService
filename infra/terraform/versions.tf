/**
 * Infrastructure AWS de VinaFoodService (SaaS multi-tenant, ca-central-1).
 *
 * Région ca-central-1 (Montréal) : hébergement au Canada, de préférence au Québec (DV-4.2) ; trois zones de
 * disponibilité dans la province. Conception : docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/03_architecture/06_deploiement.md.
 */
terraform {
  required_version = ">= 1.9"

  required_providers {
    aws     = { source = "hashicorp/aws", version = "~> 5.70" }
    random  = { source = "hashicorp/random", version = "~> 3.6" }
    archive = { source = "hashicorp/archive", version = "~> 2.4" }
  }

  # État chiffré au Québec. Clé par environnement à l'initialisation :
  #   terraform init -backend-config="key=vinafood/<environnement>.tfstate"
  backend "s3" {
    bucket       = "vinafood-tfstate-ca-central-1"
    key          = "vinafood/recette.tfstate"
    region       = "ca-central-1"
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
      AppelOffres = "SQCN-SRI-2026-5126-01"
      Environment = var.environnement
      Residence   = "Quebec"
      GereePar    = "terraform"
    }
  }
}

# Région de relève (VF-33, ADR 0110) : réplique de la base, copies des sauvegardes et des documents, sonde de disponibilité.
provider "aws" {
  alias  = "releve"
  region = var.region_releve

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
