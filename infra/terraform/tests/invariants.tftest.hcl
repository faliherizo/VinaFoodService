# Invariants de sécurité et de disponibilité de 06_deploiement.md et 10_securite.md, éprouvés sans toucher AWS
# (fournisseurs simulés). Un changement qui en casse un échoue en CI (job infra).
mock_provider "aws" {
  mock_resource "aws_iam_role" {
    defaults = { arn = "arn:aws:iam::123456789012:role/essai" }
  }
  mock_resource "aws_kms_key" {
    defaults = { arn = "arn:aws:kms:ca-central-1:123456789012:key/essai" }
  }
  mock_resource "aws_secretsmanager_secret" {
    defaults = { arn = "arn:aws:secretsmanager:ca-central-1:123456789012:secret:essai" }
  }
  mock_resource "aws_db_instance" {
    defaults = {
      arn                = "arn:aws:rds:ca-central-1:123456789012:db:essai"
      endpoint           = "essai.ca-central-1.rds.amazonaws.com:5432"
      master_user_secret = [{ secret_arn = "arn:aws:secretsmanager:ca-central-1:123456789012:secret:proprietaire", kms_key_id = "k", secret_status = "active" }]
    }
  }
  mock_resource "aws_lb" {
    defaults = { arn = "arn:aws:elasticloadbalancing:ca-central-1:123456789012:loadbalancer/app/essai/1", arn_suffix = "app/essai/1" }
  }
  mock_resource "aws_lb_target_group" {
    defaults = { arn = "arn:aws:elasticloadbalancing:ca-central-1:123456789012:targetgroup/essai/1", arn_suffix = "targetgroup/essai/1" }
  }
  mock_resource "aws_cloudwatch_log_group" {
    defaults = { arn = "arn:aws:logs:ca-central-1:123456789012:log-group:essai" }
  }
  mock_resource "aws_s3_bucket" {
    defaults = { arn = "arn:aws:s3:::essai" }
  }
  mock_resource "aws_sns_topic" {
    defaults = { arn = "arn:aws:sns:ca-central-1:123456789012:essai" }
  }
  mock_resource "aws_wafv2_web_acl" {
    defaults = { arn = "arn:aws:wafv2:ca-central-1:123456789012:regional/webacl/essai/1" }
  }
  mock_resource "aws_service_discovery_http_namespace" {
    defaults = { arn = "arn:aws:servicediscovery:ca-central-1:123456789012:namespace/essai" }
  }
  mock_resource "aws_ecs_task_definition" {
    defaults = { arn = "arn:aws:ecs:ca-central-1:123456789012:task-definition/essai:1" }
  }
  mock_resource "aws_backup_vault" {
    defaults = { arn = "arn:aws:backup:ca-central-1:123456789012:backup-vault:essai" }
  }
  mock_data "aws_availability_zones" {
    defaults = { names = ["ca-central-1a", "ca-central-1b", "ca-central-1d"] }
  }
  mock_data "aws_caller_identity" {
    defaults = { account_id = "123456789012" }
  }
}
mock_provider "random" {}

variables {
  organisme          = "donneur-ordre-demo"
  environnement      = "production"
  domaine            = "vinafood.example"
  certificat_arn     = "arn:aws:acm:ca-central-1:123456789012:certificate/essai"
  image_api          = "essai/api:1"
  image_web          = "essai/web:1"
  oidc_emetteur      = "https://identite.example/realms/vinafood"
  oidc_cles          = "https://identite.example/realms/vinafood/certs"
  cidr_etablissement = ["198.51.100.0/24"]
}

run "base_chiffree_multi_zones_et_privee" {
  command = plan
  assert {
    condition     = aws_db_instance.principale.multi_az && aws_db_instance.principale.storage_encrypted
    error_message = "La base doit être Multi-AZ et chiffrée."
  }
  assert {
    condition     = !aws_db_instance.principale.publicly_accessible
    error_message = "La base ne doit jamais être joignable depuis Internet."
  }
  assert {
    condition     = aws_db_instance.principale.deletion_protection && aws_db_instance.principale.backup_retention_period >= 7
    error_message = "Production : protection contre la suppression et restauration à un instant donné."
  }
  assert {
    condition     = one([for p in aws_db_parameter_group.postgres17.parameter : p.value if p.name == "rds.force_ssl"]) == "1"
    error_message = "Les connexions à la base doivent être en TLS."
  }
}

run "tls_moderne_seulement" {
  command = plan
  assert {
    condition     = aws_lb_listener.https.ssl_policy == "ELBSecurityPolicy-TLS13-1-2-2021-06" && aws_lb_listener.mllp_tls.ssl_policy == "ELBSecurityPolicy-TLS13-1-2-2021-06"
    error_message = "TLS 1.2 et 1.3 seulement, sur le web comme sur MLLP."
  }
  assert {
    condition     = aws_lb_listener.mllp_tls.protocol == "TLS" && aws_lb_listener.mllp_tls.port == 6661
    error_message = "MLLP n'est exposé qu'en TLS, sur 6661."
  }
}

