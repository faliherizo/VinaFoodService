# Composantes tierces, licences et nomenclature logicielle (SBOM)

Exigences : ENF-01 (architecture cible : composants, éléments fournis par des tiers, licences), ENF-06 (composantes tierces :
affichage, qualité, exploitation, cycle de vie, essais). Où sont les données que ces composantes touchent :
[lieux des données](../exploitation/lieux-des-donnees.md).

## 1. En bref

- **Aucune composante tierce fonctionnelle.** Toutes les fonctions (recettes, coûts, menus, prévision, commandes, inventaire,
  finances, rapports) sont du code de l'éditeur, dans un seul monolithe modulaire. Il n'y a ni place de marché, ni module
  d'un autre éditeur à installer, à licencier ou à faire soutenir par un tiers.
- **Aucune licence ni aucun coût additionnel pour le client.** Les bibliothèques sont libres ; les services d'infrastructure
  sont compris dans l'abonnement.
- Les dépendances logicielles sont **inventoriées** à chaque construction : nomenclature CycloneDX des deux images livrées,
  produite et conservée par la CI (§ 5).

## 2. Services d'infrastructure (hébergeur)

Tous les services sont ceux d'Amazon Web Services, dans ca-central-1 et ca-west-1, décrits par
[`infra/terraform/`](../../infra/terraform/). Les rapports d'assurance de l'hébergeur (SOC 1, SOC 2, ISO 27001, 27017, 27018)
couvrent ces services.

| Service | Rôle | Remplaçable par |
|---|---|---|
| ECS Fargate (ARM64) | Exécute les deux conteneurs : `api` et `web` | Tout orchestrateur de conteneurs (variante sur site : `docker compose`) |
| RDS for PostgreSQL 17, Multi-AZ | Base de données | Tout PostgreSQL 17 |
| S3 | Documents (photographies, exports), journaux d'accès | Tout stockage objet compatible S3 (MinIO en local) |
| KMS | Clés de chiffrement au repos, rotation annuelle | — |
| Secrets Manager | Secrets de l'application (base, chiffrement, sessions, comptes de service) | Coffre du site |
| Application Load Balancer, WAF | Terminaison TLS 1.2 et 1.3, pare-feu applicatif, limites de débit | Répartiteur et pare-feu du site |
| AWS Backup | Sauvegardes quotidiennes et mensuelles, coffre verrouillé, copie vers la relève | Sauvegarde du site |
| CloudWatch, Synthetics, SNS | Journaux, métriques, alarmes, sonde de disponibilité, avis d'exploitation | Prometheus (règles fournies : [surveillance préventive](../exploitation/surveillance-preventive.md)) |
| Certificate Manager | Certificats TLS | — |
| VPC, IAM | Réseau privé, passerelles, groupes de sécurité ; rôles à moindre privilège | Réseau et comptes de service du site |

## 3. Services de tiers en dehors de l'hébergeur

