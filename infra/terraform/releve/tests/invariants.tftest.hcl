# Invariants de la racine de bascule (VF-33, ADR 0110), éprouvés sans toucher AWS (fournisseur simulé). La relève doit offrir
# la même protection que la production : un écart échoue en CI (job infra).
mock_provider "aws" {
  mock_resource "aws_iam_role" {
    defaults = { arn = "arn:aws:iam::123456789012:role/essai" }
  }
  mock_resource "aws_lb" {
    defaults = { arn = "arn:aws:elasticloadbalancing:ca-west-1:123456789012:loadbalancer/app/essai/1", arn_suffix = "app/essai/1" }
  }
  mock_resource "aws_lb_target_group" {
    defaults = { arn = "arn:aws:elasticloadbalancing:ca-west-1:123456789012:targetgroup/essai/1", arn_suffix = "targetgroup/essai/1" }
  }
  mock_resource "aws_cloudwatch_log_group" {
    defaults = { arn = "arn:aws:logs:ca-west-1:123456789012:log-group:essai" }
  }
  mock_resource "aws_s3_bucket" {
    defaults = { arn = "arn:aws:s3:::essai-journaux" }
  }
  mock_resource "aws_wafv2_ip_set" {
    defaults = { arn = "arn:aws:wafv2:ca-west-1:123456789012:regional/ipset/essai/1" }
  }
  mock_resource "aws_wafv2_web_acl" {
    defaults = { arn = "arn:aws:wafv2:ca-west-1:123456789012:regional/webacl/essai/1" }
  }
  mock_resource "aws_service_discovery_http_namespace" {
    defaults = { arn = "arn:aws:servicediscovery:ca-west-1:123456789012:namespace/essai" }
  }
  mock_resource "aws_ecs_task_definition" {
    defaults = { arn = "arn:aws:ecs:ca-west-1:123456789012:task-definition/essai:1" }
  }
  mock_data "aws_vpc" {
    defaults = { cidr_block = "10.41.0.0/16" }
  }
  mock_data "aws_caller_identity" {
    defaults = { account_id = "123456789012" }
  }
  mock_data "aws_kms_alias" {
    defaults = { target_key_arn = "arn:aws:kms:ca-west-1:123456789012:key/essai" }
  }
  mock_data "aws_db_instance" {
    defaults = {
      db_instance_identifier = "vinafood-donneur-ordre-demo-production-releve"
      endpoint               = "releve.ca-west-1.rds.amazonaws.com:5432"
      master_user_secret     = [{ secret_arn = "arn:aws:secretsmanager:ca-west-1:123456789012:secret:proprietaire-releve", kms_key_id = "k", secret_status = "active" }]
    }
  }
  mock_data "aws_secretsmanager_secret" {
    defaults = { arn = "arn:aws:secretsmanager:ca-west-1:123456789012:secret:essai" }
  }
  mock_data "aws_s3_bucket" {
    defaults = { arn = "arn:aws:s3:::essai-documents-releve" }
  }
  mock_data "aws_sns_topic" {
    defaults = { arn = "arn:aws:sns:ca-west-1:123456789012:essai-alertes-releve" }
  }
}

variables {
  organisme      = "donneur-ordre-demo"
  environnement  = "production"
  domaine        = "vinafood.example"
  certificat_arn = "arn:aws:acm:ca-west-1:123456789012:certificate/essai"
  image_api      = "essai/api@sha256:aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
  image_web      = "essai/web@sha256:aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
  oidc_emetteur  = "https://identite.example/realms/vinafood"
  oidc_cles      = "https://identite.example/realms/vinafood/certs"
}

run "api_sur_la_base_promue" {
  command = plan
  assert {
    condition     = contains([for e in local.environnement_api : "${e.name}=${e.value}"], "VINAFOOD_DB_URL=jdbc:postgresql://releve.ca-west-1.rds.amazonaws.com:5432/vinafood?sslmode=verify-full")
    error_message = "L'API de relève se connecte à la base promue, en TLS vérifié."
  }
  assert {
    condition     = contains([for s in local.secrets_api : s.valueFrom], "arn:aws:secretsmanager:ca-west-1:123456789012:secret:proprietaire-releve:password::")
    error_message = "Le mot de passe du propriétaire vient du secret créé à la promotion, dans la région de relève."
  }
}

