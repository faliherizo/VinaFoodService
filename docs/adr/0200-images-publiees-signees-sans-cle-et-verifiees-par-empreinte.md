# ADR 0200 — Images publiées sur GHCR, signées sans clé, attestées et déployées par empreinte vérifiée

- **Statut :** Accepté · **Date :** 2026-12-23 · **Story :** VF-82 · **Exigences :** ENF-28, ENF-06, ENF-23, ENF-30 (contrôles
  CHG-07, VUL-02)
- **Complète :** [ADR 0010](0010-images-conteneurs.md) (une image par livrable, construite en plusieurs étapes)

## Contexte

Le flux DevSecOps construit l'image de l'API et celle du client web, les analyse (Trivy, porte bloquante sur une vulnérabilité élevée
ou critique corrigeable) et conserve leur nomenclature CycloneDX en artefact. Mais :

- les images ne sont **jamais publiées** : celle qui tournerait en production serait construite ailleurs, sans lien vérifiable avec
  l'analyse ni avec un commit ;
- l'image du client analysée est la cible `demo` (dernière étape du Dockerfile), pas `production` ;
- les images sont construites pour `linux/amd64`, alors que les tâches ECS Fargate sont **ARM64** (`calcul.tf`) ;
- le déploiement (`terraform apply` à la main, `infra/README.md`) désigne les images par **étiquette**, qu'on peut déplacer ;
- le contrôle CHG-07 du cadre de contrôles (« images signées et vérifiées au déploiement ») est « à mettre en place ».

Le dépôt est public, sur GitHub ; les `*.tfvars` d'exemple désignent déjà GHCR.

## Options

### Signature

| Option | Pour | Contre | Retenue |
|---|---|---|---|
| 1. Aucune signature, confiance dans le registre | Rien à faire | Une image substituée ou une étiquette déplacée passe inaperçue ; CHG-07 non servi | Non |
| 2. cosign avec une paire de clés (clé privée en secret du dépôt) | Vérification hors ligne | Secret longue durée à garder, faire tourner et révoquer ; une fuite permet de signer n'importe quoi | Non |
| 3. AWS Signer / Notation | Intégré à ECR | Suppose ECR et un profil de signature AWS (compte dans la chaîne) ; aucune image n'est dans ECR aujourd'hui | Non (réversible si les images passent dans ECR) |
| **4. cosign sans clé (OIDC de GitHub, Fulcio, Rekor)** | Aucune clé stockée ; le certificat nomme le dépôt, le fichier de flux et la branche ; journal de transparence public | Dépend de l'infrastructure publique Sigstore ; vérification avec accès réseau | **Oui** |

### Attestations

Nomenclature CycloneDX (déjà produite par Trivy) attachée par `cosign attest --type cyclonedx` ; provenance SLSA par
`actions/attest-build-provenance` (GitHub, même infrastructure Sigstore), poussée dans le registre à côté de l'image.

### Désignation au déploiement

| Option | Pour | Contre | Retenue |
|---|---|---|---|
| a. Étiquette (`:main`, `:<commit>`) | Lisible | Déplaçable entre la vérification et le tirage par ECS | Non |
| **b. Empreinte (`@sha256:…`), imposée par une validation Terraform** | Ce qui est vérifié est exactement ce qui est tiré | Moins lisible : l'empreinte est donnée par le résumé du passage de publication | **Oui** |

## Décision

1. **Job de publication** (`.github/workflows/_gabarit-publication.yml`), appelé par `devsecops.yml` **sur poussée vers `main` ou
   `develop` seulement**, après toutes les portes (secrets, SAST, dépendances, IaC, images, intrusion). Il est le seul à recevoir
   `packages: write`, `id-token: write` et `attestations: write` ; toute autre tâche garde `contents: read`.
2. Construction **`linux/arm64` sur un exécuteur ARM natif** (`ubuntu-24.04-arm`), cible `production` pour le client ; la même porte
   Trivy est **rejouée** sur les octets mêmes qui sont poussés (l'analyse d'une demande de fusion reste sur `amd64`).
3. Poussée vers `ghcr.io/<propriétaire>/vinafood-api` et `…/vinafood-web`, étiquettes `<commit>` et `<branche>` ; puis, sur
   l'**empreinte** : `cosign sign`, `cosign attest --type cyclonedx`, attestation de provenance. Le résumé du passage donne les deux
   références à déployer.
4. **Identité exigée** à la vérification : `https://github.com/<dépôt>/.github/workflows/_gabarit-publication.yml@refs/heads/(main|develop)`,
   émetteur `https://token.actions.githubusercontent.com`. Une signature émise depuis une branche `feature/**`, une fourche ou un
   autre fichier de flux est refusée.
5. **Déploiement** : `image_api` et `image_web` (racines principale et de relève) doivent être de la forme
   `…@sha256:<64 hexadécimaux>` (validation Terraform). Avant `terraform plan`, `scripts/verifier_images.py --depot <dépôt>
   <fichier.tfvars>` exige signature, nomenclature et provenance pour chaque image (`cosign verify`, `cosign verify-attestation`,
   `gh attestation verify`) ; un refus arrête le déploiement.

## Conséquences

- (+) CHG-07 servi pour son volet technique : l'image en service est rattachée à un commit, au passage qui l'a construite et aux
  portes qu'elle a franchies ; la nomenclature de l'image déployée se lit dans le registre.
- (+) Aucun secret de signature à protéger ni à faire tourner.
- (+) L'image publiée est celle de l'architecture servie (ARM64) et la cible livrée (`production`).
- (−) Une image publiée n'a pas attendu le flux `CI` (essais, couverture), qui est un flux distinct : la procédure de déploiement
  exige aussi un passage `CI` vert pour le commit.
- (−) Deux constructions sur `main` et `develop` (analyse `amd64`, publication `arm64`) ; cache de construction par architecture.
- (−) Dépendance à Sigstore public (Fulcio, Rekor) et à GHCR. Les paquets GHCR sont privés à leur création : les rendre publics, ou
  donner au rôle d'exécution ECS des identifiants de registre, ou recopier les images dans ECR (décision à prendre à la première mise
  en service ; une copie garde son empreinte, donc sa signature).
- (−) La vérification au déploiement est une étape de la procédure, non un contrôle d'admission dans ECS : une personne qui contourne
  la procédure peut déployer une image non vérifiée. Un contrôle d'admission (p. ex. fonction déclenchée par l'enregistrement d'une
  définition de tâche) reste possible.
