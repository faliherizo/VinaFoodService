/**
 * Ressources de veille, retrouvées par leur nom dans la région de relève (infra/terraform/releve.tf les crée). Aucune lecture
 * de l'état de la racine principale ni de la région principale.
 */
locals {
  prefixe        = "vinafood-${var.organisme}-${var.environnement}"
  prefixe_releve = "${local.prefixe}-releve"
  production     = var.environnement == "production"
  port_api       = 8121
  port_web       = 8080
  # Conservation des journaux techniques : 365 jours, comme la racine principale (INF-05, VF-82).
  conservation_journaux_jours = 365
}

data "aws_caller_identity" "courant" {}

data "aws_vpc" "releve" {
  filter {
    name   = "tag:Name"
    values = [local.prefixe_releve]
  }
}

data "aws_subnet" "public" {
  count = var.nombre_zones
  filter {
    name   = "tag:Name"
    values = ["${local.prefixe_releve}-public-${count.index}"]
  }
}

data "aws_subnet" "applicatif" {
  count = var.nombre_zones
  filter {
    name   = "tag:Name"
    values = ["${local.prefixe_releve}-applicatif-${count.index}"]
  }
}

data "aws_route_table" "applicatif" {
  count     = var.nombre_zones
  subnet_id = data.aws_subnet.applicatif[count.index].id
}

data "aws_security_group" "taches" {
  name   = "${local.prefixe_releve}-taches"
  vpc_id = data.aws_vpc.releve.id
}

data "aws_kms_alias" "releve" {
  name = "alias/${local.prefixe_releve}"
}

# Base promue. Son secret de propriétaire est créé à la promotion (plan-de-releve.md, étape « Promouvoir la base ») :
# celui de la région principale est géré par RDS et n'est pas répliqué.
data "aws_db_instance" "releve" {
  db_instance_identifier = local.prefixe_releve
}

data "aws_secretsmanager_secret" "application" {
  for_each = toset(["db-application", "chiffrement", "session-locale", "annuaire-comptes-service"])
  name     = "${local.prefixe}/${each.key}"
}

data "aws_s3_bucket" "documents" {
  bucket = "${local.prefixe_releve}-documents"
}

data "aws_sns_topic" "alertes" {
  name = "${local.prefixe}-alertes-releve"
}
