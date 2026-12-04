/**
 * Une clé KMS gérée par l'organisme pour la base, les documents, les journaux et les sauvegardes (chiffrement au repos,
 * DV-4.5), avec rotation annuelle. Groupes de sécurité en refus par défaut : chaque flux de 06_deploiement.md § 3, rien d'autre.
 */
data "aws_caller_identity" "courant" {}

resource "aws_kms_key" "principale" {
  description             = "VinaFoodService ${var.organisme} ${var.environnement} — chiffrement au repos"
  enable_key_rotation     = true
  deletion_window_in_days = 30
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid       = "Administration par le compte"
        Effect    = "Allow"
        Principal = { AWS = "arn:aws:iam::${data.aws_caller_identity.courant.account_id}:root" }
        Action    = "kms:*"
        Resource  = "*"
      },
      {
        Sid       = "Journaux CloudWatch"
        Effect    = "Allow"
        Principal = { Service = "logs.${var.region}.amazonaws.com" }
        Action    = ["kms:Encrypt*", "kms:Decrypt*", "kms:ReEncrypt*", "kms:GenerateDataKey*", "kms:Describe*"]
        Resource  = "*"
      },
      {
        # VF-33 : le sujet des alertes est chiffré par cette clé ; sans ce droit, une alarme ou un avis d'échec de sauvegarde se
        # perdrait en silence.
        Sid       = "Emetteurs des alertes"
        Effect    = "Allow"
        Principal = { Service = local.emetteurs_alertes }
        Action    = ["kms:Decrypt", "kms:GenerateDataKey*"]
        Resource  = "*"
        Condition = { StringEquals = { "aws:SourceAccount" = data.aws_caller_identity.courant.account_id } }
      }
    ]
  })
}

resource "aws_kms_alias" "principale" {
  name          = "alias/${local.prefixe}"
  target_key_id = aws_kms_key.principale.key_id
}

resource "aws_security_group" "alb" {
  name        = "${local.prefixe}-alb"
  description = "Repartiteur HTTPS : 443 depuis les postes (F1)"
  vpc_id      = aws_vpc.principal.id
}

#trivy:ignore:AVD-AWS-0107 — application web servie aux postes de l'établissement par leur proxy sortant (F1) : 443 public, derrière le WAF.
resource "aws_vpc_security_group_ingress_rule" "alb_https" {
  security_group_id = aws_security_group.alb.id
  description       = "HTTPS des postes"
  ip_protocol       = "tcp"
  from_port         = 443
  to_port           = 443
  cidr_ipv4         = "0.0.0.0/0"
}

resource "aws_vpc_security_group_egress_rule" "alb_vers_web" {
  security_group_id            = aws_security_group.alb.id
  description                  = "Vers le client web"
  ip_protocol                  = "tcp"
  from_port                    = local.port_web
  to_port                      = local.port_web
  referenced_security_group_id = aws_security_group.taches.id
}

resource "aws_security_group" "taches" {
  name        = "${local.prefixe}-taches"
  description = "Taches web et api"
  vpc_id      = aws_vpc.principal.id
}

resource "aws_vpc_security_group_ingress_rule" "taches_depuis_alb_web" {
  security_group_id            = aws_security_group.taches.id
  description                  = "Client web depuis le repartiteur"
  ip_protocol                  = "tcp"
  from_port                    = local.port_web
  to_port                      = local.port_web
  referenced_security_group_id = aws_security_group.alb.id
}

# Le client nginx relaie /api vers l'API par Service Connect : seul le groupe des tâches joint le port de l'API.
resource "aws_vpc_security_group_ingress_rule" "taches_api_interne" {
  security_group_id            = aws_security_group.taches.id
  description                  = "API depuis le client web"
  ip_protocol                  = "tcp"
  from_port                    = local.port_api
  to_port                      = local.port_api
  referenced_security_group_id = aws_security_group.taches.id
}

# Le NLB conserve l'adresse source : la règle MLLP nomme donc les systèmes de l'établissement (F2), jamais 0.0.0.0/0.
resource "aws_vpc_security_group_ingress_rule" "taches_mllp" {
  for_each          = toset(var.cidr_etablissement)
  security_group_id = aws_security_group.taches.id
  description       = "MLLP des systemes sources (F2)"
  ip_protocol       = "tcp"
  from_port         = local.port_mllp
  to_port           = local.port_mllp
  cidr_ipv4         = each.value
}

resource "aws_vpc_security_group_ingress_rule" "taches_mllp_sante" {
  security_group_id = aws_security_group.taches.id
  description       = "Sondes de sante du NLB"
  ip_protocol       = "tcp"
  from_port         = local.port_mllp
  to_port           = local.port_mllp
  cidr_ipv4         = var.cidr_vpc
}

#trivy:ignore:AVD-AWS-0104 — sortie HTTPS (images, Secrets Manager, JWKS du fournisseur d'identité) et LDAPS par le tunnel (F3) ; le détail est porté par la table de routage et le WAF de l'établissement.
resource "aws_vpc_security_group_egress_rule" "taches_sortie" {
  security_group_id = aws_security_group.taches.id
  description       = "Sortie HTTPS et LDAPS"
  ip_protocol       = "-1"
  cidr_ipv4         = "0.0.0.0/0"
}

resource "aws_security_group" "base" {
  name        = "${local.prefixe}-base"
  description = "PostgreSQL : 5432 depuis les taches seulement"
  vpc_id      = aws_vpc.principal.id
}

resource "aws_vpc_security_group_ingress_rule" "base_depuis_taches" {
  security_group_id            = aws_security_group.base.id
  description                  = "PostgreSQL depuis l'API"
  ip_protocol                  = "tcp"
  from_port                    = 5432
  to_port                      = 5432
  referenced_security_group_id = aws_security_group.taches.id
}
