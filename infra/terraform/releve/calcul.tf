/**
 * Calcul de relève : mêmes images, même configuration de l'API (module partagé), sur la base promue et les secrets répliqués.
 */
resource "aws_ecs_cluster" "releve" {
  name = local.prefixe_releve
  setting {
    name  = "containerInsights"
    value = "enabled"
  }
}

resource "aws_service_discovery_http_namespace" "interne" {
  name = "${local.prefixe_releve}.interne"
}

resource "aws_cloudwatch_log_group" "application" {
  name              = "/ecs/${local.prefixe_releve}"
  retention_in_days = local.conservation_journaux_jours
  kms_key_id        = data.aws_kms_alias.releve.target_key_arn
}

resource "aws_iam_role" "execution" {
  name = "${local.prefixe_releve}-execution"
  assume_role_policy = jsonencode({
    Version   = "2012-10-17"
    Statement = [{ Effect = "Allow", Principal = { Service = "ecs-tasks.amazonaws.com" }, Action = "sts:AssumeRole" }]
  })
}

resource "aws_iam_role_policy_attachment" "execution" {
  role       = aws_iam_role.execution.name
  policy_arn = "arn:aws:iam::aws:policy/service-role/AmazonECSTaskExecutionRolePolicy"
}

resource "aws_iam_role_policy" "lecture_secrets" {
  name = "lecture-secrets"
  role = aws_iam_role.execution.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Effect   = "Allow"
        Action   = ["secretsmanager:GetSecretValue"]
        Resource = concat([for s in data.aws_secretsmanager_secret.application : s.arn], [local.secret_proprietaire])
      },
      { Effect = "Allow", Action = ["kms:Decrypt"], Resource = [data.aws_kms_alias.releve.target_key_arn] }
    ]
  })
}

resource "aws_iam_role" "tache_api" {
  name = "${local.prefixe_releve}-tache-api"
  assume_role_policy = jsonencode({
    Version   = "2012-10-17"
    Statement = [{ Effect = "Allow", Principal = { Service = "ecs-tasks.amazonaws.com" }, Action = "sts:AssumeRole" }]
  })
}

# Secrets des connecteurs répliqués par l'exploitation dans la région de relève (VF-61, ADR 0188), chiffrés par la clé de relève.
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
        Resource  = [data.aws_kms_alias.releve.target_key_arn]
        Condition = { StringEquals = { "kms:ViaService" = "secretsmanager.${var.region}.amazonaws.com" } }
      }
    ]
  })
}

resource "aws_iam_role_policy" "tache_api_documents" {
  name = "documents"
  role = aws_iam_role.tache_api.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      { Effect = "Allow", Action = ["s3:GetObject", "s3:PutObject"], Resource = "${data.aws_s3_bucket.documents.arn}/*" },
      # Photographies de recette (ADR 0117) : retrait d'une photo et des binaires d'un tenant détruit, sous photos/ seulement.
      { Effect = "Allow", Action = ["s3:DeleteObject"], Resource = "${data.aws_s3_bucket.documents.arn}/photos/*" },
      {
        Effect    = "Allow", Action = ["s3:ListBucket"], Resource = data.aws_s3_bucket.documents.arn
        Condition = { StringLike = { "s3:prefix" = ["photos/*"] } }
      },
      { Effect = "Allow", Action = ["kms:Decrypt", "kms:GenerateDataKey"], Resource = [data.aws_kms_alias.releve.target_key_arn] }
    ]
  })
}

locals {
  secret_proprietaire = data.aws_db_instance.releve.master_user_secret[0].secret_arn
  # Déclaration nommée : l'invariant (tests/) la lit au plan.
  lecture_secrets_echanges = {
    Sid      = "LectureDesSecretsDesConnecteurs"
    Effect   = "Allow"
    Action   = ["secretsmanager:GetSecretValue"]
    Resource = "arn:aws:secretsmanager:${var.region}:${data.aws_caller_identity.courant.account_id}:secret:${local.prefixe}/echanges/*"
  }
  journal = {
    logDriver = "awslogs"
    options = {
      "awslogs-group"         = aws_cloudwatch_log_group.application.name
      "awslogs-region"        = var.region
      "awslogs-stream-prefix" = "vinafood"
    }
  }
  environnement_api = module.configuration_api.environnement
  secrets_api       = module.configuration_api.secrets
}

