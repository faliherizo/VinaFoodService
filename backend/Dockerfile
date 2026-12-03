# syntax=docker/dockerfile:1.7
# Image de l'API VinaFoodService. Les tests ne s'exécutent pas ici : ils exigent Testcontainers (PostgreSQL réel) et tournent dans la
# chaîne d'intégration (`./mvnw verify`) avant la construction de l'image, qui n'en reprend que l'artefact.
# Construction : docker build -t vinafood-api backend/

FROM eclipse-temurin:25-jdk AS construction
WORKDIR /src
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY config/ config/
# Dépendances dans une couche distincte : un changement de code ne les retélécharge pas.
RUN --mount=type=cache,target=/root/.m2 ./mvnw -q -B dependency:go-offline
COPY src/ src/
RUN --mount=type=cache,target=/root/.m2 ./mvnw -q -B -DskipTests package \
    && java -Djarmode=tools -jar target/vinafood-api-*.jar extract --layers --launcher --destination /extrait

FROM eclipse-temurin:25-jre AS execution
# curl : sonde de santé seulement. Compte sans privilège : l'API n'a besoin d'aucun droit système.
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/* \
    && groupadd --system vinafood && useradd --system --gid vinafood --no-create-home vinafood
WORKDIR /app
# Couches de la moins à la plus changeante (cache des registres).
COPY --from=construction /extrait/dependencies/ ./
COPY --from=construction /extrait/spring-boot-loader/ ./
COPY --from=construction /extrait/snapshot-dependencies/ ./
COPY --from=construction /extrait/application/ ./
USER vinafood
# 2575 : écouteurs MLLP (ST-15), seulement si l'installation en déclare.
EXPOSE 8121 2575
# Aucun secret dans l'image : base, clés de chiffrement et émetteur de jetons sont fournis à l'exécution
# (VINAFOOD_DB_URL, VINAFOOD_DB_MOT_DE_PASSE, VINAFOOD_CHIFFREMENT_CLE_MAITRESSE… — voir application.yml).
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
HEALTHCHECK --interval=10s --timeout=3s --start-period=90s --retries=6 \
    CMD curl -fsS http://localhost:8121/actuator/health || exit 1
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
