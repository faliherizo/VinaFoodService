# syntax=docker/dockerfile:1.7
# Exécuteur des tests E2E (Playwright + navigateurs) contre la pile conteneurisée : service « e2e » de docker-compose.yml.
# Contexte de construction : racine du dépôt (le jeton de développement vient de backend/outils/jeton-dev.sh).
FROM mcr.microsoft.com/playwright:v1.63.0-noble
WORKDIR /depot/e2e
COPY e2e/package.json e2e/package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci --no-audit --no-fund
COPY backend/outils/jeton-dev.sh /depot/backend/outils/jeton-dev.sh
# Lus par les specs : populations d'essai partagées avec le pentest, contrat d'API et fiches de story (porte de complétude VF-37).
COPY pentest/donnees/populations.json /depot/pentest/donnees/populations.json
COPY docs/api/openapi.json /depot/docs/api/openapi.json
COPY docs/stories/ /depot/docs/stories/
COPY e2e/ ./
# Compte sans privilège fourni par l'image Playwright ; les rapports sont écrits dans le volume monté e2e/rapport.
RUN chown -R pwuser:pwuser /depot
USER pwuser
ENV CI=true
ENTRYPOINT ["npx", "playwright", "test"]