| Service | Rôle | Données | Statut |
|---|---|---|---|
| Fournisseur d'identité **du client** (OIDC ; SCIM 2.0 ; option LDAPS) | Authentification, comptes, groupes | Identité des utilisateurs | Choisi et exploité par le client |
| Système comptable **du client** | Budgets, engagements, factures, paiements | Pièces financières | Exploité par le client ; connecteur configuré par tenant |
| Systèmes des **fournisseurs** de denrées | Listes de prix, bons de commande, avis de livraison | Commandes et prix | Exploités par chaque fournisseur ; connecteur configuré par tenant |
| Relais de courriel | Avis et bons de commande | Destinataire, objet, corps | Retenu par l'éditeur à l'adjudication ; hébergé au Canada |
| Outil de billetterie | Pannes, déficiences, demandes | Billets | Retenu par l'éditeur ; critères : [billetterie](../exploitation/billetterie.md) |
| GitHub (dépôt, CI, registre d'images `ghcr.io`) | Code source, construction, images | Code seulement, aucune donnée de tenant | Éditeur |

Aucun service météo n'est raccordé à ce jour (le facteur « météo » de la prévision est annoncé « non disponible »).

## 4. Bibliothèques et images

### 4.1 Images livrées

| Image | Base | Licence de la base | Contenu |
|---|---|---|---|
| `vinafood-api` | `eclipse-temurin:25-jre` | GPL-2.0 avec exception Classpath | API Java (Spring Boot), migrations Liquibase |
| `vinafood-web` | `nginxinc/nginx-unprivileged:1.31-alpine` | BSD-2-Clause (nginx) | Client web compilé (fichiers statiques), relais `/api` |

La pile locale de développement ajoute PostgreSQL 17, Keycloak, OpenLDAP et un bac à sable de fédération : aucun ne fait partie
des images livrées.

### 4.2 Serveur (Java) — dépendances directes principales

| Composante | Version | Licence | Usage |
|---|---|---|---|
| Spring Boot (web MVC, sécurité OAuth 2.0, JDBC, Data JPA, Liquibase, Actuator, Mail) | 4.1.3 | Apache-2.0 | Cadre de l'application |
| Spring Framework | 7.0.11 | Apache-2.0 | Noyau |
| Spring Security | 7.1.3 | Apache-2.0 | Authentification, autorisation |
| Hibernate ORM | 7.4.15 | Apache-2.0 | Persistance des nouveaux modules (ADR 0009) |
| Pilote JDBC PostgreSQL | 42.7.14 | BSD-2-Clause | Accès à la base |
| **Liquibase** | 5.0.4 | **FSL-1.1-ALv2** | Migrations du schéma (voir § 6) |
| springdoc-openapi | 3.1.1 | Apache-2.0 | Contrat OpenAPI |
| Micrometer (registre Prometheus) | 1.17.3 | Apache-2.0 | Métriques |
| AWS SDK for Java v2 (S3, Secrets Manager) | 2.60.0 | Apache-2.0 | Stockage des documents ; secrets des connecteurs lus au coffre |
| UnboundID LDAP SDK | 7.0.5 | Apache-2.0 (au choix) | Annuaire LDAPS |
| Bouncy Castle (bcprov, bcpkix) | 1.87 | Bouncy Castle (de type MIT) | Cryptographie |
| Apache PDFBox | 3.0.8 | Apache-2.0 | Bons de commande PDF |
| Apache POI (OOXML) | 5.4.1 | Apache-2.0 | Exports et gabarits tableur |
| OpenCSV | 5.12.0 | Apache-2.0 | Fichiers CSV (prix, reprise) |
| AspectJ Weaver | 1.9.27 | EPL-2.0 | Journaux de configuration et des saisies par interception |
| Logback | 1.5.38 | EPL-2.0 ou LGPL-2.1 | Journalisation (SLF4J) |

Les dépendances d'essai (JUnit, Testcontainers, ArchUnit, Cucumber, PIT) ne sont pas livrées.

### 4.3 Serveur — synthèse des licences (dépendances livrées, directes et transitives)

Instantané du 6 décembre 2026 : **180 composantes**, inventaire complet en [annexe](#annexe--inventaire-des-dépendances-du-serveur).

| Licence | Composantes |
|---|---|
| Apache-2.0 | 152 |
| BSD-3-Clause (EDL-1.0) | 7 |
| Bouncy Castle (MIT) | 3 |
| MIT | 3 |
| EPL-2.0 ou LGPL-2.1 | 2 |
| BSD-3-Clause | 2 |
| EPL-2.0 ou GPL-2.0 avec exception Classpath | 2 |
| EPL-2.0 ou GPL-2.0 avec exception Classpath ; EDL-1.0 | 2 |
| BSD-2-Clause | 2 |
| Apache-2.0 (au choix, parmi GPL-2.0, LGPL-2.1, licence libre UnboundID) | 1 |
| EPL-2.0 ou EDL-1.0 | 1 |
| EPL-2.0 | 1 |
| FSL-1.1-ALv2 | 1 |
| MIT-0 | 1 |

Aucune licence à réciprocité forte (GPL sans exception, AGPL) n'est liée à l'application : les composantes offertes sous GPL le
sont aussi sous une licence permissive (Jakarta EE : exception Classpath ; UnboundID : Apache-2.0), dont l'éditeur se prévaut.

### 4.4 Client web (TypeScript) — dépendances livrées

| Composante | Version | Licence |
|---|---|---|
| React, React DOM | 19.3.0 | MIT |
| React Router | 8.5.3 | MIT |
| TanStack Query | 5.104.0 | MIT |
| i18next, react-i18next | 26.4.2, 17.0.15 | MIT |
| oidc-client-ts (et jwt-decode) | 3.5.0 (4.0.0) | Apache-2.0 (MIT) |
| Transitives : `@remix-run/route-pattern`, `cookie-es`, `html-parse-stringify`, `use-sync-external-store` | — | MIT |

Les outils de construction et d'essai (Vite, TypeScript, ESLint, Vitest, Stryker, Playwright, axe-core) ne sont pas livrés. Aucun
service tiers n'est appelé par le navigateur, hormis le fournisseur d'identité du client.

## 5. Nomenclature logicielle (SBOM) — commandes reproductibles

| Quand | Commande | Produit |
|---|---|---|
| **Chaque construction** (CI, flux `DevSecOps`, gabarit `_gabarit-images.yml`) | Trivy sur les deux images construites | `sbom-api.cdx.json`, `sbom-web.cdx.json` (CycloneDX), conservés en artefact avec l'analyse de vulnérabilités |
| **Chaque publication** (poussée vers `main` ou `develop`, gabarit `_gabarit-publication.yml`, [ADR 0200](../adr/0200-images-publiees-signees-sans-cle-et-verifiees-par-empreinte.md)) | Trivy sur les images ARM64 publiées ; `cosign attest --type cyclonedx` | Nomenclature attestée sur l'empreinte de l'image dans GHCR : `cosign verify-attestation --type cyclonedx …` la rend, signée, pour l'image déployée |
| Sur le poste, serveur | `cd backend && ./mvnw org.cyclonedx:cyclonedx-maven-plugin:2.9.1:makeAggregateBom -DoutputFormat=json -DincludeTestScope=false` | `backend/target/bom.json` (le greffon exige l'accès au dépôt Maven) |
| Sur le poste, serveur, hors ligne | `cd backend && ./mvnw -o dependency:list -DincludeScope=runtime` | Liste des coordonnées (source de l'annexe) |
| Sur le poste, client web | `cd frontend && npm sbom --sbom-format cyclonedx --omit dev --package-lock-only` | Nomenclature CycloneDX lue du fichier de verrouillage |

La nomenclature des **images** fait foi : c'est elle qu'on interroge le jour où un avis de vulnérabilité paraît, car elle
contient aussi les paquets du système de base.

## 6. Gestion des composantes tierces (ENF-06)

| Volet | Pratique |
|---|---|
| **Affichage** | Ce document, l'annexe et les nomenclatures CycloneDX de chaque version, remis au client sur demande et à chaque version majeure |
| **Qualité** | Versions épinglées (aucune plage) ; entrée d'une nouvelle dépendance par décision d'architecture (ADR) et revue par un pair ; analyse des vulnérabilités connues à chaque poussée (Trivy, `npm audit`, OWASP Dependency-Check), bloquante pour une vulnérabilité élevée ou critique corrigeable ; analyse des licences à l'entrée |
| **Exploitation** | L'éditeur soutient seul la solution : une défaillance d'une bibliothèque est traitée comme un défaut de l'éditeur, selon la [procédure des sévérités](../exploitation/procedure-severites.md). L'hébergeur est soutenu par le contrat de soutien de l'éditeur |
| **Cycle de vie** | Mise à jour mensuelle des dépendances (Dependabot, demandes groupées par écosystème, `.github/dependabot.yml`) ; vigie quotidienne des avis et balayage hebdomadaire des images publiées (`balayage.yml`) ; correctif de sécurité selon la sévérité ; une montée de version majeure suit le même parcours qu'un changement de l'éditeur (essais, portes de qualité, notes de version) ; versions en fin de vie remplacées avant leur fin de soutien |
| **Essais** | Les composantes ne s'activent pas séparément : le client les éprouve dans l'environnement de recette, avec la version qui ira en production |

**Liquibase 5 (FSL-1.1-ALv2).** Depuis la version 5, Liquibase Community est publié sous la *Functional Source License*, qui
interdit un « usage concurrent » (offrir un produit qui concurrence Liquibase) et devient Apache-2.0 deux ans après chaque
version. Migrer le schéma de sa propre application n'est pas un usage concurrent ; l'éditeur fait néanmoins **confirmer cette
lecture par un conseiller juridique** et garde une option de repli : la version 4.x (Apache-2.0) ou Flyway, avec les mêmes
changesets SQL formatés.

## 7. Points ouverts

- ~~Aucune mise à jour automatisée des dépendances~~ : Dependabot, mensuel et groupé (`.github/dependabot.yml`, VF-82). Les images
  d'outils lancées par `docker run` dans la CI (Trivy, gitleaks, Semgrep) restent mises à jour à la main.
- L'analyse des licences est manuelle : l'ajouter à la porte des dépendances (refus des licences non admises).
- Confirmation juridique de l'usage de Liquibase 5 sous FSL (§ 6).

## Annexe — inventaire des dépendances du serveur

Source : `./mvnw -o dependency:list -DincludeScope=runtime` (180 composantes livrées) ; licences lues dans les POM des
composantes. Instantané du 6 décembre 2026 ; la nomenclature CycloneDX de l'image fait foi.

| Composante | Version | Licence |
|---|---|---|
| `ch.qos.logback:logback-classic` | 1.5.38 | EPL-2.0 ou LGPL-2.1 |
| `ch.qos.logback:logback-core` | 1.5.38 | EPL-2.0 ou LGPL-2.1 |
| `com.fasterxml.jackson.core:jackson-annotations` | 2.21 | Apache-2.0 |
| `com.fasterxml.jackson.core:jackson-core` | 2.21.8 | Apache-2.0 |
| `com.fasterxml.jackson.core:jackson-databind` | 2.21.8 | Apache-2.0 |
| `com.fasterxml.jackson.dataformat:jackson-dataformat-yaml` | 2.21.8 | Apache-2.0 |
| `com.fasterxml.jackson.datatype:jackson-datatype-jsr310` | 2.21.8 | Apache-2.0 |
| `com.fasterxml:classmate` | 1.7.3 | Apache-2.0 |
| `com.github.virtuald:curvesapi` | 1.08 | BSD-3-Clause |
| `com.nimbusds:nimbus-jose-jwt` | 10.9.1 | Apache-2.0 |
| `com.opencsv:opencsv` | 5.12.0 | Apache-2.0 |
| `com.sun.istack:istack-commons-runtime` | 4.1.2 | BSD-3-Clause (EDL-1.0) |
| `com.unboundid:unboundid-ldapsdk` | 7.0.5 | Apache-2.0 (au choix, parmi GPL-2.0, LGPL-2.1, licence libre UnboundID) |
| `com.zaxxer:HikariCP` | 7.0.2 | Apache-2.0 |
| `com.zaxxer:SparseBitSet` | 1.3 | Apache-2.0 |
| `commons-codec:commons-codec` | 1.21.0 | Apache-2.0 |
| `commons-io:commons-io` | 2.18.0 | Apache-2.0 |
| `commons-logging:commons-logging` | 1.3.6 | Apache-2.0 |
| `io.micrometer:micrometer-commons` | 1.17.3 | Apache-2.0 |
| `io.micrometer:micrometer-core` | 1.17.3 | Apache-2.0 |
| `io.micrometer:micrometer-jakarta9` | 1.17.3 | Apache-2.0 |
| `io.micrometer:micrometer-observation` | 1.17.3 | Apache-2.0 |
| `io.micrometer:micrometer-registry-prometheus` | 1.17.3 | Apache-2.0 |
| `io.prometheus:prometheus-metrics-config` | 1.7.0 | Apache-2.0 |
| `io.prometheus:prometheus-metrics-core` | 1.7.0 | Apache-2.0 |
| `io.prometheus:prometheus-metrics-exposition-formats` | 1.7.0 | Apache-2.0 |
| `io.prometheus:prometheus-metrics-exposition-textformats` | 1.7.0 | Apache-2.0 |
| `io.prometheus:prometheus-metrics-model` | 1.7.0 | Apache-2.0 |
| `io.prometheus:prometheus-metrics-tracer-common` | 1.7.0 | Apache-2.0 |
| `io.swagger.core.v3:swagger-annotations-jakarta` | 2.2.55 | Apache-2.0 |
| `io.swagger.core.v3:swagger-core-jakarta` | 2.2.55 | Apache-2.0 |
| `io.swagger.core.v3:swagger-models-jakarta` | 2.2.55 | Apache-2.0 |
| `jakarta.activation:jakarta.activation-api` | 2.1.4 | BSD-3-Clause (EDL-1.0) |
| `jakarta.annotation:jakarta.annotation-api` | 3.0.0 | EPL-2.0 ou GPL-2.0 avec exception Classpath |
| `jakarta.inject:jakarta.inject-api` | 2.0.1 | Apache-2.0 |
| `jakarta.mail:jakarta.mail-api` | 2.1.5 | EPL-2.0 ou GPL-2.0 avec exception Classpath ; EDL-1.0 |
| `jakarta.persistence:jakarta.persistence-api` | 3.2.0 | EPL-2.0 ou EDL-1.0 |
| `jakarta.transaction:jakarta.transaction-api` | 2.0.1 | EPL-2.0 ou GPL-2.0 avec exception Classpath |
| `jakarta.validation:jakarta.validation-api` | 3.1.1 | Apache-2.0 |
| `jakarta.xml.bind:jakarta.xml.bind-api` | 4.0.5 | BSD-3-Clause (EDL-1.0) |
| `net.bytebuddy:byte-buddy` | 1.18.17 | Apache-2.0 |
| `org.antlr:antlr4-runtime` | 4.13.2 | BSD-3-Clause |
| `org.apache.commons:commons-collections4` | 4.4 | Apache-2.0 |
| `org.apache.commons:commons-compress` | 1.27.1 | Apache-2.0 |
| `org.apache.commons:commons-lang3` | 3.20.0 | Apache-2.0 |
| `org.apache.commons:commons-math3` | 3.6.1 | Apache-2.0 |
| `org.apache.commons:commons-text` | 1.15.0 | Apache-2.0 |
| `org.apache.httpcomponents.client5:httpclient5` | 5.6.5 | Apache-2.0 |
| `org.apache.httpcomponents.core5:httpcore5-h2` | 5.4.4 | Apache-2.0 |
| `org.apache.httpcomponents.core5:httpcore5` | 5.4.4 | Apache-2.0 |
| `org.apache.logging.log4j:log4j-api` | 2.25.5 | Apache-2.0 |
| `org.apache.logging.log4j:log4j-to-slf4j` | 2.25.5 | Apache-2.0 |
| `org.apache.pdfbox:fontbox` | 3.0.8 | Apache-2.0 |
| `org.apache.pdfbox:pdfbox-io` | 3.0.8 | Apache-2.0 |
| `org.apache.pdfbox:pdfbox` | 3.0.8 | Apache-2.0 |
| `org.apache.poi:poi-ooxml-lite` | 5.4.1 | Apache-2.0 |
| `org.apache.poi:poi-ooxml` | 5.4.1 | Apache-2.0 |
| `org.apache.poi:poi` | 5.4.1 | Apache-2.0 |
| `org.apache.tomcat.embed:tomcat-embed-core` | 11.0.29 | Apache-2.0 |
| `org.apache.tomcat.embed:tomcat-embed-el` | 11.0.29 | Apache-2.0 |
| `org.apache.tomcat.embed:tomcat-embed-websocket` | 11.0.29 | Apache-2.0 |
| `org.apache.xmlbeans:xmlbeans` | 5.3.0 | Apache-2.0 |
| `org.aspectj:aspectjweaver` | 1.9.27 | EPL-2.0 |
| `org.bouncycastle:bcpkix-jdk18on` | 1.87 | Bouncy Castle (MIT) |
| `org.bouncycastle:bcprov-jdk18on` | 1.87 | Bouncy Castle (MIT) |
| `org.bouncycastle:bcutil-jdk18on` | 1.87 | Bouncy Castle (MIT) |
| `org.checkerframework:checker-qual` | 3.55.1 | MIT |
| `org.eclipse.angus:angus-activation` | 2.0.3 | BSD-3-Clause (EDL-1.0) |
| `org.eclipse.angus:angus-mail` | 2.0.5 | EPL-2.0 ou GPL-2.0 avec exception Classpath ; EDL-1.0 |
| `org.glassfish.jaxb:jaxb-core` | 4.0.9 | BSD-3-Clause (EDL-1.0) |
| `org.glassfish.jaxb:jaxb-runtime` | 4.0.9 | BSD-3-Clause (EDL-1.0) |
| `org.glassfish.jaxb:txw2` | 4.0.9 | BSD-3-Clause (EDL-1.0) |
| `org.hdrhistogram:HdrHistogram` | 2.2.2 | BSD-2-Clause |
| `org.hibernate.models:hibernate-models` | 1.1.2 | Apache-2.0 |
| `org.hibernate.orm:hibernate-core` | 7.4.15.Final | Apache-2.0 |
| `org.hibernate.validator:hibernate-validator` | 9.1.6.Final | Apache-2.0 |
| `org.jboss.logging:jboss-logging` | 3.6.3.Final | Apache-2.0 |
| `org.jspecify:jspecify` | 1.0.1 | Apache-2.0 |
| `org.liquibase:liquibase-core` | 5.0.4 | FSL-1.1-ALv2 |
| `org.postgresql:postgresql` | 42.7.14 | BSD-2-Clause |
| `org.reactivestreams:reactive-streams` | 1.0.4 | MIT-0 |
| `org.slf4j:jul-to-slf4j` | 2.0.20 | MIT |
| `org.slf4j:slf4j-api` | 2.0.20 | MIT |
| `org.springdoc:springdoc-openapi-starter-common` | 3.1.1 | Apache-2.0 |
| `org.springdoc:springdoc-openapi-starter-webmvc-api` | 3.1.1 | Apache-2.0 |
| `org.springframework.boot:spring-boot-actuator-autoconfigure` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-actuator` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-autoconfigure` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-data-commons` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-data-jpa` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-health` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-hibernate` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-http-converter` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-jackson` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-jdbc` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-jpa` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-liquibase` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-mail` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-micrometer-metrics` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-micrometer-observation` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-persistence` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-security-oauth2-resource-server` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-security` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-servlet` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-sql` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-starter-actuator` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-starter-data-jpa` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-starter-jackson` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-starter-jdbc` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-starter-liquibase` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-starter-logging` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-starter-mail` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-starter-micrometer-metrics` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-starter-security-oauth2-resource-server` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-starter-security` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-starter-tomcat-runtime` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-starter-tomcat` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-starter-webmvc` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-starter` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-tomcat` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-transaction` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-validation` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-web-server` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot-webmvc` | 4.1.3 | Apache-2.0 |
| `org.springframework.boot:spring-boot` | 4.1.3 | Apache-2.0 |
| `org.springframework.data:spring-data-commons` | 4.1.3 | Apache-2.0 |
| `org.springframework.data:spring-data-jpa` | 4.1.3 | Apache-2.0 |
| `org.springframework.security:spring-security-config` | 7.1.3 | Apache-2.0 |
| `org.springframework.security:spring-security-core` | 7.1.3 | Apache-2.0 |
| `org.springframework.security:spring-security-crypto` | 7.1.3 | Apache-2.0 |
| `org.springframework.security:spring-security-oauth2-core` | 7.1.3 | Apache-2.0 |
| `org.springframework.security:spring-security-oauth2-jose` | 7.1.3 | Apache-2.0 |
| `org.springframework.security:spring-security-oauth2-resource-server` | 7.1.3 | Apache-2.0 |
| `org.springframework.security:spring-security-web` | 7.1.3 | Apache-2.0 |
| `org.springframework:spring-aop` | 7.0.11 | Apache-2.0 |
| `org.springframework:spring-aspects` | 7.0.11 | Apache-2.0 |
| `org.springframework:spring-beans` | 7.0.11 | Apache-2.0 |
| `org.springframework:spring-context-support` | 7.0.11 | Apache-2.0 |
| `org.springframework:spring-context` | 7.0.11 | Apache-2.0 |
| `org.springframework:spring-core` | 7.0.11 | Apache-2.0 |
| `org.springframework:spring-expression` | 7.0.11 | Apache-2.0 |
| `org.springframework:spring-jdbc` | 7.0.11 | Apache-2.0 |
| `org.springframework:spring-orm` | 7.0.11 | Apache-2.0 |
| `org.springframework:spring-tx` | 7.0.11 | Apache-2.0 |
| `org.springframework:spring-web` | 7.0.11 | Apache-2.0 |
| `org.springframework:spring-webmvc` | 7.0.11 | Apache-2.0 |
| `org.yaml:snakeyaml` | 2.6 | Apache-2.0 |
| `software.amazon.awssdk:annotations` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:apache5-client` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:arns` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:auth` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:aws-core` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:aws-query-protocol` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:aws-xml-protocol` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:checksums-spi` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:checksums` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:crt-core` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:endpoints-spi` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:eventstream` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:http-auth-aws-eventstream` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:http-auth-aws` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:http-auth-spi` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:http-auth` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:http-client-spi` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:identity-spi` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:json-utils` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:metrics-spi` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:profiles` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:protocol-core` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:regions` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:retries-spi` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:retries` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:s3` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:sdk-core` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:secretsmanager` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:third-party-jackson-core` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:url-connection-client` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:utils-lite` | 2.60.0 | Apache-2.0 |
| `software.amazon.awssdk:utils` | 2.60.0 | Apache-2.0 |
| `tools.jackson.core:jackson-core` | 3.1.8 | Apache-2.0 |
| `tools.jackson.core:jackson-databind` | 3.1.8 | Apache-2.0 |
