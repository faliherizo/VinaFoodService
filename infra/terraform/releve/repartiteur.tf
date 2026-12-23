/**
 * F1 en relève : répartiteur HTTPS (TLS 1.2 et 1.3 seulement) derrière un pare-feu applicatif aux règles identiques à celles
 * de la production (infra/terraform/repartiteurs.tf ; l'essai tests/invariants.tftest.hcl en vérifie la parité).
 */
#trivy:ignore:AVD-AWS-0089 — seau de destination des journaux d'accès : journaliser ses propres accès bouclerait.
resource "aws_s3_bucket" "journaux_acces" {
  bucket = "${local.prefixe_releve}-journaux-acces"
}

resource "aws_s3_bucket_versioning" "journaux_acces" {
  bucket = aws_s3_bucket.journaux_acces.id
  versioning_configuration {
    status = "Enabled"
  }
}

resource "aws_s3_bucket_public_access_block" "journaux_acces" {
  bucket                  = aws_s3_bucket.journaux_acces.id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

# Les journaux d'accès d'un ALB n'acceptent que le chiffrement SSE-S3.
#trivy:ignore:AVD-AWS-0132 — journaux d'accès d'un ALB : SSE-S3 seulement (une clé KMS gérée par le client y est refusée).
resource "aws_s3_bucket_server_side_encryption_configuration" "journaux_acces" {
  bucket = aws_s3_bucket.journaux_acces.id
  rule {
    apply_server_side_encryption_by_default {
      sse_algorithm = "AES256"
    }
  }
}

resource "aws_s3_bucket_policy" "journaux_acces" {
  bucket = aws_s3_bucket.journaux_acces.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid       = "Livraison des journaux du repartiteur"
        Effect    = "Allow"
        Principal = { Service = "logdelivery.elasticloadbalancing.amazonaws.com" }
        Action    = "s3:PutObject"
        Resource  = "${aws_s3_bucket.journaux_acces.arn}/alb/AWSLogs/${data.aws_caller_identity.courant.account_id}/*"
      },
      {
        Sid       = "TLS seulement"
        Effect    = "Deny"
        Principal = "*"
        Action    = "s3:*"
        Resource  = [aws_s3_bucket.journaux_acces.arn, "${aws_s3_bucket.journaux_acces.arn}/*"]
        Condition = { Bool = { "aws:SecureTransport" = "false" } }
      }
    ]
  })
}

# Conservation des journaux d'accès : 365 jours, comme en production (INF-05, VF-82) ; versions non courantes retirées le lendemain.
resource "aws_s3_bucket_lifecycle_configuration" "journaux_acces" {
  bucket     = aws_s3_bucket.journaux_acces.id
  depends_on = [aws_s3_bucket_versioning.journaux_acces]
  rule {
    id     = "conservation-des-journaux"
    status = "Enabled"
    filter {}
    expiration {
      days = local.conservation_journaux_jours
    }
    noncurrent_version_expiration {
      noncurrent_days = 1
    }
    abort_incomplete_multipart_upload {
      days_after_initiation = 7
    }
  }
  rule {
    id     = "marqueurs-orphelins"
    status = "Enabled"
    filter {}
    expiration {
      expired_object_delete_marker = true
    }
  }
}

#trivy:ignore:AVD-AWS-0053 — application web servie aux postes par Internet (F1), derrière le WAF.
resource "aws_lb" "web" {
  name                       = substr("${local.prefixe_releve}-web", 0, 32)
  load_balancer_type         = "application"
  subnets                    = data.aws_subnet.public[*].id
  security_groups            = [aws_security_group.alb.id]
  drop_invalid_header_fields = true
  xff_header_processing_mode = "append"
  enable_deletion_protection = local.production
  access_logs {
    bucket  = aws_s3_bucket.journaux_acces.id
    prefix  = "alb"
    enabled = true
  }
  depends_on = [aws_s3_bucket_policy.journaux_acces]
}

resource "aws_lb_target_group" "web" {
  name        = substr("${local.prefixe_releve}-web", 0, 32)
  port        = local.port_web
  protocol    = "HTTP"
  target_type = "ip"
  vpc_id      = data.aws_vpc.releve.id
  health_check {
    path    = "/sante"
    matcher = "200"
  }
}

resource "aws_lb_listener" "https" {
  load_balancer_arn = aws_lb.web.arn
  port              = 443
  protocol          = "HTTPS"
  ssl_policy        = "ELBSecurityPolicy-TLS13-1-2-2021-06"
  certificate_arn   = var.certificat_arn
  default_action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.web.arn
  }
}

resource "aws_lb_listener" "http_redirection" {
  load_balancer_arn = aws_lb.web.arn
  port              = 80
  protocol          = "HTTP"
  default_action {
    type = "redirect"
    redirect {
      port        = "443"
      protocol    = "HTTPS"
      status_code = "HTTP_301"
    }
  }
}

