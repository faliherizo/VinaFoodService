/**
 * Alertes d'exploitation (DV-3.x, niveaux de service) : base, tâches, répartiteur. Destinataires abonnés hors Terraform
 * (courriel de l'astreinte), pour ne pas inscrire d'adresse dans le dépôt.
 */
resource "aws_sns_topic" "alertes" {
  name              = "${local.prefixe}-alertes"
  kms_master_key_id = aws_kms_key.principale.arn
}

resource "aws_cloudwatch_metric_alarm" "base_cpu" {
  alarm_name          = "${local.prefixe}-base-cpu"
  namespace           = "AWS/RDS"
  metric_name         = "CPUUtilization"
  dimensions          = { DBInstanceIdentifier = aws_db_instance.principale.identifier }
  statistic           = "Average"
  period              = 300
  evaluation_periods  = 3
  threshold           = 80
  comparison_operator = "GreaterThanThreshold"
  alarm_actions       = [aws_sns_topic.alertes.arn]
}

resource "aws_cloudwatch_metric_alarm" "base_stockage" {
  alarm_name          = "${local.prefixe}-base-stockage"
  namespace           = "AWS/RDS"
  metric_name         = "FreeStorageSpace"
  dimensions          = { DBInstanceIdentifier = aws_db_instance.principale.identifier }
  statistic           = "Minimum"
  period              = 300
  evaluation_periods  = 1
  threshold           = 5 * 1024 * 1024 * 1024
  comparison_operator = "LessThanThreshold"
  alarm_actions       = [aws_sns_topic.alertes.arn]
}

resource "aws_cloudwatch_metric_alarm" "web_5xx" {
  alarm_name          = "${local.prefixe}-web-5xx"
  namespace           = "AWS/ApplicationELB"
  metric_name         = "HTTPCode_Target_5XX_Count"
  dimensions          = { LoadBalancer = aws_lb.web.arn_suffix }
  statistic           = "Sum"
  period              = 300
  evaluation_periods  = 1
  threshold           = 10
  comparison_operator = "GreaterThanThreshold"
  treat_missing_data  = "notBreaching"
  alarm_actions       = [aws_sns_topic.alertes.arn]
}

resource "aws_cloudwatch_metric_alarm" "web_cibles_saines" {
  alarm_name          = "${local.prefixe}-web-cibles-saines"
  namespace           = "AWS/ApplicationELB"
  metric_name         = "HealthyHostCount"
  dimensions          = { LoadBalancer = aws_lb.web.arn_suffix, TargetGroup = aws_lb_target_group.web.arn_suffix }
  statistic           = "Minimum"
  period              = 60
  evaluation_periods  = 3
  threshold           = 1
  comparison_operator = "LessThanThreshold"
  alarm_actions       = [aws_sns_topic.alertes.arn]
}

resource "aws_cloudwatch_metric_alarm" "mllp_cibles_saines" {
  alarm_name          = "${local.prefixe}-mllp-cibles-saines"
  namespace           = "AWS/NetworkELB"
  metric_name         = "HealthyHostCount"
  dimensions          = { LoadBalancer = aws_lb.mllp.arn_suffix, TargetGroup = aws_lb_target_group.mllp.arn_suffix }
  statistic           = "Minimum"
  period              = 60
  evaluation_periods  = 3
  threshold           = 1
  comparison_operator = "LessThanThreshold"
  alarm_actions       = [aws_sns_topic.alertes.arn]
}
