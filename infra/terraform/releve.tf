/**
 * Relève inter-régions en veille réduite (VF-33, ADR 0110 ; ENF-14, EC-16) : la région de relève (ca-west-1, Calgary) reçoit
 * en continu la base (réplique de lecture asynchrone), les documents (réplication S3 avec contrôle du délai), une copie de
 * chaque sauvegarde et les secrets de l'application. Le réseau y est prêt, sans NAT ni calcul : la racine de bascule
 * (infra/terraform/releve) les ajoute sur décision. Aucune donnée ne sort du Canada (ENF-02).
 *
 * Cibles (06_deploiement.md § 5) : RPO ≤ 5 min (retard de la réplique sous alarme à 2 min), RTO ≤ 4 h.
 */

# Clé de la région de relève : toujours créée, car le sujet des alertes de relève et la sonde de disponibilité l'utilisent même
# hors production. Une clé KMS ne quitte jamais sa région : la relève a donc la sienne.
resource "aws_kms_key" "releve" {
  provider                = aws.releve
  description             = "VinaFoodService ${var.organisme} ${var.environnement} — relève, chiffrement au repos"
  enable_key_rotation     = true
  deletion_window_in_days = 30
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid       = "Administration par le compte"
        Effect    = "Allow"
        Principal = { AWS = "arn:aws:iam::${data.aws_caller_identity.courant.account_id}:root" }
        Action    = "kms:*"
        Resource  = "*"
      },
      {
        Sid       = "Journaux CloudWatch"
        Effect    = "Allow"
        Principal = { Service = "logs.${var.region_releve}.amazonaws.com" }
        Action    = ["kms:Encrypt*", "kms:Decrypt*", "kms:ReEncrypt*", "kms:GenerateDataKey*", "kms:Describe*"]
        Resource  = "*"
      },
      {
        Sid       = "Emetteurs des alertes"
        Effect    = "Allow"
        Principal = { Service = local.emetteurs_alertes }
        Action    = ["kms:Decrypt", "kms:GenerateDataKey*"]
        Resource  = "*"
        Condition = { StringEquals = { "aws:SourceAccount" = data.aws_caller_identity.courant.account_id } }
      }
    ]
  })
}

resource "aws_kms_alias" "releve" {
  provider      = aws.releve
  name          = "alias/${local.prefixe_releve}"
  target_key_id = aws_kms_key.releve.key_id
}

# --- Réseau de relève : mêmes trois étages qu'en production ; aucune NAT en veille (ajoutée à la bascule) ---

resource "aws_vpc" "releve" {
  count                = local.releve_active ? 1 : 0
  provider             = aws.releve
  cidr_block           = var.cidr_vpc_releve
  enable_dns_hostnames = true
  enable_dns_support   = true
  tags                 = { Name = local.prefixe_releve }
}

resource "aws_subnet" "releve_public" {
  count             = local.releve_active ? var.nombre_zones : 0
  provider          = aws.releve
  vpc_id            = aws_vpc.releve[0].id
  availability_zone = local.zones_releve[count.index]
  cidr_block        = cidrsubnet(var.cidr_vpc_releve, 8, count.index)
  tags              = { Name = "${local.prefixe_releve}-public-${count.index}", Etage = "public" }
}

resource "aws_subnet" "releve_applicatif" {
  count             = local.releve_active ? var.nombre_zones : 0
  provider          = aws.releve
  vpc_id            = aws_vpc.releve[0].id
  availability_zone = local.zones_releve[count.index]
  cidr_block        = cidrsubnet(var.cidr_vpc_releve, 8, 10 + count.index)
  tags              = { Name = "${local.prefixe_releve}-applicatif-${count.index}", Etage = "applicatif" }
}

resource "aws_subnet" "releve_donnees" {
  count             = local.releve_active ? var.nombre_zones : 0
  provider          = aws.releve
  vpc_id            = aws_vpc.releve[0].id
  availability_zone = local.zones_releve[count.index]
  cidr_block        = cidrsubnet(var.cidr_vpc_releve, 8, 20 + count.index)
  tags              = { Name = "${local.prefixe_releve}-donnees-${count.index}", Etage = "donnees" }
}

