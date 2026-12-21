/**
 * Secrets des connecteurs fournisseurs et comptables (VF-61, ADR 0188). Chaque secret est déposé par l'exploitation sous
 * <préfixe de l'environnement>/echanges/<UUID du tenant>/<référence> (docs/exploitation/rotation-des-secrets-des-connecteurs.md),
 * jamais dans l'état Terraform ni en base ; l'API le lit à chaud par le rôle de sa tâche, sans redémarrage après une rotation.
 * Une clé propre les chiffre : seule la tâche de l'API la fait servir, et seulement par Secrets Manager.
 */
locals {
  prefixe_secrets_echanges = "${local.prefixe}/echanges"
  # Déclarations nommées : les invariants (tests/) les lisent au plan, avant que l'ARN de la clé soit connu.
  lecture_secrets_echanges = {
    Sid      = "LectureDesSecretsDesConnecteurs"
    Effect   = "Allow"
    Action   = ["secretsmanager:GetSecretValue"]
    Resource = "arn:aws:secretsmanager:${var.region}:${data.aws_caller_identity.courant.account_id}:secret:${local.prefixe_secrets_echanges}/*"
  }
  dechiffrement_secrets_echanges = { StringEquals = { "kms:ViaService" = "secretsmanager.${var.region}.amazonaws.com" } }
}

resource "aws_kms_key" "secrets_echanges" {
  description             = "VinaFoodService ${var.organisme} ${var.environnement} — secrets des connecteurs"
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
      }
    ]
  })
}

resource "aws_kms_alias" "secrets_echanges" {
  name          = "alias/${local.prefixe}-secrets-echanges"
  target_key_id = aws_kms_key.secrets_echanges.key_id
}

# Lecture seule, limitée au préfixe des secrets des connecteurs de cet environnement (moindre privilège, ENF-11) : ni liste, ni
# écriture, ni secret d'un autre environnement ou de l'application. Le déchiffrement n'est permis qu'à travers Secrets Manager.
resource "aws_iam_role_policy" "tache_api_secrets_echanges" {
  name = "secrets-echanges"
  role = aws_iam_role.tache_api.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      local.lecture_secrets_echanges,
      {
        Sid       = "DechiffrementParSecretsManager"
        Effect    = "Allow"
        Action    = ["kms:Decrypt"]
        Resource  = [aws_kms_key.secrets_echanges.arn]
        Condition = local.dechiffrement_secrets_echanges
      }
    ]
  })
}
