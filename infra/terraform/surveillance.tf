/**
 * Supervision et alertes d'exploitation (VF-33 ; ENF-13, ENF-17). Chaque alarme nomme la sévérité proposée (S1 à S4,
 * docs/exploitation/procedure-severites.md) et renvoie au catalogue des alertes (docs/exploitation/catalogue-alertes.md) ;
 * elle notifie à l'alarme et au retour à la normale, ce qui ouvre puis documente le billet.
 *
 * Deux sujets : « alertes » dans la région principale, « alertes-releve » dans la région de relève (une alarme ne publie que
 * dans sa région). Les mêmes destinataires sont abonnés aux deux ; ils viennent de var.destinataires_alertes, fixée hors dépôt.
 */
locals {
  catalogue_alertes = "Catalogue : docs/exploitation/catalogue-alertes.md"
  alertes           = [aws_sns_topic.alertes.arn]
  alertes_releve    = [aws_sns_topic.alertes_releve.arn]
  # Le nombre de destinataires n'est pas un secret ; leurs adresses le restent.
  nombre_destinataires = nonsensitive(length(var.destinataires_alertes))
  # Budget d'erreurs du SLO de disponibilité (99,9 %) : 0,1 % des requêtes. Taux de consommation de la méthode multi-fenêtres :
  # 14,4 sur 1 h (2 % du budget mensuel) et 6 sur 6 h (5 %).
  budget_erreurs_pourcent = 0.1
}

# --- Sujets et destinataires ---

resource "aws_sns_topic" "alertes" {
  name              = "${local.prefixe}-alertes"
  kms_master_key_id = aws_kms_key.principale.arn
}

resource "aws_sns_topic" "alertes_releve" {
  provider          = aws.releve
  name              = "${local.prefixe}-alertes-releve"
  kms_master_key_id = aws_kms_key.releve.arn
}

data "aws_iam_policy_document" "publication_alertes" {
  for_each = { principale = aws_sns_topic.alertes.arn, releve = aws_sns_topic.alertes_releve.arn }
  statement {
    sid       = "Proprietaire"
    actions   = ["SNS:GetTopicAttributes", "SNS:SetTopicAttributes", "SNS:Subscribe", "SNS:ListSubscriptionsByTopic", "SNS:Publish"]
    resources = [each.value]
    principals {
      type        = "AWS"
      identifiers = ["arn:aws:iam::${data.aws_caller_identity.courant.account_id}:root"]
    }
  }
  statement {
    sid       = "EmetteursDesAlertes"
    actions   = ["SNS:Publish"]
    resources = [each.value]
    principals {
      type        = "Service"
      identifiers = local.emetteurs_alertes
    }
    condition {
      test     = "StringEquals"
      variable = "aws:SourceAccount"
      values   = [data.aws_caller_identity.courant.account_id]
    }
  }
}

resource "aws_sns_topic_policy" "alertes" {
  arn    = aws_sns_topic.alertes.arn
  policy = data.aws_iam_policy_document.publication_alertes["principale"].json
}

resource "aws_sns_topic_policy" "alertes_releve" {
  provider = aws.releve
  arn      = aws_sns_topic.alertes_releve.arn
  policy   = data.aws_iam_policy_document.publication_alertes["releve"].json
}

resource "aws_sns_topic_subscription" "alertes" {
  count     = local.nombre_destinataires
  topic_arn = aws_sns_topic.alertes.arn
  protocol  = var.destinataires_alertes[count.index].protocole
  endpoint  = var.destinataires_alertes[count.index].adresse
}

resource "aws_sns_topic_subscription" "alertes_releve" {
  count     = local.nombre_destinataires
  provider  = aws.releve
  topic_arn = aws_sns_topic.alertes_releve.arn
  protocol  = var.destinataires_alertes[count.index].protocole
  endpoint  = var.destinataires_alertes[count.index].adresse
}

# --- Disponibilité : SLO et sonde synthétique ---

