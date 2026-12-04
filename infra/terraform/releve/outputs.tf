output "adresse_web" {
  description = "Nom DNS du répartiteur de relève : nouvelle cible du CNAME du domaine à la bascule"
  value       = aws_lb.web.dns_name
}

output "base_point_de_terminaison" {
  value = data.aws_db_instance.releve.endpoint
}

output "sorties_nat" {
  description = "Adresses de sortie de la relève, à communiquer au client (listes blanches, annuaires, plateforme d'intégration)"
  value       = aws_eip.nat[*].public_ip
}