resource "aws_internet_gateway" "releve" {
  count    = local.releve_active ? 1 : 0
  provider = aws.releve
  vpc_id   = aws_vpc.releve[0].id
}

resource "aws_route_table" "releve_public" {
  count    = local.releve_active ? 1 : 0
  provider = aws.releve
  vpc_id   = aws_vpc.releve[0].id
  route {
    cidr_block = "0.0.0.0/0"
    gateway_id = aws_internet_gateway.releve[0].id
  }
}

resource "aws_route_table_association" "releve_public" {
  count          = local.releve_active ? var.nombre_zones : 0
  provider       = aws.releve
  subnet_id      = aws_subnet.releve_public[count.index].id
  route_table_id = aws_route_table.releve_public[0].id
}

# Sans bloc « route » : Terraform ne gère pas les routes de ces tables, que la racine de bascule complète (sortie par NAT).
resource "aws_route_table" "releve_applicatif" {
  count    = local.releve_active ? var.nombre_zones : 0
  provider = aws.releve
  vpc_id   = aws_vpc.releve[0].id
  tags     = { Name = "${local.prefixe_releve}-applicatif-${count.index}" }
}

resource "aws_route_table_association" "releve_applicatif" {
  count          = local.releve_active ? var.nombre_zones : 0
  provider       = aws.releve
  subnet_id      = aws_subnet.releve_applicatif[count.index].id
  route_table_id = aws_route_table.releve_applicatif[count.index].id
}

resource "aws_route_table" "releve_donnees" {
  count    = local.releve_active ? 1 : 0
  provider = aws.releve
  vpc_id   = aws_vpc.releve[0].id
}

resource "aws_route_table_association" "releve_donnees" {
  count          = local.releve_active ? var.nombre_zones : 0
  provider       = aws.releve
  subnet_id      = aws_subnet.releve_donnees[count.index].id
  route_table_id = aws_route_table.releve_donnees[0].id
}

resource "aws_cloudwatch_log_group" "releve_flux_reseau" {
  count             = local.releve_active ? 1 : 0
  provider          = aws.releve
  name              = "/vpc/${local.prefixe_releve}"
  retention_in_days = local.conservation_journaux_jours
  kms_key_id        = aws_kms_key.releve.arn
}

resource "aws_iam_role_policy" "releve_flux_reseau" {
  count = local.releve_active ? 1 : 0
  name  = "ecriture-journaux-releve"
  role  = aws_iam_role.flux_reseau.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect   = "Allow"
      Action   = ["logs:CreateLogStream", "logs:PutLogEvents", "logs:DescribeLogStreams"]
      Resource = "${aws_cloudwatch_log_group.releve_flux_reseau[0].arn}:*"
    }]
  })
}

resource "aws_flow_log" "releve" {
  count                = local.releve_active ? 1 : 0
  provider             = aws.releve
  vpc_id               = aws_vpc.releve[0].id
  traffic_type         = "ALL"
  log_destination_type = "cloud-watch-logs"
  log_destination      = aws_cloudwatch_log_group.releve_flux_reseau[0].arn
  iam_role_arn         = aws_iam_role.flux_reseau.arn
}

# Groupes de sécurité en refus par défaut, nommés pour la racine de bascule : celle-ci y ajoute l'entrée depuis son répartiteur.
resource "aws_security_group" "releve_taches" {
  count       = local.releve_active ? 1 : 0
  provider    = aws.releve
  name        = "${local.prefixe_releve}-taches"
  description = "Taches web et api de la releve"
  vpc_id      = aws_vpc.releve[0].id
}

resource "aws_security_group" "releve_base" {
  count       = local.releve_active ? 1 : 0
  provider    = aws.releve
  name        = "${local.prefixe_releve}-base"
  description = "PostgreSQL de releve : 5432 depuis les taches de releve seulement"
  vpc_id      = aws_vpc.releve[0].id
}