run "mllp_limite_aux_systemes_de_l_etablissement" {
  command = plan
  assert {
    condition     = alltrue([for r in aws_vpc_security_group_ingress_rule.taches_mllp : r.cidr_ipv4 != "0.0.0.0/0"])
    error_message = "Le port MLLP ne s'ouvre qu'aux plages déclarées de l'établissement."
  }
  assert {
    condition     = length(aws_vpc_security_group_ingress_rule.taches_mllp) == 1
    error_message = "Une règle par plage déclarée."
  }
}

run "documents_prives_et_chiffres" {
  command = plan
  assert {
    condition     = aws_s3_bucket_public_access_block.documents.block_public_acls && aws_s3_bucket_public_access_block.documents.restrict_public_buckets
    error_message = "Le seau des documents doit refuser tout accès public."
  }
  assert {
    condition     = one(aws_s3_bucket_server_side_encryption_configuration.documents.rule).apply_server_side_encryption_by_default[0].sse_algorithm == "aws:kms"
    error_message = "Documents chiffrés par la clé de l'organisme."
  }
}

run "haute_disponibilite" {
  command = plan
  variables {
    nombre_zones = 3
  }
  assert {
    condition     = length(aws_nat_gateway.zone) == 3 && length(aws_subnet.applicatif) == 3
    error_message = "Une passerelle NAT et un sous-réseau applicatif par zone."
  }
  assert {
    condition     = aws_ecs_service.api.desired_count >= 2 && aws_ecs_service.web.desired_count >= 2
    error_message = "Deux instances au moins de chaque service en production."
  }
  assert {
    condition     = length(aws_backup_vault_lock_configuration.principal) == 1
    error_message = "Production : coffre de sauvegardes verrouillé."
  }
}

run "secrets_hors_definition_de_tache" {
  command = plan
  assert {
    condition     = alltrue([for e in local.environnement_api : !can(regex("MOT_DE_PASSE|CLE_|SECRET", e.name))])
    error_message = "Aucun mot de passe en clair dans la définition de tâche."
  }
}

run "cle_des_sessions_locales_partagee_par_le_coffre" {
  command = plan
  assert {
    condition     = contains([for s in local.secrets_api : s.name], "VINAFOOD_SESSION_LOCALE_CLE_PRIVEE")
    error_message = "Toutes les instances de l'API doivent lire la même clé des sessions locales dans le coffre (ADR 0039)."
  }
}

run "secrets_de_l_annuaire_et_du_second_facteur_lus_dans_le_coffre" {
  command = plan
  assert {
    condition = alltrue([for nom in ["VINAFOOD_SECOND_FACTEUR_CLE", "VINAFOOD_ANNUAIRE_COMPTES_SERVICE"] :
    contains([for s in local.secrets_api : s.name], nom)])
    error_message = "La clé du second facteur et les secrets des comptes de service des annuaires viennent du coffre (ADR 0045)."
  }
  assert {
    condition     = !contains([for e in local.environnement_api : e.name], "VINAFOOD_ANNUAIRE_COMPTES_SERVICE")
    error_message = "Les secrets des comptes de service ne figurent jamais en clair dans la définition de tâche."
  }
}

run "annuaires_limites_aux_reseaux_declares" {
  command = plan
  variables {
    cidr_annuaires = ["10.20.0.0/24", "10.30.1.0/28"]
  }
  assert {
    condition     = contains([for e in local.environnement_api : "${e.name}=${e.value}"], "VINAFOOD_ANNUAIRE_RESEAUX_PERMIS=10.20.0.0/24,10.30.1.0/28")
    error_message = "L'API ne joint que les annuaires des réseaux déclarés (SSRF, ADR 0045)."
  }
}

run "reseau_de_la_plateforme_transmis_a_l_api" {
  command = plan
  assert {
    condition     = contains([for e in local.environnement_api : "${e.name}=${e.value}"], "VINAFOOD_RESEAU_PLATEFORME=${var.cidr_vpc}")
    error_message = "L'API connaît le réseau de la plateforme pour refuser un réseau d'annuaire qui le recouvre (SSRF, VM-06b)."
  }
}

run "mandataires_de_confiance_declares_a_l_api" {
  command = plan
  assert {
    condition     = length([for e in local.environnement_api : e if e.name == "VINAFOOD_MANDATAIRES_INTERNES" && e.value != ""]) == 1
    error_message = "L'API ne démarre pas hors développement sans mandataires de confiance déclarés (VM-06b, ADR 0058)."
  }
}

run "reseau_d_annuaire_trop_large_refuse" {
  command = plan
  variables {
    cidr_annuaires = ["10.0.0.0/8"]
  }
  expect_failures = [var.cidr_annuaires]
}

run "reseau_d_annuaire_mal_forme_refuse" {
  command = plan
  variables {
    cidr_annuaires = ["10.20.0.5/24"]
  }
  expect_failures = [var.cidr_annuaires]
}

