/**
 * Sauvegardes (RPO 5 min par la restauration à un instant donné de RDS ; RTO 4 h) : coffre AWS Backup chiffré, verrouillé
 * en production (une sauvegarde ne se supprime pas avant son terme, même par un administrateur), dans la région principale.
 * Relève (VF-33, EC-16) : chaque point de restauration est copié dans le coffre de la région de relève, avec la même rétention.
 */
resource "aws_backup_vault" "principal" {
  name        = local.prefixe
  kms_key_arn = aws_kms_key.principale.arn
}

resource "aws_backup_vault_lock_configuration" "principal" {
  count              = local.production ? 1 : 0
  backup_vault_name  = aws_backup_vault.principal.name
  min_retention_days = 7
  max_retention_days = 400
}

resource "aws_backup_plan" "principal" {
  name = local.prefixe
  rule {
    rule_name         = "quotidienne"
    target_vault_name = aws_backup_vault.principal.name
    schedule          = "cron(0 8 * * ? *)"
    lifecycle {
      delete_after = var.retention_sauvegardes_jours
    }
    dynamic "copy_action" {
      for_each = aws_backup_vault.releve[*].arn
      content {
        destination_vault_arn = copy_action.value
        lifecycle {
          delete_after = var.retention_sauvegardes_jours
        }
      }
    }
  }
  rule {
    rule_name         = "mensuelle"
    target_vault_name = aws_backup_vault.principal.name
    schedule          = "cron(0 9 1 * ? *)"
    lifecycle {
      delete_after = 365
    }
    dynamic "copy_action" {
      for_each = aws_backup_vault.releve[*].arn
      content {
        destination_vault_arn = copy_action.value
        lifecycle {
          delete_after = 365
        }
      }
    }
  }
}

resource "aws_iam_role" "sauvegarde" {
  name = "${local.prefixe}-sauvegarde"
  assume_role_policy = jsonencode({
    Version   = "2012-10-17"
    Statement = [{ Effect = "Allow", Principal = { Service = "backup.amazonaws.com" }, Action = "sts:AssumeRole" }]
  })
}

resource "aws_iam_role_policy_attachment" "sauvegarde" {
  role       = aws_iam_role.sauvegarde.name
  policy_arn = "arn:aws:iam::aws:policy/service-role/AWSBackupServiceRolePolicyForBackup"
}

resource "aws_backup_selection" "principal" {
  name         = local.prefixe
  plan_id      = aws_backup_plan.principal.id
  iam_role_arn = aws_iam_role.sauvegarde.arn
  resources    = [aws_db_instance.principale.arn, aws_s3_bucket.documents.arn]
}

# Échecs de sauvegarde, de copie vers la relève et de restauration : avis au sujet des alertes (catalogue-alertes.md).
resource "aws_backup_vault_notifications" "principal" {
  backup_vault_name   = aws_backup_vault.principal.name
  sns_topic_arn       = aws_sns_topic.alertes.arn
  backup_vault_events = ["BACKUP_JOB_FAILED", "COPY_JOB_FAILED", "RESTORE_JOB_FAILED", "S3_BACKUP_OBJECT_FAILED"]
}
