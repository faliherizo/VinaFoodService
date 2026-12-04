/**
 * PostgreSQL 17 géré : Multi-AZ (réplique synchrone, bascule automatique), chiffré par la clé de l'organisme, restauration
 * à un instant donné (RPO 15 min), connexions TLS imposées. Le propriétaire (Liquibase) a son mot de passe géré par RDS ;
 * l'API se connecte avec le rôle non propriétaire vinafood_application, pour que la RLS s'applique toujours (ADR 0004).
 */
resource "aws_db_subnet_group" "principal" {
  name       = local.prefixe
  subnet_ids = aws_subnet.donnees[*].id
}

resource "aws_db_parameter_group" "postgres17" {
  name   = "${local.prefixe}-pg17"
  family = "postgres17"

  parameter {
    name  = "rds.force_ssl"
    value = "1"
  }
  parameter {
    name  = "log_connections"
    value = "1"
  }
  parameter {
    name  = "log_disconnections"
    value = "1"
  }
}

resource "aws_db_instance" "principale" {
  identifier                          = local.prefixe
  engine                              = "postgres"
  engine_version                      = "17"
  instance_class                      = var.base.classe
  allocated_storage                   = var.base.stockage_go
  max_allocated_storage               = var.base.stockage_max_go
  storage_type                        = "gp3"
  storage_encrypted                   = true
  kms_key_id                          = aws_kms_key.principale.arn
  db_name                             = "vinafood"
  username                            = "vinafood_proprietaire"
  manage_master_user_password         = true
  master_user_secret_kms_key_id       = aws_kms_key.principale.arn
  multi_az                            = true
  db_subnet_group_name                = aws_db_subnet_group.principal.name
  vpc_security_group_ids              = [aws_security_group.base.id]
  parameter_group_name                = aws_db_parameter_group.postgres17.name
  publicly_accessible                 = false
  backup_retention_period             = var.retention_sauvegardes_jours
  backup_window                       = "07:00-08:00"
  maintenance_window                  = "sun:08:30-sun:09:30"
  copy_tags_to_snapshot               = true
  deletion_protection                 = local.production
  skip_final_snapshot                 = !local.production
  final_snapshot_identifier           = local.production ? "${local.prefixe}-finale" : null
  iam_database_authentication_enabled = true
  performance_insights_enabled        = true
  performance_insights_kms_key_id     = aws_kms_key.principale.arn
  enabled_cloudwatch_logs_exports     = ["postgresql"]
  auto_minor_version_upgrade          = true
}

resource "random_password" "application" {
  length  = 40
  special = false
}

resource "aws_secretsmanager_secret" "db_application" {
  name       = "${local.prefixe}/db-application"
  kms_key_id = aws_kms_key.principale.arn
  # Relève (VF-33) : le secret est lu par nom dans la région de relève, sans appel à la région principale.
  dynamic "replica" {
    for_each = local.releve_active ? [var.region_releve] : []
    content {
      region     = replica.value
      kms_key_id = aws_kms_key.releve.arn
    }
  }
}

resource "aws_secretsmanager_secret_version" "db_application" {
  secret_id     = aws_secretsmanager_secret.db_application.id
  secret_string = random_password.application.result
}