resource "aws_cloudwatch_metric_alarm" "slo_erreurs_rapide" {
  alarm_name          = "${local.prefixe}-slo-erreurs-rapide"
  alarm_description   = "S2 — Le budget d'erreurs du SLO 99,9 % se consomme 14,4 fois trop vite (> 1,44 % de 5xx sur 1 h). ${local.catalogue_alertes}"
  comparison_operator = "GreaterThanThreshold"
  evaluation_periods  = 1
  threshold           = 14.4 * local.budget_erreurs_pourcent
  treat_missing_data  = "notBreaching"
  alarm_actions       = local.alertes
  ok_actions          = local.alertes

  metric_query {
    id          = "taux"
    expression  = "IF(requetes > 0, 100 * (FILL(erreurs_cibles, 0) + FILL(erreurs_repartiteur, 0)) / requetes, 0)"
    label       = "Part des requêtes en erreur serveur (%)"
    return_data = true
  }
  dynamic "metric_query" {
    for_each = { requetes = "RequestCount", erreurs_cibles = "HTTPCode_Target_5XX_Count", erreurs_repartiteur = "HTTPCode_ELB_5XX_Count" }
    content {
      id = metric_query.key
      metric {
        namespace   = "AWS/ApplicationELB"
        metric_name = metric_query.value
        dimensions  = { LoadBalancer = aws_lb.web.arn_suffix }
        period      = 3600
        stat        = "Sum"
      }
    }
  }
}

resource "aws_cloudwatch_metric_alarm" "slo_erreurs_lente" {
  alarm_name          = "${local.prefixe}-slo-erreurs-lente"
  alarm_description   = "S3 — Le budget d'erreurs du SLO 99,9 % se consomme 6 fois trop vite (> 0,6 % de 5xx sur 6 h). ${local.catalogue_alertes}"
  comparison_operator = "GreaterThanThreshold"
  evaluation_periods  = 1
  threshold           = 6 * local.budget_erreurs_pourcent
  treat_missing_data  = "notBreaching"
  alarm_actions       = local.alertes
  ok_actions          = local.alertes

  metric_query {
    id          = "taux"
    expression  = "IF(requetes > 0, 100 * (FILL(erreurs_cibles, 0) + FILL(erreurs_repartiteur, 0)) / requetes, 0)"
    label       = "Part des requêtes en erreur serveur (%)"
    return_data = true
  }
  dynamic "metric_query" {
    for_each = { requetes = "RequestCount", erreurs_cibles = "HTTPCode_Target_5XX_Count", erreurs_repartiteur = "HTTPCode_ELB_5XX_Count" }
    content {
      id = metric_query.key
      metric {
        namespace   = "AWS/ApplicationELB"
        metric_name = metric_query.value
        dimensions  = { LoadBalancer = aws_lb.web.arn_suffix }
        period      = 21600
        stat        = "Sum"
      }
    }
  }
}

# Sonde depuis la région de relève : artefacts chiffrés par la clé de relève, conservés 31 jours au plus.
resource "aws_s3_bucket" "sonde" {
  provider      = aws.releve
  bucket        = "${local.prefixe}-sonde"
  force_destroy = true
}

