/**
 * Calcul : les images du dépôt (backend/Dockerfile, frontend/Dockerfile cible production), telles quelles, sur Fargate
 * ARM64 — aucun système d'exploitation à corriger. Deux instances de chaque service réparties sur les zones.
 * Les secrets sont lus par l'agent d'exécution, jamais inscrits dans la définition de tâche.
 */
resource "aws_ecs_cluster" "principal" {
  name = local.prefixe
  setting {
    name  = "containerInsights"
    value = "enabled"
  }
}

resource "aws_service_discovery_http_namespace" "interne" {
  name = "${local.prefixe}.interne"
}

resource "aws_cloudwatch_log_group" "application" {
  name              = "/ecs/${local.prefixe}"
  retention_in_days = 365
  kms_key_id        = aws_kms_key.principale.arn
}

resource "aws_iam_role" "execution" {
  name = "${local.prefixe}-execution"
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
        Effect = "Allow"
        Action = ["secretsmanager:GetSecretValue"]
        Resource = [
          aws_secretsmanager_secret.db_application.arn,
          aws_db_instance.principale.master_user_secret[0].secret_arn,
          aws_secretsmanager_secret.chiffrement.arn,
          aws_secretsmanager_secret.session_locale.arn,
          aws_secretsmanager_secret.annuaire_comptes_service.arn,
        ]
      },
      { Effect = "Allow", Action = ["kms:Decrypt"], Resource = [aws_kms_key.principale.arn] }
    ]
  })
}

resource "aws_iam_role" "tache_api" {
  name = "${local.prefixe}-tache-api"
  assume_role_policy = jsonencode({
    Version   = "2012-10-17"
    Statement = [{ Effect = "Allow", Principal = { Service = "ecs-tasks.amazonaws.com" }, Action = "sts:AssumeRole" }]
  })
}

resource "aws_iam_role_policy" "tache_api_documents" {
  name = "documents"
  role = aws_iam_role.tache_api.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      { Effect = "Allow", Action = ["s3:GetObject", "s3:PutObject"], Resource = "${aws_s3_bucket.documents.arn}/*" },
      # Photographies de recette (ADR 0117) : retrait d'une photo et des binaires d'un tenant détruit, sous photos/ seulement.
      { Effect = "Allow", Action = ["s3:DeleteObject"], Resource = "${aws_s3_bucket.documents.arn}/photos/*" },
      {
        Effect    = "Allow", Action = ["s3:ListBucket"], Resource = aws_s3_bucket.documents.arn
        Condition = { StringLike = { "s3:prefix" = ["photos/*"] } }
      },
      { Effect = "Allow", Action = ["kms:Decrypt", "kms:GenerateDataKey"], Resource = [aws_kms_key.principale.arn] }
    ]
  })
}

# Clés des identifiants patient (ProprietesChiffrement) : exactement 32 octets en Base64, sinon l'API refuse de démarrer.
# Tirées à la création, jamais affichées ; les perdre rend les identifiants chiffrés illisibles — le secret est sauvegardé
# avec le compte, et sa suppression attend 30 jours.
resource "random_bytes" "cle_maitresse" {
  length = 32
}

resource "random_bytes" "cle_empreinte" {
  length = 32
}

# Clé maîtresse du chiffrement des secrets TOTP (VM-06, ADR 0045) : AES-256-GCM, clé dérivée par tenant.
resource "random_bytes" "cle_second_facteur" {
  length = 32
}

resource "aws_secretsmanager_secret" "chiffrement" {
  name                    = "${local.prefixe}/chiffrement"
  kms_key_id              = aws_kms_key.principale.arn
  recovery_window_in_days = 30
  dynamic "replica" {
    for_each = local.releve_active ? [var.region_releve] : []
    content {
      region     = replica.value
      kms_key_id = aws_kms_key.releve.arn
    }
  }
}

# Clé privée RSA (PKCS#8, PEM) des sessions par compte local (VM-02, ADR 0039), partagée par toutes les instances de l'API. Le contenu
# est déposé une fois par l'exploitation (docs/exploitation) : aucune clé privée dans l'état Terraform ; absente, l'API refuse de démarrer.
resource "aws_secretsmanager_secret" "session_locale" {
  name                    = "${local.prefixe}/session-locale"
  kms_key_id              = aws_kms_key.principale.arn
  recovery_window_in_days = 30
  dynamic "replica" {
    for_each = local.releve_active ? [var.region_releve] : []
    content {
      region     = replica.value
      kms_key_id = aws_kms_key.releve.arn
    }
  }
}

