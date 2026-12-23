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
  # Compte de livraison des journaux d'ELB publié par AWS pour ca-central-1.
  mock_data "aws_elb_service_account" {
    defaults = { arn = "arn:aws:iam::985666609251:root" }
  }
}
mock_provider "random" {}

# Région de relève (VF-33) : mêmes simulations, ARN de ca-west-1.
mock_provider "aws" {
  alias = "releve"
  mock_resource "aws_kms_key" {
    defaults = { arn = "arn:aws:kms:ca-west-1:123456789012:key/essai" }
  }
  mock_resource "aws_db_instance" {
    defaults = { arn = "arn:aws:rds:ca-west-1:123456789012:db:essai-releve" }
  }
  mock_resource "aws_s3_bucket" {
    defaults = { arn = "arn:aws:s3:::essai-releve" }
  }
  mock_resource "aws_sns_topic" {
    defaults = { arn = "arn:aws:sns:ca-west-1:123456789012:essai-releve" }
  }
  mock_resource "aws_backup_vault" {
    defaults = { arn = "arn:aws:backup:ca-west-1:123456789012:backup-vault:essai-releve" }
  }
  mock_resource "aws_cloudwatch_log_group" {
    defaults = { arn = "arn:aws:logs:ca-west-1:123456789012:log-group:essai-releve" }
  }
  mock_data "aws_availability_zones" {
    defaults = { names = ["ca-west-1a", "ca-west-1b", "ca-west-1c"] }
  }
}

mock_provider "archive" {}