resource "aws_s3_bucket_public_access_block" "sonde" {
  provider                = aws.releve
  bucket                  = aws_s3_bucket.sonde.id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

resource "aws_s3_bucket_server_side_encryption_configuration" "sonde" {
  provider = aws.releve
  bucket   = aws_s3_bucket.sonde.id
  rule {
    apply_server_side_encryption_by_default {
      sse_algorithm     = "aws:kms"
      kms_master_key_id = aws_kms_key.releve.arn
    }
  }
}

resource "aws_s3_bucket_lifecycle_configuration" "sonde" {
  provider = aws.releve
  bucket   = aws_s3_bucket.sonde.id
  rule {
    id     = "expiration"
    status = "Enabled"
    filter {}
    expiration {
      days = 31
    }
  }
}

resource "aws_iam_role" "sonde" {
  name = "${local.prefixe}-sonde"
  assume_role_policy = jsonencode({
    Version   = "2012-10-17"
    Statement = [{ Effect = "Allow", Principal = { Service = "lambda.amazonaws.com" }, Action = "sts:AssumeRole" }]
  })
}

resource "aws_iam_role_policy" "sonde" {
  name = "sonde-disponibilite"
  role = aws_iam_role.sonde.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      { Effect = "Allow", Action = ["s3:PutObject", "s3:GetBucketLocation"], Resource = [aws_s3_bucket.sonde.arn, "${aws_s3_bucket.sonde.arn}/*"] },
      { Effect = "Allow", Action = ["s3:ListAllMyBuckets"], Resource = "*" },
      {
        Effect   = "Allow"
        Action   = ["logs:CreateLogGroup", "logs:CreateLogStream", "logs:PutLogEvents"]
        Resource = "arn:aws:logs:${var.region_releve}:${data.aws_caller_identity.courant.account_id}:log-group:/aws/lambda/cwsyn-*"
      },
      {
        Effect    = "Allow"
        Action    = ["cloudwatch:PutMetricData"]
        Resource  = "*"
        Condition = { StringEquals = { "cloudwatch:namespace" = "CloudWatchSynthetics" } }
      },
      { Effect = "Allow", Action = ["kms:GenerateDataKey", "kms:Decrypt"], Resource = [aws_kms_key.releve.arn] }
    ]
  })
}

data "archive_file" "sonde" {
  type        = "zip"
  output_path = "${path.module}/.terraform/sonde-disponibilite.zip"
  source {
    content  = file("${path.module}/sonde/sonde-disponibilite.js")
    filename = "nodejs/node_modules/sonde-disponibilite.js"
  }
}

resource "aws_synthetics_canary" "disponibilite" {
  provider = aws.releve
  # 21 caractères au plus : un suffixe tiré du préfixe évite les collisions entre organismes d'un même compte.
  name                 = "${substr("vf-${var.environnement}-${var.organisme}", 0, 14)}-${substr(sha1(local.prefixe), 0, 6)}"
  artifact_s3_location = "s3://${aws_s3_bucket.sonde.bucket}/"
  execution_role_arn   = aws_iam_role.sonde.arn
  handler              = "sonde-disponibilite.handler"
  zip_file             = data.archive_file.sonde.output_path
  runtime_version      = "syn-nodejs-puppeteer-9.1"
  start_canary         = true

  success_retention_period = 7
  failure_retention_period = 31

  schedule {
    expression = "rate(5 minutes)"
  }
  run_config {
    timeout_in_seconds    = 60
    environment_variables = { URL_SONDE = "https://${var.domaine}/sante" }
  }
  artifact_config {
    s3_encryption {
      encryption_mode = "SSE_KMS"
      kms_key_arn     = aws_kms_key.releve.arn
    }
  }
}

resource "aws_cloudwatch_metric_alarm" "sonde_disponibilite" {
  provider            = aws.releve
  alarm_name          = "${local.prefixe}-sonde-disponibilite"
  alarm_description   = "S1 — Le site ne répond pas à la sonde externe (2 échecs sur 3 passages de 5 min). ${local.catalogue_alertes}"
  namespace           = "CloudWatchSynthetics"
  metric_name         = "SuccessPercent"
  dimensions          = { CanaryName = aws_synthetics_canary.disponibilite.name }
  statistic           = "Average"
  period              = 300
  evaluation_periods  = 3
  datapoints_to_alarm = 2
  threshold           = 100
  comparison_operator = "LessThanThreshold"
  treat_missing_data  = "breaching"
  alarm_actions       = local.alertes_releve
  ok_actions          = local.alertes_releve
}

# --- Répartiteur et API ---

