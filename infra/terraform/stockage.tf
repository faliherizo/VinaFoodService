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

resource "aws_s3_bucket_server_side_encryption_configuration" "journaux_acces" {
  bucket = aws_s3_bucket.journaux_acces.id
  rule {
    apply_server_side_encryption_by_default {
      sse_algorithm     = "aws:kms"
      kms_master_key_id = aws_kms_key.principale.arn
    }
  }
}
