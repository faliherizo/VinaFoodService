# syntax=docker/dockerfile:1.7
# Outillage de performance (PERF-01) : JMeter 5.6.3, Python 3, curl (sonde de l'API), openssl (jeton). Le dépôt est monté sur /depot à l'exécution
# (plans, CSV, document des SLO lu par verifier-slo) : l'image ne contient que les outils.
FROM eclipse-temurin:25-jre
ARG JMETER_VERSION=5.6.3
ARG JMETER_SHA512=5978a1a35edb5a7d428e270564ff49d2b1b257a65e17a759d259a9283fc17093e522fe46f474a043864aea6910683486340706d745fcdf3db1505fd71e689083
RUN apt-get update \
    && apt-get install -y --no-install-recommends python3 openssl curl \
    && rm -rf /var/lib/apt/lists/* \
    && curl -fsSL -o /tmp/jmeter.tgz "https://archive.apache.org/dist/jmeter/binaries/apache-jmeter-${JMETER_VERSION}.tgz" \
    && echo "${JMETER_SHA512}  /tmp/jmeter.tgz" | sha512sum -c - \
    && tar -xzf /tmp/jmeter.tgz -C /opt && rm /tmp/jmeter.tgz \
    && ln -s /opt/apache-jmeter-${JMETER_VERSION}/bin/jmeter /usr/local/bin/jmeter
# Compte sans privilège : les rapports sont écrits dans le dépôt monté (perf/rapports).
RUN useradd --system --uid 10001 --create-home jmeter
USER jmeter
WORKDIR /depot/perf
ENTRYPOINT ["outils/executer.sh"]