resource "aws_cloudwatch_metric_alarm" "web_5xx" {
  alarm_name          = "${local.prefixe}-web-5xx"
  alarm_description   = "S3 — Plus de 10 réponses 5xx en 5 min. ${local.catalogue_alertes}"
  namespace           = "AWS/ApplicationELB"
  metric_name         = "HTTPCode_Target_5XX_Count"
  dimensions          = { LoadBalancer = aws_lb.web.arn_suffix }
  statistic           = "Sum"
  period              = 300
  evaluation_periods  = 1
  threshold           = 10
  comparison_operator = "GreaterThanThreshold"
  treat_missing_data  = "notBreaching"
  alarm_actions       = local.alertes
  ok_actions          = local.alertes
}

resource "aws_cloudwatch_metric_alarm" "latence_p95" {
  alarm_name          = "${local.prefixe}-latence-p95"
  alarm_description   = "S3 — Le 95e centile du temps de réponse dépasse ${var.seuils_supervision.latence_p95_secondes} s pendant 15 min (ENF-12). ${local.catalogue_alertes}"
  namespace           = "AWS/ApplicationELB"
  metric_name         = "TargetResponseTime"
  dimensions          = { LoadBalancer = aws_lb.web.arn_suffix }
  extended_statistic  = "p95"
  period              = 300
  evaluation_periods  = 3
  threshold           = var.seuils_supervision.latence_p95_secondes
  comparison_operator = "GreaterThanThreshold"
  treat_missing_data  = "notBreaching"
  alarm_actions       = local.alertes
  ok_actions          = local.alertes
}

resource "aws_cloudwatch_metric_alarm" "web_cibles_saines" {
  alarm_name          = "${local.prefixe}-web-cibles-saines"
  alarm_description   = "S1 — Aucune instance saine derrière le répartiteur : le service est interrompu. ${local.catalogue_alertes}"
  namespace           = "AWS/ApplicationELB"
  metric_name         = "HealthyHostCount"
  dimensions          = { LoadBalancer = aws_lb.web.arn_suffix, TargetGroup = aws_lb_target_group.web.arn_suffix }
  statistic           = "Minimum"
  period              = 60
  evaluation_periods  = 3
  threshold           = 1
  comparison_operator = "LessThanThreshold"
  alarm_actions       = local.alertes
  ok_actions          = local.alertes
}

resource "aws_cloudwatch_metric_alarm" "mllp_cibles_saines" {
  alarm_name          = "${local.prefixe}-mllp-cibles-saines"
  alarm_description   = "S3 — Aucune cible saine sur le récepteur MLLP hérité du socle. ${local.catalogue_alertes}"
  namespace           = "AWS/NetworkELB"
  metric_name         = "HealthyHostCount"
  dimensions          = { LoadBalancer = aws_lb.mllp.arn_suffix, TargetGroup = aws_lb_target_group.mllp.arn_suffix }
  statistic           = "Minimum"
  period              = 60
  evaluation_periods  = 3
  threshold           = 1
  comparison_operator = "LessThanThreshold"
  alarm_actions       = local.alertes
  ok_actions          = local.alertes
}

resource "aws_cloudwatch_metric_alarm" "api_saturation" {
  for_each            = { cpu = "CPUUtilization", memoire = "MemoryUtilization" }
  alarm_name          = "${local.prefixe}-api-${each.key}"
  alarm_description   = "S3 — Le service api dépasse ${var.seuils_supervision.saturation_api_pourcent} % (${each.value}) pendant 15 min. ${local.catalogue_alertes}"
  namespace           = "AWS/ECS"
  metric_name         = each.value
  dimensions          = { ClusterName = aws_ecs_cluster.principal.name, ServiceName = aws_ecs_service.api.name }
  statistic           = "Average"
  period              = 300
  evaluation_periods  = 3
  threshold           = var.seuils_supervision.saturation_api_pourcent
  comparison_operator = "GreaterThanThreshold"
  alarm_actions       = local.alertes
  ok_actions          = local.alertes
}

# --- Base de données : saturation ---

