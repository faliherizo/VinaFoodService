# Dimensionnement : 06_deploiement.md § 4 (hypothèses à confirmer, Q-03).
organisme      = "donneur-ordre-demo"
environnement  = "production"
domaine        = "vinafood.example"
certificat_arn = "arn:aws:acm:ca-central-1:000000000000:certificate/a-remplacer"
image_api      = "ghcr.io/vinaitsolution/vinafood-api@sha256:a-remplacer"
image_web      = "ghcr.io/vinaitsolution/vinafood-web@sha256:a-remplacer"
oidc_emetteur  = "https://identite.example/realms/vinafood"
oidc_cles      = "https://identite.example/realms/vinafood/protocol/openid-connect/certs"
nombre_zones   = 3
# Relève inter-régions obligatoire en production (ENF-14, EC-16, ADR 0110). Les destinataires des alertes
# (destinataires_alertes) se fixent hors dépôt : TF_VAR_destinataires_alertes ou fichier *.auto.tfvars non versionné.
releve_inter_regions = true