variables {
  organisme            = "donneur-ordre-demo"
  environnement        = "production"
  domaine              = "vinafood.example"
  certificat_arn       = "arn:aws:acm:ca-central-1:123456789012:certificate/essai"
  image_api            = "essai/api@sha256:aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
  image_web            = "essai/web@sha256:aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
  oidc_emetteur        = "https://identite.example/realms/vinafood"
  oidc_cles            = "https://identite.example/realms/vinafood/certs"
  releve_inter_regions = true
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
    condition     = aws_lb_listener.https.ssl_policy == "ELBSecurityPolicy-TLS13-1-2-2021-06"
    error_message = "TLS 1.2 et 1.3 seulement."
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

run "secrets_des_connecteurs_lus_a_chaud_sous_le_prefixe_de_l_environnement" {
  command = plan
  assert {
    condition = alltrue([for paire in ["VINAFOOD_ECHANGES_COFFRE=aws",
      "VINAFOOD_ECHANGES_COFFRE_PREFIXE=vinafood-donneur-ordre-demo-production/echanges",
    "VINAFOOD_ECHANGES_COFFRE_REGION=ca-central-1"] : contains([for e in local.environnement_api : "${e.name}=${e.value}"], paire)])
    error_message = "L'API lit les secrets des connecteurs à chaud dans Secrets Manager, sous le préfixe de l'environnement (ADR 0188)."
  }
  assert {
    condition = local.lecture_secrets_echanges.Resource == (
    "arn:aws:secretsmanager:ca-central-1:123456789012:secret:vinafood-donneur-ordre-demo-production/echanges/*")
    error_message = "La tâche de l'API ne lit que les secrets des connecteurs de son environnement."
  }
  assert {
    condition     = local.lecture_secrets_echanges.Action == ["secretsmanager:GetSecretValue"]
    error_message = "Lecture seule des secrets des connecteurs : ni liste, ni écriture."
  }
  assert {
    condition     = local.dechiffrement_secrets_echanges.StringEquals["kms:ViaService"] == "secretsmanager.ca-central-1.amazonaws.com"
    error_message = "La clé des secrets des connecteurs ne déchiffre qu'à travers Secrets Manager."
  }
  assert {
    condition     = aws_kms_key.secrets_echanges.enable_key_rotation
    error_message = "La clé des secrets des connecteurs tourne chaque année."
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

run "point_scim_limite_par_le_pare_feu" {
  command = plan
  assert {
    condition = anytrue([for regle in aws_wafv2_web_acl.web.rule : regle.name == "limite-scim"
      && regle.statement[0].rate_based_statement[0].limit < 2000
    && regle.statement[0].rate_based_statement[0].scope_down_statement[0].byte_match_statement[0].search_string == "/scim/v2/"])
    error_message = "Le point SCIM doit avoir sa propre limite, plus stricte que la limite générale (VF-26)."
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

# --- Relève inter-régions et supervision (VF-33, ADR 0110) ---

run "releve_base_repliquee_et_chiffree" {
  command = plan
  assert {
    condition     = length(aws_db_instance.releve) == 1 && aws_db_instance.releve[0].storage_encrypted
    error_message = "Production : une réplique chiffrée de la base dans la région de relève (ENF-14)."
  }
  assert {
    condition     = !aws_db_instance.releve[0].publicly_accessible && aws_db_instance.releve[0].deletion_protection
    error_message = "La réplique de relève n'est jamais publique et ne se supprime pas par mégarde en production."
  }
  assert {
    condition     = aws_db_instance.releve[0].multi_az && aws_db_instance.releve[0].backup_retention_period >= 7
    error_message = "Promue, la base de relève doit garder la haute disponibilité et la restauration à un instant donné."
  }
  assert {
    condition     = one([for p in aws_db_parameter_group.releve[0].parameter : p.value if p.name == "rds.force_ssl"]) == "1"
    error_message = "Les connexions à la base de relève doivent être en TLS."
  }
}

run "releve_documents_prives_et_replication_rtc" {
  command = plan
  assert {
    condition     = aws_s3_bucket_public_access_block.documents_releve[0].block_public_acls && aws_s3_bucket_public_access_block.documents_releve[0].restrict_public_buckets
    error_message = "Le seau des documents de relève refuse tout accès public."
  }
  assert {
    condition     = one(aws_s3_bucket_server_side_encryption_configuration.documents_releve[0].rule).apply_server_side_encryption_by_default[0].sse_algorithm == "aws:kms"
    error_message = "Documents de relève chiffrés par la clé de la région de relève."
  }
  assert {
    condition = alltrue([for r in aws_s3_bucket_replication_configuration.documents[0].rule :
      r.status == "Enabled" && r.destination[0].replication_time[0].status == "Enabled"
    && r.destination[0].replication_time[0].time[0].minutes == 15])
    error_message = "Les documents sont répliqués avec contrôle du délai (RTC, 15 min)."
  }
  assert {
    condition     = alltrue([for r in aws_s3_bucket_replication_configuration.documents[0].rule : r.source_selection_criteria[0].sse_kms_encrypted_objects[0].status == "Enabled"])
    error_message = "Les objets chiffrés par KMS doivent être répliqués, sinon aucun document ne le serait."
  }
}

run "releve_sauvegardes_copiees" {
  command = plan
  assert {
    condition     = alltrue([for r in aws_backup_plan.principal.rule : length(r.copy_action) == 1])
    error_message = "Chaque règle de sauvegarde copie son point de restauration dans le coffre de relève (EC-16)."
  }
  assert {
    condition     = length(aws_backup_vault_lock_configuration.releve) == 1
    error_message = "Production : coffre de relève verrouillé."
  }
}

run "releve_secrets_repliques" {
  command = plan
  assert {
    condition = alltrue([for s in [aws_secretsmanager_secret.db_application, aws_secretsmanager_secret.chiffrement,
      aws_secretsmanager_secret.session_locale, aws_secretsmanager_secret.annuaire_comptes_service] :
    length(s.replica) == 1 && one(s.replica).region == "ca-west-1"])
    error_message = "Les secrets de l'application sont répliqués dans la région de relève : la bascule les lit sans la région principale."
  }
}

run "releve_reseau_disjoint_de_la_production" {
  command = plan
  assert {
    condition     = aws_vpc.releve[0].cidr_block == "10.41.0.0/16" && length(aws_subnet.releve_applicatif) == 2
    error_message = "VPC de relève disjoint de la production, un sous-réseau applicatif par zone."
  }
}

run "recette_sans_releve_mais_avec_sonde" {
  command = plan
  variables {
    environnement        = "recette"
    releve_inter_regions = false
  }
  assert {
    condition     = length(aws_db_instance.releve) == 0 && length(aws_s3_bucket_replication_configuration.documents) == 0
    error_message = "Hors production, la relève est facultative."
  }
  assert {
    condition     = aws_synthetics_canary.disponibilite.run_config[0].environment_variables["URL_SONDE"] == "https://vinafood.example/sante"
    error_message = "La sonde de disponibilité existe dans tout environnement."
  }
}

run "production_sans_releve_refusee" {
  command = plan
  variables {
    releve_inter_regions = false
  }
  expect_failures = [var.releve_inter_regions]
}

run "region_de_releve_hors_canada_refusee" {
  command = plan
  variables {
    region_releve = "us-west-2"
  }
  expect_failures = [var.region_releve]
}

run "region_de_releve_identique_refusee" {
  command = plan
  variables {
    region_releve = "ca-central-1"
  }
  expect_failures = [var.region_releve]
}

run "supervision_slo_et_severites" {
  command = plan
  assert {
    condition     = aws_cloudwatch_metric_alarm.slo_erreurs_rapide.threshold == 1.44 && aws_cloudwatch_metric_alarm.slo_erreurs_lente.threshold == 0.6
    error_message = "Alarmes de consommation du budget d'erreurs du SLO 99,9 % : 14,4 × sur 1 h, 6 × sur 6 h."
  }
  assert {
    condition     = aws_synthetics_canary.disponibilite.schedule[0].expression == "rate(5 minutes)" && aws_cloudwatch_metric_alarm.sonde_disponibilite.treat_missing_data == "breaching"
    error_message = "Sonde toutes les 5 min ; une sonde muette déclenche l'alarme."
  }
  assert {
    condition     = aws_cloudwatch_metric_alarm.replique_retard[0].threshold < 300 && aws_cloudwatch_metric_alarm.replique_retard[0].treat_missing_data == "breaching"
    error_message = "Le retard de la réplique alerte avant le RPO de 5 min, et une réplique muette aussi."
  }
  assert {
    condition = alltrue([for a in concat([
      aws_cloudwatch_metric_alarm.slo_erreurs_rapide, aws_cloudwatch_metric_alarm.slo_erreurs_lente,
      aws_cloudwatch_metric_alarm.sonde_disponibilite, aws_cloudwatch_metric_alarm.web_5xx, aws_cloudwatch_metric_alarm.latence_p95,
      aws_cloudwatch_metric_alarm.web_cibles_saines, aws_cloudwatch_metric_alarm.base_cpu, aws_cloudwatch_metric_alarm.base_stockage,
      aws_cloudwatch_metric_alarm.base_memoire, aws_cloudwatch_metric_alarm.base_connexions,
      aws_cloudwatch_metric_alarm.base_latence_ecriture, aws_cloudwatch_metric_alarm.replique_retard[0]
    ], values(aws_cloudwatch_metric_alarm.api_saturation)) : can(regex("^S[1-4] — .*catalogue-alertes[.]md$", a.alarm_description))])
    error_message = "Chaque alarme nomme sa sévérité proposée (S1 à S4) et renvoie au catalogue des alertes."
  }
  assert {
    condition     = contains(aws_backup_vault_notifications.principal.backup_vault_events, "COPY_JOB_FAILED")
    error_message = "Un échec de copie vers la relève est une alerte (EC-16)."
  }
}

run "destinataires_abonnes_aux_deux_sujets" {
  command = plan
  variables {
    destinataires_alertes = [{ protocole = "https", adresse = "https://billetterie.example/sns" }]
  }
  assert {
    condition     = length(aws_sns_topic_subscription.alertes) == 1 && length(aws_sns_topic_subscription.alertes_releve) == 1
    error_message = "Chaque destinataire reçoit les alertes des deux régions."
  }
}

run "destinataire_en_http_refuse" {
  command = plan
  variables {
    destinataires_alertes = [{ protocole = "http", adresse = "http://billetterie.example/sns" }]
  }
  expect_failures = [var.destinataires_alertes]
}

run "retard_de_replique_au_dela_du_rpo_refuse" {
  command = plan
  variables {
    seuils_supervision = {
      latence_p95_secondes      = 0.8
      connexions_base           = 400
      memoire_base_libre_octets = 536870912
      latence_ecriture_secondes = 0.05
      retard_replique_secondes  = 600
      saturation_api_pourcent   = 85
    }
  }
  expect_failures = [var.seuils_supervision]
}

# Contrat de noms avec la racine de bascule (releve/donnees.tf), qui retrouve la veille par nom : la même liste littérale est
# vérifiée dans releve/tests/invariants.tftest.hcl.
run "noms_de_veille_attendus_par_la_bascule" {
  command = plan
  assert {
    condition = alltrue([
      aws_vpc.releve[0].tags["Name"] == "vinafood-donneur-ordre-demo-production-releve",
      aws_subnet.releve_public[1].tags["Name"] == "vinafood-donneur-ordre-demo-production-releve-public-1",
      aws_subnet.releve_applicatif[1].tags["Name"] == "vinafood-donneur-ordre-demo-production-releve-applicatif-1",
      aws_security_group.releve_taches[0].name == "vinafood-donneur-ordre-demo-production-releve-taches",
      aws_kms_alias.releve.name == "alias/vinafood-donneur-ordre-demo-production-releve",
      aws_db_instance.releve[0].identifier == "vinafood-donneur-ordre-demo-production-releve",
      aws_s3_bucket.documents_releve[0].bucket == "vinafood-donneur-ordre-demo-production-releve-documents",
      aws_sns_topic.alertes_releve.name == "vinafood-donneur-ordre-demo-production-alertes-releve",
      aws_secretsmanager_secret.db_application.name == "vinafood-donneur-ordre-demo-production/db-application",
      aws_secretsmanager_secret.chiffrement.name == "vinafood-donneur-ordre-demo-production/chiffrement",
      aws_secretsmanager_secret.session_locale.name == "vinafood-donneur-ordre-demo-production/session-locale",
      aws_secretsmanager_secret.annuaire_comptes_service.name == "vinafood-donneur-ordre-demo-production/annuaire-comptes-service",
    ])
    error_message = "Un nom de ressource de veille a changé : la racine de bascule ne la retrouverait plus (releve/donnees.tf)."
  }
}

run "pare_feu_de_reference_pour_la_releve" {
  command = plan
  assert {
    condition = alltrue([for nom, priorite in {
      AWSManagedRulesCommonRuleSet = 10, AWSManagedRulesKnownBadInputsRuleSet = 20, AWSManagedRulesSQLiRuleSet = 30,
      limite-connexion-locale      = 35, limite-scim = 36, limite-sorties-etablissement = 38, limite-par-adresse = 40
    } : anytrue([for r in aws_wafv2_web_acl.web.rule : r.name == nom && r.priority == priorite])])
    error_message = "Une règle du pare-feu a changé : reporter le changement dans releve/repartiteur.tf et dans les deux essais de parité."
  }
}

run "vpc_de_releve_identique_refuse" {
  command = plan
  variables {
    cidr_vpc_releve = "10.40.0.0/16"
  }
  expect_failures = [var.cidr_vpc_releve]
}

run "echec_de_replication_des_documents_en_alarme" {
  command = plan
  assert {
    condition     = length(aws_cloudwatch_metric_alarm.replication_documents) == 1 && can(regex("^S3 — ", aws_cloudwatch_metric_alarm.replication_documents[0].alarm_description))
    error_message = "Un échec de réplication des documents vers la relève est une alerte (EC-16)."
  }
}

# --- Journaux d'accès et images (VF-82, ADR 0200) ---

run "journaux_d_acces_conserves_365_jours_et_livrables" {
  command = plan
  # La politique dépend des ARN des seaux, inconnus au plan sans valeurs fixées dès le plan.
  override_resource {
    target          = aws_s3_bucket.journaux_acces
    override_during = plan
    values          = { arn = "arn:aws:s3:::essai-journaux" }
  }
  override_resource {
    target          = aws_s3_bucket.documents
    override_during = plan
    values          = { arn = "arn:aws:s3:::essai-documents" }
  }
  assert {
    condition = alltrue([
      one([for r in aws_s3_bucket_lifecycle_configuration.journaux_acces.rule : r.expiration[0].days if r.id == "conservation-des-journaux"]) == 365,
      aws_cloudwatch_log_group.application.retention_in_days == 365,
      aws_cloudwatch_log_group.flux_reseau.retention_in_days == 365,
    ])
    error_message = "Journaux d'accès, de l'application et du réseau : 365 jours (INF-05, lieux des données)."
  }
  assert {
    condition = alltrue([
      one([for r in aws_s3_bucket_lifecycle_configuration.journaux_acces.rule : r.noncurrent_version_expiration[0].noncurrent_days if r.id == "conservation-des-journaux"]) == 1,
      anytrue([for r in aws_s3_bucket_lifecycle_configuration.journaux_acces.rule : r.expiration[0].expired_object_delete_marker == true]),
    ])
    error_message = "Seau versionné : une version expirée ne doit pas survivre au-delà du lendemain, ni son marqueur."
  }
  assert {
    condition     = one(aws_s3_bucket_server_side_encryption_configuration.journaux_acces.rule).apply_server_side_encryption_by_default[0].sse_algorithm == "AES256"
    error_message = "L'ALB et la journalisation S3 ne livrent qu'à un seau SSE-S3."
  }
  assert {
    condition = alltrue([
      strcontains(aws_s3_bucket_policy.journaux_acces.policy, "arn:aws:iam::985666609251:root"),
      strcontains(aws_s3_bucket_policy.journaux_acces.policy, "/alb/AWSLogs/123456789012/*"),
      strcontains(aws_s3_bucket_policy.journaux_acces.policy, "logging.s3.amazonaws.com"),
      strcontains(aws_s3_bucket_policy.journaux_acces.policy, "aws:SecureTransport"),
    ])
    error_message = "Le seau des journaux d'accès autorise la livraison de l'ALB et de la journalisation S3, en TLS seulement."
  }
}

run "image_de_l_api_par_etiquette_refusee" {
  command = plan
  variables {
    image_api = "essai/api:1"
  }
  expect_failures = [var.image_api]
}

run "image_du_client_web_sans_empreinte_refusee" {
  command = plan
  variables {
    image_web = "essai/web@sha256:a-remplacer"
  }
  expect_failures = [var.image_web]
}