run "secrets_hors_definition_de_tache" {
  command = plan
  assert {
    condition     = alltrue([for e in local.environnement_api : !can(regex("MOT_DE_PASSE|CLE_|SECRET", e.name))])
    error_message = "Aucun mot de passe en clair dans la définition de tâche."
  }
  assert {
    condition = alltrue([for nom in ["VINAFOOD_SESSION_LOCALE_CLE_PRIVEE", "VINAFOOD_SECOND_FACTEUR_CLE", "VINAFOOD_ANNUAIRE_COMPTES_SERVICE", "VINAFOOD_DB_MOT_DE_PASSE"] :
    contains([for s in local.secrets_api : s.name], nom)])
    error_message = "Les secrets de l'API viennent du coffre répliqué, comme en production."
  }
}

run "secrets_des_connecteurs_lus_dans_les_repliques" {
  command = plan
  assert {
    condition     = contains([for e in local.environnement_api : "${e.name}=${e.value}"], "VINAFOOD_ECHANGES_COFFRE_PREFIXE=vinafood-donneur-ordre-demo-production/echanges")
    error_message = "Les répliques des secrets des connecteurs gardent le nom de la région principale (ADR 0188)."
  }
  assert {
    condition = local.lecture_secrets_echanges.Resource == (
    "arn:aws:secretsmanager:ca-west-1:123456789012:secret:vinafood-donneur-ordre-demo-production/echanges/*")
    error_message = "À la relève, la tâche de l'API ne lit que les répliques des secrets des connecteurs de son environnement."
  }
}

run "mandataires_de_confiance_du_vpc_de_releve" {
  command = plan
  assert {
    condition = contains([for e in local.environnement_api : "${e.name}=${e.value}"],
    "VINAFOOD_MANDATAIRES_INTERNES=10[.]41[.]0[.][0-9]+|10[.]41[.]1[.][0-9]+|10[.]41[.]10[.][0-9]+|10[.]41[.]11[.][0-9]+")
    error_message = "L'API de relève ne croit X-Forwarded-For que du répartiteur et du client web de son propre VPC (ADR 0045)."
  }
  assert {
    condition     = contains([for e in local.environnement_api : "${e.name}=${e.value}"], "VINAFOOD_RESEAU_PLATEFORME=10.41.0.0/16")
    error_message = "L'API de relève connaît son réseau pour refuser un réseau d'annuaire qui le recouvre (VM-06b)."
  }
}

run "tls_moderne_et_redirection" {
  command = plan
  assert {
    condition     = aws_lb_listener.https.ssl_policy == "ELBSecurityPolicy-TLS13-1-2-2021-06" && aws_lb.web.drop_invalid_header_fields
    error_message = "TLS 1.2 et 1.3 seulement ; en-têtes invalides rejetés."
  }
  assert {
    condition     = aws_lb.web.xff_header_processing_mode == "append"
    error_message = "Le répartiteur ajoute l'adresse du client à X-Forwarded-For, lue par l'API pour ses quotas (VM-02b)."
  }
}

run "pare_feu_identique_a_la_production" {
  command = plan
  variables {
    cidr_sorties_etablissement = ["203.0.113.0/28"]
  }
  assert {
    condition = alltrue([for nom, priorite in {
      AWSManagedRulesCommonRuleSet = 10, AWSManagedRulesKnownBadInputsRuleSet = 20, AWSManagedRulesSQLiRuleSet = 30,
      limite-connexion-locale      = 35, limite-scim = 36, limite-sorties-etablissement = 38, limite-par-adresse = 40
    } : anytrue([for r in aws_wafv2_web_acl.web.rule : r.name == nom && r.priority == priorite])])
    error_message = "Les règles du pare-feu de relève (noms, priorités) sont celles de la production (repartiteurs.tf)."
  }
  assert {
    condition = anytrue([for r in aws_wafv2_web_acl.web.rule : r.name == "limite-par-adresse"
    && r.statement[0].rate_based_statement[0].limit == 2000])
    error_message = "Limite générale de 2 000 requêtes par adresse et par 5 minutes, comme en production."
  }
  assert {
    condition     = contains(aws_wafv2_ip_set.sorties_etablissement.addresses, "203.0.113.0/28")
    error_message = "Les sorties NAT déclarées de l'établissement sont exemptées comme en production (ADR 0044)."
  }
}

run "une_sortie_par_zone" {
  command = plan
  variables {
    nombre_zones = 3
  }
  assert {
    condition     = length(aws_nat_gateway.zone) == 3 && length(aws_route.sortie) == 3
    error_message = "Une passerelle NAT et une route de sortie par zone : la perte d'une zone ne coupe pas la relève."
  }
  assert {
    condition     = aws_ecs_service.api.desired_count >= 2 && aws_ecs_service.web.desired_count >= 2
    error_message = "Deux instances au moins de chaque service, comme en production."
  }
}