# Secrets des comptes de service des annuaires LDAPS des organismes (VM-06, ADR 0045) : objet JSON {"<UUID du tenant>": "<secret>"},
# déposé par l'exploitation (docs/exploitation), jamais dans l'état Terraform ni en base ; la clé est le tenant, jamais un nom choisi
# par l'administrateur du tenant. Absent ou vide : l'annuaire est indisponible (503), jamais une liaison anonyme.
resource "aws_secretsmanager_secret" "annuaire_comptes_service" {
  name                    = "${local.prefixe}/annuaire-comptes-service"
  kms_key_id              = aws_kms_key.principale.arn
  recovery_window_in_days = 30
  dynamic "replica" {
    for_each = local.releve_active ? [var.region_releve] : []
    content {
      region     = replica.value
      kms_key_id = aws_kms_key.releve.arn
    }
  }
}

resource "aws_secretsmanager_secret_version" "chiffrement" {
  secret_id = aws_secretsmanager_secret.chiffrement.id
  secret_string = jsonencode({
    cle_maitresse      = random_bytes.cle_maitresse.base64
    cle_empreinte      = random_bytes.cle_empreinte.base64
    cle_second_facteur = random_bytes.cle_second_facteur.base64
  })
}

# Variables et secrets de l'API : module partagé avec la racine de bascule (infra/terraform/releve, ADR 0110).
module "configuration_api" {
  source                    = "./modules/configuration_api"
  point_de_terminaison_base = aws_db_instance.principale.endpoint
  seau_documents            = aws_s3_bucket.documents.bucket
  region                    = var.region
  domaine                   = var.domaine
  oidc_emetteur             = var.oidc_emetteur
  oidc_cles                 = var.oidc_cles
  cidr_annuaires            = var.cidr_annuaires
  cidr_vpc                  = var.cidr_vpc
  nombre_zones              = var.nombre_zones
  secrets = {
    db_application           = aws_secretsmanager_secret.db_application.arn
    proprietaire             = aws_db_instance.principale.master_user_secret[0].secret_arn
    chiffrement              = aws_secretsmanager_secret.chiffrement.arn
    session_locale           = aws_secretsmanager_secret.session_locale.arn
    annuaire_comptes_service = aws_secretsmanager_secret.annuaire_comptes_service.arn
  }
}

locals {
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

resource "aws_ecs_task_definition" "api" {
  family                   = "${local.prefixe}-api"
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
    name                   = "api"
    image                  = var.image_api
    essential              = true
    readonlyRootFilesystem = false
    portMappings = [
      { name = "api", containerPort = local.port_api, protocol = "tcp" },
      { name = "mllp", containerPort = local.port_mllp, protocol = "tcp" }
    ]
    environment      = local.environnement_api
    secrets          = local.secrets_api
    logConfiguration = local.journal
  }])
}

resource "aws_ecs_task_definition" "web" {
  family                   = "${local.prefixe}-web"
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
  cluster                           = aws_ecs_cluster.principal.id
  task_definition                   = aws_ecs_task_definition.api.arn
  desired_count                     = var.api.instances
  launch_type                       = "FARGATE"
  health_check_grace_period_seconds = 180
  network_configuration {
    subnets         = aws_subnet.applicatif[*].id
    security_groups = [aws_security_group.taches.id]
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
  load_balancer {
    target_group_arn = aws_lb_target_group.mllp.arn
    container_name   = "api"
    container_port   = local.port_mllp
  }
  deployment_circuit_breaker {
    enable   = true
    rollback = true
  }
}

resource "aws_ecs_service" "web" {
  name            = "web"
  cluster         = aws_ecs_cluster.principal.id
  task_definition = aws_ecs_task_definition.web.arn
  desired_count   = var.web.instances
  launch_type     = "FARGATE"
  network_configuration {
    subnets         = aws_subnet.applicatif[*].id
    security_groups = [aws_security_group.taches.id]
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
}