resource "aws_cloudwatch_metric_alarm" "base_cpu" {
  alarm_name          = "${local.prefixe}-base-cpu"
  alarm_description   = "S3 — Processeur de la base au-dessus de 80 % pendant 15 min. ${local.catalogue_alertes}"
  namespace           = "AWS/RDS"
  metric_name         = "CPUUtilization"
  dimensions          = { DBInstanceIdentifier = aws_db_instance.principale.identifier }
  statistic           = "Average"
  period              = 300
  evaluation_periods  = 3
  threshold           = 80
  comparison_operator = "GreaterThanThreshold"
  alarm_actions       = local.alertes
  ok_actions          = local.alertes
}

resource "aws_cloudwatch_metric_alarm" "base_stockage" {
  alarm_name          = "${local.prefixe}-base-stockage"
  alarm_description   = "S2 — Moins de 5 Gio libres sur la base : les écritures s'arrêteront. ${local.catalogue_alertes}"
  namespace           = "AWS/RDS"
  metric_name         = "FreeStorageSpace"
  dimensions          = { DBInstanceIdentifier = aws_db_instance.principale.identifier }
  statistic           = "Minimum"
  period              = 300
  evaluation_periods  = 1
  threshold           = 5 * 1024 * 1024 * 1024
  comparison_operator = "LessThanThreshold"
  alarm_actions       = local.alertes
  ok_actions          = local.alertes
}

resource "aws_cloudwatch_metric_alarm" "base_memoire" {
  alarm_name          = "${local.prefixe}-base-memoire"
  alarm_description   = "S3 — Mémoire libre de la base sous le seuil pendant 15 min. ${local.catalogue_alertes}"
  namespace           = "AWS/RDS"
  metric_name         = "FreeableMemory"
  dimensions          = { DBInstanceIdentifier = aws_db_instance.principale.identifier }
  statistic           = "Minimum"
  period              = 300
  evaluation_periods  = 3
  threshold           = var.seuils_supervision.memoire_base_libre_octets
  comparison_operator = "LessThanThreshold"
  alarm_actions       = local.alertes
  ok_actions          = local.alertes
}

resource "aws_cloudwatch_metric_alarm" "base_connexions" {
  alarm_name          = "${local.prefixe}-base-connexions"
  alarm_description   = "S3 — Connexions à la base au-dessus de ${var.seuils_supervision.connexions_base} pendant 10 min. ${local.catalogue_alertes}"
  namespace           = "AWS/RDS"
  metric_name         = "DatabaseConnections"
  dimensions          = { DBInstanceIdentifier = aws_db_instance.principale.identifier }
  statistic           = "Maximum"
  period              = 300
  evaluation_periods  = 2
  threshold           = var.seuils_supervision.connexions_base
  comparison_operator = "GreaterThanThreshold"
  alarm_actions       = local.alertes
  ok_actions          = local.alertes
}

resource "aws_cloudwatch_metric_alarm" "base_latence_ecriture" {
  alarm_name          = "${local.prefixe}-base-latence-ecriture"
  alarm_description   = "S3 — Latence d'écriture de la base au-dessus de ${var.seuils_supervision.latence_ecriture_secondes} s pendant 15 min. ${local.catalogue_alertes}"
  namespace           = "AWS/RDS"
  metric_name         = "WriteLatency"
  dimensions          = { DBInstanceIdentifier = aws_db_instance.principale.identifier }
  statistic           = "Average"
  period              = 300
  evaluation_periods  = 3
  threshold           = var.seuils_supervision.latence_ecriture_secondes
  comparison_operator = "GreaterThanThreshold"
  alarm_actions       = local.alertes
  ok_actions          = local.alertes
}

resource "aws_db_event_subscription" "base" {
  name             = "${local.prefixe}-base"
  sns_topic        = aws_sns_topic.alertes.arn
  source_type      = "db-instance"
  source_ids       = [aws_db_instance.principale.identifier]
  event_categories = ["availability", "failover", "failure", "low storage", "recovery"]
}