# Même module que la production : aucune variable de l'API ne peut manquer à la relève.
module "configuration_api" {
  source                    = "../modules/configuration_api"
  point_de_terminaison_base = data.aws_db_instance.releve.endpoint
  seau_documents            = data.aws_s3_bucket.documents.bucket
  region                    = var.region
  domaine                   = var.domaine
  oidc_emetteur             = var.oidc_emetteur
  oidc_cles                 = var.oidc_cles
  cidr_annuaires            = var.cidr_annuaires
  # Lu du VPC de veille, jamais ressaisi : les mandataires de confiance et la garde SSRF en dépendent (ADR 0045, ADR 0058).
  cidr_vpc     = data.aws_vpc.releve.cidr_block
  nombre_zones = var.nombre_zones
  # Les répliques gardent le nom du secret de la région principale (VF-61, ADR 0188) : même préfixe qu'en production.
  prefixe_secrets_echanges = "${local.prefixe}/echanges"
  secrets = {
    db_application           = data.aws_secretsmanager_secret.application["db-application"].arn
    proprietaire             = local.secret_proprietaire
    chiffrement              = data.aws_secretsmanager_secret.application["chiffrement"].arn
    session_locale           = data.aws_secretsmanager_secret.application["session-locale"].arn
    annuaire_comptes_service = data.aws_secretsmanager_secret.application["annuaire-comptes-service"].arn
  }
}

resource "aws_ecs_task_definition" "api" {
  family                   = "${local.prefixe_releve}-api"
  requires_compatibilities = ["FARGATE"]
  network_mode             = "awsvpc"
  cpu                      = var.api.vcpu
  memory                   = var.api.memoire
  execution_role_arn       = aws_iam_role.execution.arn
  task_role_arn            = aws_iam_role.tache_api.arn
  runtime_platform {
    cpu_architecture        = "ARM64"
    operating_system_family = "LINUX"
  }
  container_definitions = jsonencode([{
    name             = "api"
    image            = var.image_api
    essential        = true
    portMappings     = [{ name = "api", containerPort = local.port_api, protocol = "tcp" }]
    environment      = local.environnement_api
    secrets          = local.secrets_api
    logConfiguration = local.journal
  }])
}

resource "aws_ecs_task_definition" "web" {
  family                   = "${local.prefixe_releve}-web"
  requires_compatibilities = ["FARGATE"]
  network_mode             = "awsvpc"
  cpu                      = var.web.vcpu
  memory                   = var.web.memoire
  execution_role_arn       = aws_iam_role.execution.arn
  runtime_platform {
    cpu_architecture        = "ARM64"
    operating_system_family = "LINUX"
  }
  container_definitions = jsonencode([{
    name         = "web"
    image        = var.image_web
    essential    = true
    portMappings = [{ name = "web", containerPort = local.port_web, protocol = "tcp" }]
    environment = [
      { name = "VINAFOOD_API_AMONT", value = "http://api:${local.port_api}" }
    ]
    logConfiguration = local.journal
  }])
}

resource "aws_ecs_service" "api" {
  name                              = "api"
  cluster                           = aws_ecs_cluster.releve.id
  task_definition                   = aws_ecs_task_definition.api.arn
  desired_count                     = var.api.instances
  launch_type                       = "FARGATE"
  health_check_grace_period_seconds = 180
  network_configuration {
    subnets         = data.aws_subnet.applicatif[*].id
    security_groups = [data.aws_security_group.taches.id]
  }
  service_connect_configuration {
    enabled   = true
    namespace = aws_service_discovery_http_namespace.interne.arn
    service {
      port_name = "api"
      client_alias {
        dns_name = "api"
        port     = local.port_api
      }
    }
  }
  deployment_circuit_breaker {
    enable   = true
    rollback = true
  }
  # La sortie par NAT doit exister avant le premier démarrage (images, secrets, JWKS).
  depends_on = [aws_route.sortie]
}

resource "aws_ecs_service" "web" {
  name            = "web"
  cluster         = aws_ecs_cluster.releve.id
  task_definition = aws_ecs_task_definition.web.arn
  desired_count   = var.web.instances
  launch_type     = "FARGATE"
  network_configuration {
    subnets         = data.aws_subnet.applicatif[*].id
    security_groups = [data.aws_security_group.taches.id]
  }
  service_connect_configuration {
    enabled   = true
    namespace = aws_service_discovery_http_namespace.interne.arn
  }
  load_balancer {
    target_group_arn = aws_lb_target_group.web.arn
    container_name   = "web"
    container_port   = local.port_web
  }
  deployment_circuit_breaker {
    enable   = true
    rollback = true
  }
  depends_on = [aws_route.sortie, aws_lb_listener.https]
}
