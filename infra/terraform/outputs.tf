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
