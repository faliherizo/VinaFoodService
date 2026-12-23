data "aws_availability_zones" "disponibles" {
  state = "available"
}

data "aws_availability_zones" "releve" {
  provider = aws.releve
  state    = "available"
}

locals {
  prefixe    = "vinafood-${var.organisme}-${var.environnement}"
  zones      = slice(data.aws_availability_zones.disponibles.names, 0, var.nombre_zones)
  production = var.environnement == "production"
  port_api   = 8121
  port_web   = 8080
  # Relève (VF-33, ADR 0110). Les noms des ressources de relève sont fixes : la racine de bascule (infra/terraform/releve) les
  # retrouve par leur nom, sans lire l'état ni appeler la région principale.
  releve_active     = var.releve_inter_regions
  prefixe_releve    = "${local.prefixe}-releve"
  zones_releve      = slice(data.aws_availability_zones.releve.names, 0, var.nombre_zones)
  emetteurs_alertes = ["cloudwatch.amazonaws.com", "backup.amazonaws.com", "events.rds.amazonaws.com"]
  # Conservation des journaux techniques (application, flux réseau, accès) : 365 jours (INF-05, lieux des données).
  conservation_journaux_jours = 365
}
