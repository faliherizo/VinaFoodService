/**
 * Sortie des tâches : une NAT par zone, ajoutée à la bascule seulement (la veille n'en a pas). Groupes de sécurité en refus par
 * défaut, mêmes flux qu'en production (06_deploiement.md § 3).
 */
resource "aws_eip" "nat" {
  count  = var.nombre_zones
  domain = "vpc"
}

resource "aws_nat_gateway" "zone" {
  count         = var.nombre_zones
  allocation_id = aws_eip.nat[count.index].id
  subnet_id     = data.aws_subnet.public[count.index].id
}

resource "aws_route" "sortie" {
  count                  = var.nombre_zones
  route_table_id         = data.aws_route_table.applicatif[count.index].id
  destination_cidr_block = "0.0.0.0/0"
  nat_gateway_id         = aws_nat_gateway.zone[count.index].id
}

resource "aws_security_group" "alb" {
  name        = "${local.prefixe_releve}-alb"
  description = "Repartiteur HTTPS de releve : 443 depuis les postes (F1)"
  vpc_id      = data.aws_vpc.releve.id
}

#trivy:ignore:AVD-AWS-0107 — application web servie aux postes par Internet (F1) : 443 public, derrière le WAF.
resource "aws_vpc_security_group_ingress_rule" "alb_https" {
  security_group_id = aws_security_group.alb.id
  description       = "HTTPS des postes"
  ip_protocol       = "tcp"
  from_port         = 443
  to_port           = 443
  cidr_ipv4         = "0.0.0.0/0"
}

#trivy:ignore:AVD-AWS-0107 — redirection vers HTTPS seulement.
resource "aws_vpc_security_group_ingress_rule" "alb_http" {
  security_group_id = aws_security_group.alb.id
  description       = "HTTP redirige vers HTTPS"
  ip_protocol       = "tcp"
  from_port         = 80
  to_port           = 80
  cidr_ipv4         = "0.0.0.0/0"
}

resource "aws_vpc_security_group_egress_rule" "alb_vers_web" {
  security_group_id            = aws_security_group.alb.id
  description                  = "Vers le client web"
  ip_protocol                  = "tcp"
  from_port                    = local.port_web
  to_port                      = local.port_web
  referenced_security_group_id = data.aws_security_group.taches.id
}

resource "aws_vpc_security_group_ingress_rule" "taches_depuis_alb_web" {
  security_group_id            = data.aws_security_group.taches.id
  description                  = "Client web depuis le repartiteur"
  ip_protocol                  = "tcp"
  from_port                    = local.port_web
  to_port                      = local.port_web
  referenced_security_group_id = aws_security_group.alb.id
}

resource "aws_vpc_security_group_ingress_rule" "taches_api_interne" {
  security_group_id            = data.aws_security_group.taches.id
  description                  = "API depuis le client web"
  ip_protocol                  = "tcp"
  from_port                    = local.port_api
  to_port                      = local.port_api
  referenced_security_group_id = data.aws_security_group.taches.id
}

#trivy:ignore:AVD-AWS-0104 — sortie HTTPS (images, Secrets Manager, JWKS) et LDAPS par le tunnel (F3), comme en production.
resource "aws_vpc_security_group_egress_rule" "taches_sortie" {
  security_group_id = data.aws_security_group.taches.id
  description       = "Sortie HTTPS et LDAPS"
  ip_protocol       = "-1"
  cidr_ipv4         = "0.0.0.0/0"
}