# --- Relève : retard de la réplique (menace sur le RPO) et événements ---

resource "aws_cloudwatch_metric_alarm" "replique_retard" {
  count               = local.releve_active ? 1 : 0
  provider            = aws.releve
  alarm_name          = "${local.prefixe}-replique-retard"
  alarm_description   = "S2 — La réplique de relève a plus de ${var.seuils_supervision.retard_replique_secondes} s de retard : le RPO de 5 min est menacé. ${local.catalogue_alertes}"
  namespace           = "AWS/RDS"
  metric_name         = "ReplicaLag"
  dimensions          = { DBInstanceIdentifier = aws_db_instance.releve[0].identifier }
  statistic           = "Maximum"
  period              = 60
  evaluation_periods  = 3
  threshold           = var.seuils_supervision.retard_replique_secondes
  comparison_operator = "GreaterThanThreshold"
  # Une réplique muette est une réplique arrêtée : l'absence de mesure déclenche l'alarme.
  treat_missing_data = "breaching"
  alarm_actions      = local.alertes_releve
  ok_actions         = local.alertes_releve
}

resource "aws_cloudwatch_metric_alarm" "replication_documents" {
  count               = local.releve_active ? 1 : 0
  alarm_name          = "${local.prefixe}-replication-documents"
  alarm_description   = "S3 — Des documents n'ont pas été répliqués vers la région de relève. ${local.catalogue_alertes}"
  namespace           = "AWS/S3"
  metric_name         = "OperationsFailedReplication"
  dimensions          = { SourceBucket = aws_s3_bucket.documents.bucket, DestinationBucket = aws_s3_bucket.documents_releve[0].bucket, RuleId = "releve" }
  statistic           = "Sum"
  period              = 300
  evaluation_periods  = 1
  threshold           = 0
  comparison_operator = "GreaterThanThreshold"
  treat_missing_data  = "notBreaching"
  alarm_actions       = local.alertes
  ok_actions          = local.alertes
}

resource "aws_db_event_subscription" "releve" {
  count            = local.releve_active ? 1 : 0
  provider         = aws.releve
  name             = "${local.prefixe_releve}-base"
  sns_topic        = aws_sns_topic.alertes_releve.arn
  source_type      = "db-instance"
  source_ids       = [aws_db_instance.releve[0].identifier]
  event_categories = ["availability", "failover", "failure", "low storage", "read replica", "recovery"]
}

# --- Tableau de bord ---

locals {
  # Les widgets de relève n'existent que si la relève est active.
  widgets_releve = [for widget in [{
    type   = "metric"
    width  = 12
    height = 6
    properties = {
      title   = "Relève : retard de la réplique (s)"
      region  = var.region_releve
      view    = "timeSeries"
      metrics = [["AWS/RDS", "ReplicaLag", "DBInstanceIdentifier", local.prefixe_releve, { stat = "Maximum" }]]
      annotations = {
        horizontal = [{ label = "RPO", value = 300 }, { label = "Alarme", value = var.seuils_supervision.retard_replique_secondes }]
      }
    }
    }, {
    type   = "metric"
    width  = 12
    height = 6
    properties = {
      title  = "Relève : réplication des documents (délai en s, échecs)"
      region = var.region
      view   = "timeSeries"
      metrics = [
        ["AWS/S3", "ReplicationLatency", "SourceBucket", aws_s3_bucket.documents.bucket, "DestinationBucket", "${local.prefixe_releve}-documents", "RuleId", "releve", { stat = "Maximum" }],
        [".", "OperationsFailedReplication", ".", ".", ".", ".", ".", ".", { stat = "Sum", yAxis = "right" }]
      ]
    }
  }] : widget if local.releve_active]
}

