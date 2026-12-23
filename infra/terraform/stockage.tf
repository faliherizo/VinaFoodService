/**
 * Documents (notes signées PDF/A, exports) : seau privé, chiffré par la clé de l'organisme, versionné, TLS imposé.
 */
resource "aws_s3_bucket" "documents" {
  bucket = "${local.prefixe}-documents"
}

resource "aws_s3_bucket_public_access_block" "documents" {
  bucket                  = aws_s3_bucket.documents.id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

resource "aws_s3_bucket_versioning" "documents" {
  bucket = aws_s3_bucket.documents.id
  versioning_configuration {
    status = "Enabled"
  }
}

# Photographies de recette (ADR 0117) : sur un seau versionné, un retrait ne pose qu'un marqueur de suppression. Les versions
# antérieures expirent avec la rétention des sauvegardes, puis le marqueur orphelin disparaît : une photo retirée ou un tenant
# détruit ne survivent pas au-delà de la fenêtre de restauration déclarée (ADR 0017).
resource "aws_s3_bucket_lifecycle_configuration" "documents" {
  bucket     = aws_s3_bucket.documents.id
  depends_on = [aws_s3_bucket_versioning.documents]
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

resource "aws_s3_bucket_server_side_encryption_configuration" "documents" {
  bucket = aws_s3_bucket.documents.id
  rule {
    apply_server_side_encryption_by_default {
      sse_algorithm     = "aws:kms"
      kms_master_key_id = aws_kms_key.principale.arn
    }
    bucket_key_enabled = true
  }
}

resource "aws_s3_bucket_policy" "documents_tls" {
  bucket = aws_s3_bucket.documents.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Sid       = "TLS seulement"
      Effect    = "Deny"
      Principal = "*"
      Action    = "s3:*"
      Resource  = [aws_s3_bucket.documents.arn, "${aws_s3_bucket.documents.arn}/*"]
      Condition = { Bool = { "aws:SecureTransport" = "false" } }
    }]
  })
}

resource "aws_s3_bucket_logging" "documents" {
  bucket        = aws_s3_bucket.documents.id
  target_bucket = aws_s3_bucket.journaux_acces.id
  target_prefix = "documents/"
  depends_on    = [aws_s3_bucket_policy.journaux_acces]
}

#trivy:ignore:AVD-AWS-0089 — seau de destination des journaux d'accès : journaliser ses propres accès bouclerait.
resource "aws_s3_bucket" "journaux_acces" {
  bucket = "${local.prefixe}-journaux-acces"
}

resource "aws_s3_bucket_public_access_block" "journaux_acces" {
  bucket                  = aws_s3_bucket.journaux_acces.id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

resource "aws_s3_bucket_versioning" "journaux_acces" {
  bucket = aws_s3_bucket.journaux_acces.id
  versioning_configuration {
    status = "Enabled"
  }
}

# Les journaux d'accès d'un ALB et ceux du serveur S3 ne se livrent qu'à un seau chiffré SSE-S3 (VF-82) : avec la clé KMS de
# l'organisme, aucun journal n'arrivait. Ils ne portent aucune donnée métier.
#trivy:ignore:AVD-AWS-0132 — journaux d'accès d'un ALB et du serveur S3 : SSE-S3 seulement (une clé KMS gérée par le client y est refusée).
resource "aws_s3_bucket_server_side_encryption_configuration" "journaux_acces" {
  bucket = aws_s3_bucket.journaux_acces.id
  rule {
    apply_server_side_encryption_by_default {
      sse_algorithm = "AES256"
    }
  }
}

# Compte de livraison des journaux d'Elastic Load Balancing dans la région : ca-central-1 est antérieure à août 2022 et n'accepte pas
# le principal de service « logdelivery » qu'emploie la relève (ca-west-1). Résolu par le fournisseur : aucun compte écrit ici.
data "aws_elb_service_account" "region" {}

resource "aws_s3_bucket_policy" "journaux_acces" {
  bucket = aws_s3_bucket.journaux_acces.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid       = "Livraison des journaux du repartiteur"
        Effect    = "Allow"
        Principal = { AWS = data.aws_elb_service_account.region.arn }
        Action    = "s3:PutObject"
        Resource  = "${aws_s3_bucket.journaux_acces.arn}/alb/AWSLogs/${data.aws_caller_identity.courant.account_id}/*"
      },
      {
        Sid       = "Livraison des journaux d'acces aux documents"
        Effect    = "Allow"
        Principal = { Service = "logging.s3.amazonaws.com" }
        Action    = "s3:PutObject"
        Resource  = "${aws_s3_bucket.journaux_acces.arn}/documents/*"
        Condition = {
          ArnLike      = { "aws:SourceArn" = aws_s3_bucket.documents.arn }
          StringEquals = { "aws:SourceAccount" = data.aws_caller_identity.courant.account_id }
        }
      },
      {
        Sid       = "TLS seulement"
        Effect    = "Deny"
        Principal = "*"
        Action    = "s3:*"
        Resource  = [aws_s3_bucket.journaux_acces.arn, "${aws_s3_bucket.journaux_acces.arn}/*"]
        Condition = { Bool = { "aws:SecureTransport" = "false" } }
      }
    ]
  })
}

# Conservation des journaux d'accès : 365 jours, comme les journaux de l'application et du réseau (INF-05, lieux des données). Ils
# sont techniques, hors de la rétention par tenant (ADR 0105). Le seau est versionné : une version expirée devient non courante et
# disparaît le lendemain, puis son marqueur de suppression orphelin.
resource "aws_s3_bucket_lifecycle_configuration" "journaux_acces" {
  bucket     = aws_s3_bucket.journaux_acces.id
  depends_on = [aws_s3_bucket_versioning.journaux_acces]
  rule {
    id     = "conservation-des-journaux"
    status = "Enabled"
    filter {}
    expiration {
      days = local.conservation_journaux_jours
    }
    noncurrent_version_expiration {
      noncurrent_days = 1
    }
    abort_incomplete_multipart_upload {
      days_after_initiation = 7
    }
  }
  rule {
    id     = "marqueurs-orphelins"
    status = "Enabled"
    filter {}
    expiration {
      expired_object_delete_marker = true
    }
  }
}