resource "aws_vpc_security_group_ingress_rule" "releve_base_depuis_taches" {
  count                        = local.releve_active ? 1 : 0
  provider                     = aws.releve
  security_group_id            = aws_security_group.releve_base[0].id
  description                  = "PostgreSQL depuis l'API de releve"
  ip_protocol                  = "tcp"
  from_port                    = 5432
  to_port                      = 5432
  referenced_security_group_id = aws_security_group.releve_taches[0].id
}

# --- Base : réplique de lecture inter-régions ---

resource "aws_db_subnet_group" "releve" {
  count      = local.releve_active ? 1 : 0
  provider   = aws.releve
  name       = local.prefixe_releve
  subnet_ids = aws_subnet.releve_donnees[*].id
}

resource "aws_db_parameter_group" "releve" {
  count    = local.releve_active ? 1 : 0
  provider = aws.releve
  name     = "${local.prefixe_releve}-pg17"
  family   = "postgres17"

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

# Réplication asynchrone et chiffrée de bout en bout. Multi-AZ en production : promue, la base garde la haute disponibilité sans
# une modification de 30 minutes en pleine crise. Les sauvegardes y sont actives, pour qu'une base promue ait aussitôt sa
# restauration à un instant donné.
resource "aws_db_instance" "releve" {
  count                               = local.releve_active ? 1 : 0
  provider                            = aws.releve
  identifier                          = local.prefixe_releve
  replicate_source_db                 = aws_db_instance.principale.arn
  instance_class                      = var.base.classe
  max_allocated_storage               = var.base.stockage_max_go
  storage_type                        = "gp3"
  storage_encrypted                   = true
  kms_key_id                          = aws_kms_key.releve.arn
  multi_az                            = local.production
  db_subnet_group_name                = aws_db_subnet_group.releve[0].name
  vpc_security_group_ids              = [aws_security_group.releve_base[0].id]
  parameter_group_name                = aws_db_parameter_group.releve[0].name
  publicly_accessible                 = false
  backup_retention_period             = var.retention_sauvegardes_jours
  copy_tags_to_snapshot               = true
  deletion_protection                 = local.production
  skip_final_snapshot                 = true
  iam_database_authentication_enabled = true
  performance_insights_enabled        = true
  performance_insights_kms_key_id     = aws_kms_key.releve.arn
  enabled_cloudwatch_logs_exports     = ["postgresql"]
  auto_minor_version_upgrade          = true
  # Après une promotion (plan-de-releve.md), la base n'a plus de source : Terraform ne doit ni la détruire ni la recréer.
  lifecycle {
    ignore_changes = [replicate_source_db]
  }
}

# --- Documents : seau de relève et réplication avec contrôle du délai (RTC : 99,99 % des objets en moins de 15 min) ---

resource "aws_s3_bucket" "documents_releve" {
  count    = local.releve_active ? 1 : 0
  provider = aws.releve
  bucket   = "${local.prefixe_releve}-documents"
}

resource "aws_s3_bucket_public_access_block" "documents_releve" {
  count                   = local.releve_active ? 1 : 0
  provider                = aws.releve
  bucket                  = aws_s3_bucket.documents_releve[0].id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

resource "aws_s3_bucket_versioning" "documents_releve" {
  count    = local.releve_active ? 1 : 0
  provider = aws.releve
  bucket   = aws_s3_bucket.documents_releve[0].id
  versioning_configuration {
    status = "Enabled"
  }
}

# Même expiration des photographies retirées dans la réplique (les marqueurs de suppression y sont répliqués).
resource "aws_s3_bucket_lifecycle_configuration" "documents_releve" {
  count      = local.releve_active ? 1 : 0
  provider   = aws.releve
  bucket     = aws_s3_bucket.documents_releve[0].id
  depends_on = [aws_s3_bucket_versioning.documents_releve]
  rule {
    id     = "photos-retirees"
    status = "Enabled"
    filter {
      prefix = "photos/"
    }
    noncurrent_version_expiration {
      noncurrent_days = var.retention_sauvegardes_jours
    }
    expiration {
      expired_object_delete_marker = true
    }
  }
}

resource "aws_s3_bucket_server_side_encryption_configuration" "documents_releve" {
  count    = local.releve_active ? 1 : 0
  provider = aws.releve
  bucket   = aws_s3_bucket.documents_releve[0].id
  rule {
    apply_server_side_encryption_by_default {
      sse_algorithm     = "aws:kms"
      kms_master_key_id = aws_kms_key.releve.arn
    }
    bucket_key_enabled = true
  }
}

resource "aws_s3_bucket_policy" "documents_releve_tls" {
  count    = local.releve_active ? 1 : 0
  provider = aws.releve
  bucket   = aws_s3_bucket.documents_releve[0].id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Sid       = "TLS seulement"
      Effect    = "Deny"
      Principal = "*"
      Action    = "s3:*"
      Resource  = [aws_s3_bucket.documents_releve[0].arn, "${aws_s3_bucket.documents_releve[0].arn}/*"]
      Condition = { Bool = { "aws:SecureTransport" = "false" } }
    }]
  })
}

