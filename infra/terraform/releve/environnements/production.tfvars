# Bascule de la production vers ca-west-1 (plan-de-releve.md). Mêmes valeurs que ../environnements/production.tfvars, sauf le
# certificat, émis dans la région de relève. Les valeurs « a-remplacer » se fixent à l'adjudication.
organisme      = "donneur-ordre-demo"
environnement  = "production"
domaine        = "vinafood.example"
certificat_arn = "arn:aws:acm:ca-west-1:000000000000:certificate/a-remplacer"
image_api      = "ghcr.io/vinaitsolution/vinafood-api:a-remplacer"
image_web      = "ghcr.io/vinaitsolution/vinafood-web:a-remplacer"
oidc_emetteur  = "https://identite.example/realms/vinafood"
oidc_cles      = "https://identite.example/realms/vinafood/protocol/openid-connect/certs"
nombre_zones   = 3