run "alarmes_vers_le_sujet_de_releve" {
  command = plan
  assert {
    condition = alltrue([for a in [aws_cloudwatch_metric_alarm.web_cibles_saines, aws_cloudwatch_metric_alarm.web_5xx,
      aws_cloudwatch_metric_alarm.base_cpu, aws_cloudwatch_metric_alarm.base_stockage] :
      can(regex("^S[1-4] — Relève : .*catalogue-alertes[.]md$", a.alarm_description))
    && contains(a.alarm_actions, "arn:aws:sns:ca-west-1:123456789012:essai-alertes-releve")])
    error_message = "Chaque alarme de la relève nomme sa sévérité et notifie le sujet des alertes de relève."
  }
}

run "region_hors_releve_refusee" {
  command = plan
  variables {
    region = "ca-central-1"
  }
  expect_failures = [var.region]
}

run "certificat_d_une_autre_region_refuse" {
  command = plan
  variables {
    certificat_arn = "arn:aws:acm:ca-central-1:123456789012:certificate/essai"
  }
  expect_failures = [var.certificat_arn]
}

# Contrat de noms avec la racine principale (releve.tf) : même liste littérale que run "noms_de_veille_attendus_par_la_bascule".
run "noms_de_veille_recherches" {
  command = plan
  assert {
    condition = alltrue([
      local.prefixe == "vinafood-donneur-ordre-demo-production",
      local.prefixe_releve == "vinafood-donneur-ordre-demo-production-releve",
      one(data.aws_vpc.releve.filter).values == toset(["vinafood-donneur-ordre-demo-production-releve"]),
      one(data.aws_subnet.public[1].filter).values == toset(["vinafood-donneur-ordre-demo-production-releve-public-1"]),
      one(data.aws_subnet.applicatif[1].filter).values == toset(["vinafood-donneur-ordre-demo-production-releve-applicatif-1"]),
      data.aws_security_group.taches.name == "vinafood-donneur-ordre-demo-production-releve-taches",
      data.aws_kms_alias.releve.name == "alias/vinafood-donneur-ordre-demo-production-releve",
      data.aws_db_instance.releve.db_instance_identifier == "vinafood-donneur-ordre-demo-production-releve",
      data.aws_s3_bucket.documents.bucket == "vinafood-donneur-ordre-demo-production-releve-documents",
      data.aws_sns_topic.alertes.name == "vinafood-donneur-ordre-demo-production-alertes-releve",
      data.aws_secretsmanager_secret.application["db-application"].name == "vinafood-donneur-ordre-demo-production/db-application",
      data.aws_secretsmanager_secret.application["annuaire-comptes-service"].name == "vinafood-donneur-ordre-demo-production/annuaire-comptes-service",
    ])
    error_message = "La racine de bascule cherche une ressource de veille sous un autre nom que celui de releve.tf."
  }
}

run "protection_de_production_en_releve" {
  command = plan
  assert {
    condition     = aws_lb.web.enable_deletion_protection
    error_message = "Une fois basculée, la relève est la production : répartiteur protégé contre la suppression."
  }
}

# --- Journaux d'accès et images (VF-82, ADR 0200) ---

run "journaux_d_acces_conserves_365_jours" {
  command = plan
  assert {
    condition = alltrue([
      one([for r in aws_s3_bucket_lifecycle_configuration.journaux_acces.rule : r.expiration[0].days if r.id == "conservation-des-journaux"]) == 365,
      aws_cloudwatch_log_group.application.retention_in_days == 365,
    ])
    error_message = "Journaux d'accès et de l'application de la relève : 365 jours, comme en production (INF-05)."
  }
  assert {
    condition = alltrue([
      one([for r in aws_s3_bucket_lifecycle_configuration.journaux_acces.rule : r.noncurrent_version_expiration[0].noncurrent_days if r.id == "conservation-des-journaux"]) == 1,
      anytrue([for r in aws_s3_bucket_lifecycle_configuration.journaux_acces.rule : r.expiration[0].expired_object_delete_marker == true]),
    ])
    error_message = "Seau versionné : une version expirée ne doit pas survivre au-delà du lendemain, ni son marqueur."
  }
}

run "image_par_etiquette_refusee" {
  command = plan
  variables {
    image_api = "essai/api:1"
  }
  expect_failures = [var.image_api]
}
