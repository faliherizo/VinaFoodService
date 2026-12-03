data "aws_availability_zones" "disponibles" {
  state = "available"
}

locals {
  prefixe       = "vinafood-${var.organisme}-${var.environnement}"
  zones         = slice(data.aws_availability_zones.disponibles.names, 0, var.nombre_zones)
  production    = var.environnement == "production"
  port_api      = 8121
  port_mllp     = 2575
  port_mllp_tls = 6661
  port_web      = 8080
}
