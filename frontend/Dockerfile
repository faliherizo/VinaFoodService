# syntax=docker/dockerfile:1.7
# Client web VinaFoodService servi par nginx (compte sans privilège), qui relaie /api vers l'API.
#   production : docker build --target production -t vinafood-web frontend/
#   démonstration locale (connexion par la page /connexion, ADR 0018) : docker build --target demo -t vinafood-web-demo frontend/
# Les vérifications (`npm run verifier`) tournent dans la chaîne d'intégration avant la construction de l'image.

FROM node:22-alpine AS dependances
WORKDIR /src
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci --no-audit --no-fund

FROM dependances AS construction
# Aucun jeton en production : l'authentification OIDC du tenant remplacera la session de développement (MT-02).
COPY . .
RUN npm run build

FROM nginxinc/nginx-unprivileged:1.31-alpine AS production
# Paquets Alpine à jour au moment de la construction (Trivy, 22 novembre 2026 : curl, OpenSSL, expat, musl… corrigés en amont après
# la publication de l'image de base) ; l'image reste exécutée par l'utilisateur non privilégié de nginx-unprivileged.
USER root
RUN apk upgrade --no-cache
USER 101
COPY docker/nginx/vinafood.conf.template /etc/nginx/templates/default.conf.template
COPY docker/nginx/vinafood-en-tetes-securite.conf /etc/nginx/snippets/vinafood-en-tetes-securite.conf
COPY --from=construction /src/dist/ /usr/share/nginx/html/
# Adresse de l'API vue depuis ce conteneur ; résolue au démarrage par le gabarit nginx (envsubst).
ENV VINAFOOD_API_AMONT=http://api:8121
ENV VINAFOOD_OIDC_AMONT=http://identite-oidc:8080
ENV VINAFOOD_OIDC_ROYAUME=vinafood-demo
ENV VINAFOOD_CSP_CONNEXION=""
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --retries=3 CMD wget -q -O /dev/null http://127.0.0.1:8080/sante || exit 1

# DÉMONSTRATION LOCALE : même client que la production, aucun jeton dans l'image ni inséré au démarrage. Le visiteur se connecte
# par la page /connexion, servie par l'émetteur de démonstration de l'API en profil « local » (ADR 0018).
FROM production AS demo
