organisme      = "donneur-ordre-demo"
environnement  = "recette"
domaine        = "recette.vinafood.example"
certificat_arn = "arn:aws:acm:ca-central-1:000000000000:certificate/a-remplacer"
image_api      = "ghcr.io/vinaitsolution/vinafood-api@sha256:a-remplacer"
image_web      = "ghcr.io/vinaitsolution/vinafood-web@sha256:a-remplacer"
oidc_emetteur  = "https://identite.example/realms/vinafood"
oidc_cles      = "https://identite.example/realms/vinafood/protocol/openid-connect/certs"
api            = { instances = 1, vcpu = 1024, memoire = 2048 }
web            = { instances = 1, vcpu = 256, memoire = 512 }
base           = { classe = "db.t4g.medium", stockage_go = 20, stockage_max_go = 50 }
