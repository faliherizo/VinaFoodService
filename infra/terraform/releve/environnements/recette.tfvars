# Bascule de la recette vers ca-west-1 : exercice annuel de relève, volet A (exercice-de-releve.md). La recette doit avoir été
# appliquée avec releve_inter_regions = true (TF_VAR_releve_inter_regions=true ou fichier *.auto.tfvars non versionné).
organisme      = "donneur-ordre-demo"
environnement  = "recette"
domaine        = "recette.vinafood.example"
certificat_arn = "arn:aws:acm:ca-west-1:000000000000:certificate/a-remplacer"
image_api      = "ghcr.io/vinaitsolution/vinafood-api@sha256:a-remplacer"
image_web      = "ghcr.io/vinaitsolution/vinafood-web@sha256:a-remplacer"
oidc_emetteur  = "https://identite.example/realms/vinafood"
oidc_cles      = "https://identite.example/realms/vinafood/protocol/openid-connect/certs"
api            = { instances = 1, vcpu = 1024, memoire = 2048 }
web            = { instances = 1, vcpu = 256, memoire = 512 }
