/**
 * Alertes du site de relève une fois basculé : même catalogue, même sujet que la veille (« alertes-releve »), donc mêmes
 * destinataires. La sonde de disponibilité de la racine principale suit le domaine et voit la relève après le changement de CNAME.
 */
locals {
  catalogue_alertes = "Catalogue : docs/exploitation/catalogue-alertes.md"
  alertes           = [data.aws_sns_topic.alertes.arn]
}

resource "aws_cloudwatch_metric_alarm" "web_cibles_saines" {
  alarm_name          = "${local.prefixe_releve}-web-cibles-saines"
  alarm_description   = "S1 — Relève : aucune instance saine derrière le répartiteur. ${local.catalogue_alertes}"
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

resource "aws_cloudwatch_metric_alarm" "web_5xx" {
  alarm_name          = "${local.prefixe_releve}-web-5xx"
  alarm_description   = "S3 — Relève : plus de 10 réponses 5xx en 5 min. ${local.catalogue_alertes}"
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

resource "aws_cloudwatch_metric_alarm" "base_cpu" {
  alarm_name          = "${local.prefixe_releve}-base-cpu"
  alarm_description   = "S3 — Relève : processeur de la base au-dessus de 80 % pendant 15 min. ${local.catalogue_alertes}"
  namespace           = "AWS/RDS"
  metric_name         = "CPUUtilization"
  dimensions          = { DBInstanceIdentifier = data.aws_db_instance.releve.db_instance_identifier }
  statistic           = "Average"
  period              = 300
  evaluation_periods  = 3
  threshold           = 80
  comparison_operator = "GreaterThanThreshold"
  alarm_actions       = local.alertes
  ok_actions          = local.alertes
}

resource "aws_cloudwatch_metric_alarm" "base_stockage" {
  alarm_name          = "${local.prefixe_releve}-base-stockage"
  alarm_description   = "S2 — Relève : moins de 5 Gio libres sur la base. ${local.catalogue_alertes}"
  namespace           = "AWS/RDS"
  metric_name         = "FreeStorageSpace"
  dimensions          = { DBInstanceIdentifier = data.aws_db_instance.releve.db_instance_identifier }
  statistic           = "Minimum"
  period              = 300
  evaluation_periods  = 1
  threshold           = 5 * 1024 * 1024 * 1024
  comparison_operator = "LessThanThreshold"
  alarm_actions       = local.alertes
  ok_actions          = local.alertes
}