resource "aws_iam_role" "replication_documents" {
  count = local.releve_active ? 1 : 0
  name  = "${local.prefixe}-replication-documents"
  assume_role_policy = jsonencode({
    Version   = "2012-10-17"
    Statement = [{ Effect = "Allow", Principal = { Service = "s3.amazonaws.com" }, Action = "sts:AssumeRole" }]
  })
}

resource "aws_iam_role_policy" "replication_documents" {
  count = local.releve_active ? 1 : 0
  name  = "replication-documents"
  role  = aws_iam_role.replication_documents[0].id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      { Effect = "Allow", Action = ["s3:GetReplicationConfiguration", "s3:ListBucket"], Resource = [aws_s3_bucket.documents.arn] },
      {
        Effect   = "Allow"
        Action   = ["s3:GetObjectVersionForReplication", "s3:GetObjectVersionAcl", "s3:GetObjectVersionTagging"]
        Resource = ["${aws_s3_bucket.documents.arn}/*"]
      },
      {
        Effect   = "Allow"
        Action   = ["s3:ReplicateObject", "s3:ReplicateDelete", "s3:ReplicateTags"]
        Resource = ["${aws_s3_bucket.documents_releve[0].arn}/*"]
      },
      { Effect = "Allow", Action = ["kms:Decrypt"], Resource = [aws_kms_key.principale.arn] },
      { Effect = "Allow", Action = ["kms:Encrypt", "kms:GenerateDataKey"], Resource = [aws_kms_key.releve.arn] }
    ]
  })
}

resource "aws_s3_bucket_replication_configuration" "documents" {
  count      = local.releve_active ? 1 : 0
  role       = aws_iam_role.replication_documents[0].arn
  bucket     = aws_s3_bucket.documents.id
  depends_on = [aws_s3_bucket_versioning.documents, aws_s3_bucket_versioning.documents_releve]

  rule {
    id     = "releve"
    status = "Enabled"
    filter {}
    delete_marker_replication {
      status = "Enabled"
    }
    source_selection_criteria {
      sse_kms_encrypted_objects {
        status = "Enabled"
      }
    }
    destination {
      bucket        = aws_s3_bucket.documents_releve[0].arn
      storage_class = "STANDARD"
      encryption_configuration {
        replica_kms_key_id = aws_kms_key.releve.arn
      }
      replication_time {
        status = "Enabled"
        time {
          minutes = 15
        }
      }
      metrics {
        status = "Enabled"
        event_threshold {
          minutes = 15
        }
      }
    }
  }
}

# --- Sauvegardes : coffre de relève, destinataire d'une copie de chaque point de restauration (sauvegardes.tf) ---

resource "aws_backup_vault" "releve" {
  count       = local.releve_active ? 1 : 0
  provider    = aws.releve
  name        = local.prefixe_releve
  kms_key_arn = aws_kms_key.releve.arn
}

resource "aws_backup_vault_lock_configuration" "releve" {
  count              = local.releve_active && local.production ? 1 : 0
  provider           = aws.releve
  backup_vault_name  = aws_backup_vault.releve[0].name
  min_retention_days = 7
  max_retention_days = 400
}
