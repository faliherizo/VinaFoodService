/**
 * F1 : répartiteur HTTPS (TLS 1.2 et 1.3 seulement) derrière un WAF ; HTTP redirigé.
 * F2 : répartiteur réseau MLLP — TLS terminé sur le NLB (port 6661), relayé à l'écouteur MLLP de l'API ; adresse source
 *      conservée pour que le groupe de sécurité des tâches ne laisse entrer que les systèmes de l'établissement.
 */
#trivy:ignore:AVD-AWS-0053 — application web servie aux postes de l'établissement par Internet (F1), derrière le WAF.
resource "aws_lb" "web" {
  name                       = substr("${local.prefixe}-web", 0, 32)
  load_balancer_type         = "application"
  subnets                    = aws_subnet.public[*].id
  security_groups            = [aws_security_group.alb.id]
  drop_invalid_header_fields = true
  # VM-02b : l'adresse du client est ajoutée à X-Forwarded-For (valeur par défaut rendue explicite) ; l'API la lit pour ses quotas.
  xff_header_processing_mode = "append"
  enable_deletion_protection = local.production
  access_logs {
    bucket  = aws_s3_bucket.journaux_acces.id
    prefix  = "alb"
    enabled = true
  }
}

resource "aws_lb_target_group" "web" {
  name        = substr("${local.prefixe}-web", 0, 32)
  port        = local.port_web
  protocol    = "HTTP"
  target_type = "ip"
  vpc_id      = aws_vpc.principal.id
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

#trivy:ignore:AVD-AWS-0053 — le moteur d'interface de l'établissement joint le récepteur par Internet ou par le tunnel ; seules ses plages entrent (groupe de sécurité des tâches).
resource "aws_lb" "mllp" {
  name                             = substr("${local.prefixe}-mllp", 0, 32)
  load_balancer_type               = "network"
  subnets                          = aws_subnet.public[*].id
  enable_cross_zone_load_balancing = true
  enable_deletion_protection       = local.production
}

resource "aws_lb_target_group" "mllp" {
  name               = substr("${local.prefixe}-mllp", 0, 32)
  port               = local.port_mllp
  protocol           = "TCP"
  target_type        = "ip"
  vpc_id             = aws_vpc.principal.id
  preserve_client_ip = "true"
  health_check {
    protocol = "TCP"
  }
}

resource "aws_lb_listener" "mllp_tls" {
  load_balancer_arn = aws_lb.mllp.arn
  port              = local.port_mllp_tls
  protocol          = "TLS"
  ssl_policy        = "ELBSecurityPolicy-TLS13-1-2-2021-06"
  certificate_arn   = var.certificat_arn
  default_action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.mllp.arn
  }
}

# Sorties NAT de l'établissement (VM-02b, ADR 0044) : exemptées de la limite propre à la connexion locale ; leur limite générale est
# la règle « limite-sorties-etablissement » (priorité 38), plus large que la règle 40 qui garde ses 2 000 pour le reste d'Internet.
resource "aws_wafv2_ip_set" "sorties_etablissement" {
  name               = "${local.prefixe}-sorties-etablissement"
  scope              = "REGIONAL"
  ip_address_version = "IPV4"
  addresses          = var.cidr_sorties_etablissement
}

resource "aws_wafv2_web_acl" "web" {
  name  = local.prefixe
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
  # ADR 0044 : limite générale par sortie NAT déclarée, toutes routes ; remplace pour ces adresses la règle 40.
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
  # Limite générale du reste d'Internet : les sorties déclarées en sont retirées, la règle 38 les borne.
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
  # VM-02 (ADR 0039, API4:2023) : routes anonymes de la connexion locale, coûteuses (Argon2id, 19 Mio par calcul) : quota propre par
  # adresse, plus strict que la limite générale ; l'API y ajoute ses quotas par (origine, identifiant) et par organisation (429).
  # VM-02b : les sorties NAT déclarées de l'établissement en sont exemptées (tout le personnel d'un site partage une adresse) ; l'API
  # les borne encore par origine (300/min), par (origine, identifiant) et par organisation (ADR 0044).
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
    metric_name                = local.prefixe
    sampled_requests_enabled   = true
  }
}

resource "aws_wafv2_web_acl_association" "web" {
  resource_arn = aws_lb.web.arn
  web_acl_arn  = aws_wafv2_web_acl.web.arn
}