resource "aws_cloudwatch_dashboard" "exploitation" {
  dashboard_name = "${local.prefixe}-exploitation"
  dashboard_body = jsonencode({
    widgets = concat([
      {
        type   = "metric"
        width  = 12
        height = 6
        properties = {
          title   = "Disponibilité synthétique (sonde depuis ${var.region_releve}, %)"
          region  = var.region_releve
          view    = "timeSeries"
          metrics = [["CloudWatchSynthetics", "SuccessPercent", "CanaryName", aws_synthetics_canary.disponibilite.name, { stat = "Average" }]]
          yAxis   = { left = { min = 0, max = 100 } }
        }
      },
      {
        type   = "metric"
        width  = 12
        height = 6
        properties = {
          title  = "Requêtes et erreurs serveur"
          region = var.region
          view   = "timeSeries"
          stat   = "Sum"
          metrics = [
            ["AWS/ApplicationELB", "RequestCount", "LoadBalancer", aws_lb.web.arn_suffix],
            [".", "HTTPCode_Target_5XX_Count", ".", "."],
            [".", "HTTPCode_ELB_5XX_Count", ".", "."]
          ]
        }
      },
      {
        type   = "metric"
        width  = 12
        height = 6
        properties = {
          title  = "Latence (s) : p50, p95, p99"
          region = var.region
          view   = "timeSeries"
          metrics = [
            ["AWS/ApplicationELB", "TargetResponseTime", "LoadBalancer", aws_lb.web.arn_suffix, { stat = "p50" }],
            ["...", { stat = "p95" }],
            ["...", { stat = "p99" }]
          ]
          annotations = { horizontal = [{ label = "SLO p95", value = var.seuils_supervision.latence_p95_secondes }] }
        }
      },
      {
        type   = "metric"
        width  = 12
        height = 6
        properties = {
          title  = "Saturation de l'API (%)"
          region = var.region
          view   = "timeSeries"
          metrics = [
            ["AWS/ECS", "CPUUtilization", "ClusterName", aws_ecs_cluster.principal.name, "ServiceName", aws_ecs_service.api.name],
            [".", "MemoryUtilization", ".", ".", ".", "."]
          ]
        }
      },
      {
        type   = "metric"
        width  = 12
        height = 6
        properties = {
          title  = "Base : processeur (%) et connexions"
          region = var.region
          view   = "timeSeries"
          metrics = [
            ["AWS/RDS", "CPUUtilization", "DBInstanceIdentifier", aws_db_instance.principale.identifier],
            [".", "DatabaseConnections", ".", ".", { yAxis = "right" }]
          ]
        }
      },
      {
        type   = "metric"
        width  = 12
        height = 6
        properties = {
          title  = "Base : stockage et mémoire libres (octets), latence d'écriture (s)"
          region = var.region
          view   = "timeSeries"
          metrics = [
            ["AWS/RDS", "FreeStorageSpace", "DBInstanceIdentifier", aws_db_instance.principale.identifier],
            [".", "FreeableMemory", ".", "."],
            [".", "WriteLatency", ".", ".", { yAxis = "right" }]
          ]
        }
      },
      {
        type   = "alarm"
        width  = 24
        height = 4
        properties = {
          title = "État des alarmes (région principale)"
          alarms = concat(
            [
              aws_cloudwatch_metric_alarm.slo_erreurs_rapide.arn,
              aws_cloudwatch_metric_alarm.slo_erreurs_lente.arn,
              aws_cloudwatch_metric_alarm.web_cibles_saines.arn,
              aws_cloudwatch_metric_alarm.web_5xx.arn,
              aws_cloudwatch_metric_alarm.latence_p95.arn,
              aws_cloudwatch_metric_alarm.base_cpu.arn,
              aws_cloudwatch_metric_alarm.base_stockage.arn,
              aws_cloudwatch_metric_alarm.base_memoire.arn,
              aws_cloudwatch_metric_alarm.base_connexions.arn,
              aws_cloudwatch_metric_alarm.base_latence_ecriture.arn,
            ],
            [for alarme in aws_cloudwatch_metric_alarm.api_saturation : alarme.arn]
          )
        }
      }
    ], local.widgets_releve)
  })
}
