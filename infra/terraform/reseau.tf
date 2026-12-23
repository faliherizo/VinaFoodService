/**
 * Trois étages par zone : public (répartiteurs, NAT), applicatif (tâches), données (PostgreSQL). Les tâches et la base
 * n'ont aucune adresse publique ; une passerelle NAT par zone pour que la perte d'une zone ne coupe pas la sortie.
 */
resource "aws_vpc" "principal" {
  cidr_block           = var.cidr_vpc
  enable_dns_hostnames = true
  enable_dns_support   = true
  tags                 = { Name = local.prefixe }
}

resource "aws_subnet" "public" {
  count             = var.nombre_zones
  vpc_id            = aws_vpc.principal.id
  availability_zone = local.zones[count.index]
  cidr_block        = cidrsubnet(var.cidr_vpc, 8, count.index)
  tags              = { Name = "${local.prefixe}-public-${count.index}" }
}

resource "aws_subnet" "applicatif" {
  count             = var.nombre_zones
  vpc_id            = aws_vpc.principal.id
  availability_zone = local.zones[count.index]
  cidr_block        = cidrsubnet(var.cidr_vpc, 8, 10 + count.index)
  tags              = { Name = "${local.prefixe}-applicatif-${count.index}" }
}

resource "aws_subnet" "donnees" {
  count             = var.nombre_zones
  vpc_id            = aws_vpc.principal.id
  availability_zone = local.zones[count.index]
  cidr_block        = cidrsubnet(var.cidr_vpc, 8, 20 + count.index)
  tags              = { Name = "${local.prefixe}-donnees-${count.index}" }
}

resource "aws_internet_gateway" "principal" {
  vpc_id = aws_vpc.principal.id
}

resource "aws_eip" "nat" {
  count  = var.nombre_zones
  domain = "vpc"
}

resource "aws_nat_gateway" "zone" {
  count         = var.nombre_zones
  allocation_id = aws_eip.nat[count.index].id
  subnet_id     = aws_subnet.public[count.index].id
}

resource "aws_route_table" "public" {
  vpc_id = aws_vpc.principal.id
  route {
    cidr_block = "0.0.0.0/0"
    gateway_id = aws_internet_gateway.principal.id
  }
}

resource "aws_route_table_association" "public" {
  count          = var.nombre_zones
  subnet_id      = aws_subnet.public[count.index].id
  route_table_id = aws_route_table.public.id
}

resource "aws_route_table" "applicatif" {
  count  = var.nombre_zones
  vpc_id = aws_vpc.principal.id
  route {
    cidr_block     = "0.0.0.0/0"
    nat_gateway_id = aws_nat_gateway.zone[count.index].id
  }
}

resource "aws_route_table_association" "applicatif" {
  count          = var.nombre_zones
  subnet_id      = aws_subnet.applicatif[count.index].id
  route_table_id = aws_route_table.applicatif[count.index].id
}

# Aucune route vers l'extérieur depuis l'étage des données.
resource "aws_route_table" "donnees" {
  vpc_id = aws_vpc.principal.id
}

resource "aws_route_table_association" "donnees" {
  count          = var.nombre_zones
  subnet_id      = aws_subnet.donnees[count.index].id
  route_table_id = aws_route_table.donnees.id
}

resource "aws_flow_log" "vpc" {
  vpc_id               = aws_vpc.principal.id
  traffic_type         = "ALL"
  log_destination_type = "cloud-watch-logs"
  log_destination      = aws_cloudwatch_log_group.flux_reseau.arn
  iam_role_arn         = aws_iam_role.flux_reseau.arn
}

resource "aws_cloudwatch_log_group" "flux_reseau" {
  name              = "/vpc/${local.prefixe}"
  retention_in_days = local.conservation_journaux_jours
  kms_key_id        = aws_kms_key.principale.arn
}

resource "aws_iam_role" "flux_reseau" {
  name = "${local.prefixe}-flux-reseau"
  assume_role_policy = jsonencode({
    Version   = "2012-10-17"
    Statement = [{ Effect = "Allow", Principal = { Service = "vpc-flow-logs.amazonaws.com" }, Action = "sts:AssumeRole" }]
  })
}

resource "aws_iam_role_policy" "flux_reseau" {
  name = "ecriture-journaux"
  role = aws_iam_role.flux_reseau.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect   = "Allow"
      Action   = ["logs:CreateLogStream", "logs:PutLogEvents", "logs:DescribeLogStreams"]
      Resource = "${aws_cloudwatch_log_group.flux_reseau.arn}:*"
    }]
  })
}
