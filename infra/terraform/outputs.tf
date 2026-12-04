output "adresse_web" {
  description = "Nom DNS du répartiteur HTTPS (CNAME du domaine)"
  value       = aws_lb.web.dns_name
}

output "adresse_mllp" {
  description = "Nom DNS du récepteur MLLP/TLS (port 6661) à transmettre à l'établissement"
  value       = aws_lb.mllp.dns_name
}

output "base_point_de_terminaison" {
  value = aws_db_instance.principale.endpoint
}

output "seau_documents" {
  value = aws_s3_bucket.documents.bucket
}

output "sujet_alertes" {
  value = aws_sns_topic.alertes.arn
}

output "sujet_alertes_releve" {
  description = "Sujet des alertes émises dans la région de relève (sonde, réplique)"
  value       = aws_sns_topic.alertes_releve.arn
}

output "tableau_exploitation" {
  description = "Tableau CloudWatch de l'exploitation (VF-33)"
  value       = aws_cloudwatch_dashboard.exploitation.dashboard_name
}

output "base_releve" {
  description = "Identifiant de la réplique de relève, à promouvoir à la bascule (docs/exploitation/plan-de-releve.md)"
  value       = one(aws_db_instance.releve[*].identifier)
}

output "seau_documents_releve" {
  value = one(aws_s3_bucket.documents_releve[*].bucket)
}