resource "aws_wafv2_ip_set" "sorties_etablissement" {
  name               = "${local.prefixe_releve}-sorties-etablissement"
  scope              = "REGIONAL"
  ip_address_version = "IPV4"
  addresses          = var.cidr_sorties_etablissement
}

resource "aws_wafv2_web_acl" "web" {
  name  = local.prefixe_releve
  scope = "REGIONAL"
  default_action {
    allow {}
  }
  dynamic "rule" {
    for_each = {
      AWSManagedRulesCommonRuleSet         = 10
      AWSManagedRulesKnownBadInputsRuleSet = 20
      AWSManagedRulesSQLiRuleSet           = 30
    }
    content {
      name     = rule.key
      priority = rule.value
      override_action {
        none {}
      }
      statement {
        managed_rule_group_statement {
          vendor_name = "AWS"
          name        = rule.key
        }
      }
      visibility_config {
        cloudwatch_metrics_enabled = true
        metric_name                = rule.key
        sampled_requests_enabled   = true
      }
    }
  }
  rule {
    name     = "limite-sorties-etablissement"
    priority = 38
    action {
      block {}
    }
    statement {
      rate_based_statement {
        limit                 = var.limite_sorties_etablissement
        aggregate_key_type    = "IP"
        evaluation_window_sec = 300
        scope_down_statement {
          ip_set_reference_statement {
            arn = aws_wafv2_ip_set.sorties_etablissement.arn
          }
        }
      }
    }
    visibility_config {
      cloudwatch_metrics_enabled = true
      metric_name                = "limite-sorties-etablissement"
      sampled_requests_enabled   = true
    }
  }
  rule {
    name     = "limite-par-adresse"
    priority = 40
    action {
      block {}
    }
    statement {
      rate_based_statement {
        limit                 = 2000
        aggregate_key_type    = "IP"
        evaluation_window_sec = 300
        scope_down_statement {
          not_statement {
            statement {
              ip_set_reference_statement {
                arn = aws_wafv2_ip_set.sorties_etablissement.arn
              }
            }
          }
        }
      }
    }
    visibility_config {
      cloudwatch_metrics_enabled = true
      metric_name                = "limite-par-adresse"
      sampled_requests_enabled   = true
    }
  }
  # VF-26 (ADR 0111, API4:2023) : point SCIM du provisionnement, appelé par le service de provisionnement du répertoire du client.
  # Quota propre par adresse, plus strict que la limite générale ; l'API borne en plus chaque tenant (429 au format SCIM). Les adresses
  # du service de provisionnement d'Entra sont partagées entre ses clients : ce quota est un plafond d'abus, le partage par tenant
  # relève de l'API.
  rule {
    name     = "limite-scim"
    priority = 36
    action {
      block {}
    }
    statement {
      rate_based_statement {
        limit                 = var.limite_scim
        aggregate_key_type    = "IP"
        evaluation_window_sec = 300
        scope_down_statement {
          byte_match_statement {
            search_string         = "/scim/v2/"
            positional_constraint = "STARTS_WITH"
            field_to_match {
              uri_path {}
            }
            text_transformation {
              priority = 0
              type     = "LOWERCASE"
            }
          }
        }
      }
    }
    visibility_config {
      cloudwatch_metrics_enabled = true
      metric_name                = "limite-scim"
      sampled_requests_enabled   = true
    }
  }
  rule {
    name     = "limite-connexion-locale"
    priority = 35
    action {
      block {}
    }
    statement {
      rate_based_statement {
        limit                 = var.limite_connexion_locale
        aggregate_key_type    = "IP"
        evaluation_window_sec = 300
        scope_down_statement {
          and_statement {
            statement {
              byte_match_statement {
                search_string         = "/api/v1/connexion/locale/"
                positional_constraint = "STARTS_WITH"
                field_to_match {
                  uri_path {}
                }
                text_transformation {
                  priority = 0
                  type     = "LOWERCASE"
                }
              }
            }
            statement {
              not_statement {
                statement {
                  ip_set_reference_statement {
                    arn = aws_wafv2_ip_set.sorties_etablissement.arn
                  }
                }
              }
            }
          }
        }
      }
    }
    visibility_config {
      cloudwatch_metrics_enabled = true
      metric_name                = "limite-connexion-locale"
      sampled_requests_enabled   = true
    }
  }
  visibility_config {
    cloudwatch_metrics_enabled = true
    metric_name                = local.prefixe_releve
    sampled_requests_enabled   = true
  }
}

resource "aws_wafv2_web_acl_association" "web" {
  resource_arn = aws_lb.web.arn
  web_acl_arn  = aws_wafv2_web_acl.web.arn
}