run "connexion_locale_limitee_par_le_pare_feu" {
  command = plan
  assert {
    condition = anytrue([for regle in aws_wafv2_web_acl.web.rule : regle.name == "limite-connexion-locale"
    && regle.statement[0].rate_based_statement[0].limit < 2000])
    error_message = "Les routes anonymes de la connexion locale doivent avoir leur propre limite, plus stricte que la limite générale."
  }
}

run "sorties_etablissement_exemptees_de_la_limite_locale" {
  command = plan
  variables {
    cidr_sorties_etablissement = ["203.0.113.0/28"]
  }
  assert {
    condition     = contains(aws_wafv2_ip_set.sorties_etablissement.addresses, "203.0.113.0/28")
    error_message = "Les sorties NAT déclarées de l'établissement doivent être exemptées de la limite de la connexion locale (VM-02b)."
  }
}

run "x_forwarded_for_cru_du_seul_repartiteur_et_du_client_web" {
  command = plan
  assert {
    condition = contains([for e in local.environnement_api : "${e.name}=${e.value}"],
    "VINAFOOD_MANDATAIRES_INTERNES=10[.]40[.]0[.][0-9]+|10[.]40[.]1[.][0-9]+|10[.]40[.]10[.][0-9]+|10[.]40[.]11[.][0-9]+")
    error_message = "L'API ne croit X-Forwarded-For que du répartiteur et du client web, jamais d'un poste du réseau privé (ADR 0045)."
  }
}

run "vpc_autre_qu_un_slash_16_refuse" {
  command = plan
  variables {
    cidr_vpc = "10.40.0.0/20"
  }
  expect_failures = [var.cidr_vpc]
}

run "repartiteur_ajoute_x_forwarded_for" {
  command = plan
  assert {
    condition     = aws_lb.web.xff_header_processing_mode == "append"
    error_message = "Le répartiteur doit ajouter l'adresse du client à X-Forwarded-For, lue par l'API pour ses quotas (VM-02b)."
  }
}

run "aucune_donnee_de_demonstration_en_production" {
  command = plan
  assert {
    condition = alltrue([for e in local.environnement_api :
      !(e.name == "SPRING_PROFILES_ACTIVE" && can(regex("(?i)\\b(local|perf)\\b", e.value)))
    && !(e.name == "VINAFOOD_LIQUIBASE_CONTEXTES" && can(regex("(?i)\\b(demo|perf)\\b", e.value)))])
    error_message = "Ni profil local ou perf ni contexte Liquibase demo ou perf dans la définition de tâche de l'API (VM-02b, ADR 0044)."
  }
}

run "sorties_etablissement_sous_leur_propre_limite_generale" {
  command = plan
  variables {
    cidr_sorties_etablissement = ["203.0.113.0/28"]
  }
  assert {
    condition = anytrue([for regle in aws_wafv2_web_acl.web.rule : regle.name == "limite-sorties-etablissement"
      && regle.priority > 35 && regle.priority < 40
      && regle.statement[0].rate_based_statement[0].limit == var.limite_sorties_etablissement
    && length(regle.statement[0].rate_based_statement[0].scope_down_statement[0].ip_set_reference_statement) == 1])
    error_message = "Les sorties déclarées doivent avoir leur propre limite générale, entre les priorités 35 et 40 (ADR 0044)."
  }
  assert {
    condition = anytrue([for regle in aws_wafv2_web_acl.web.rule : regle.name == "limite-par-adresse"
      && regle.priority == 40 && regle.statement[0].rate_based_statement[0].limit == 2000
    && length(regle.statement[0].rate_based_statement[0].scope_down_statement[0].not_statement) == 1])
    error_message = "La limite générale de 2 000 doit s'appliquer au reste d'Internet, sorties déclarées exclues (ADR 0044)."
  }
}

run "exemption_de_tout_internet_refusee" {
  command = plan
  variables {
    cidr_sorties_etablissement = ["0.0.0.0/0"]
  }
  expect_failures = [var.cidr_sorties_etablissement]
}

run "exemption_plus_large_qu_un_slash_24_refusee" {
  command = plan
  variables {
    cidr_sorties_etablissement = ["203.0.112.0/23"]
  }
  expect_failures = [var.cidr_sorties_etablissement]
}

run "sortie_mal_formee_refusee" {
  command = plan
  variables {
    cidr_sorties_etablissement = ["203.0.113.5/24"]
  }
  expect_failures = [var.cidr_sorties_etablissement]
}

run "limite_des_sorties_sous_la_limite_generale_refusee" {
  command = plan
  variables {
    limite_sorties_etablissement = 1500
  }
  expect_failures = [var.limite_sorties_etablissement]
}

run "region_hors_quebec_refusee" {
  command = plan
  variables {
    region = "us-east-1"
  }
  expect_failures = [var.region]
}

run "une_seule_zone_refusee" {
  command = plan
  variables {
    nombre_zones = 1
  }
  expect_failures = [var.nombre_zones]
}
