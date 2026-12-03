/**
 * Infrastructure AWS de VinaFoodService — AO SQCN-SRI-2026-5126-01 (Santé Québec, CISSS de la Côte-Nord).
 *
 * Région ca-central-1 (Montréal) : hébergement au Canada, de préférence au Québec (DV-4.2) ; trois zones de
 * disponibilité dans la province. Conception : docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/03_architecture/06_deploiement.md.
 */
terraform {
  required_version = ">= 1.9"

  required_providers {
    aws    = { source = "hashicorp/aws", version = "~> 5.70" }
    random = { source = "hashicorp/random", version = "~> 3.6" }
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
