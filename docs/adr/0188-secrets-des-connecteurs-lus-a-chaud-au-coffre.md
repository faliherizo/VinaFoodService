# ADR 0188 — Secrets des connecteurs lus à chaud au coffre, garde courte et rotation à deux versions

- **Statut :** Accepté · **Date :** 2026-12-20 · **Story :** [VF-61](../stories/VF-61.md) · **Exigences :** EF-09, EF-37, EF-41, ENF-11, ENF-24
- **Complète :** [ADR 0157](0157-connecteurs-fournisseurs-strategies-secrets-au-coffre-ssrf-et-envoi-differe.md) (secrets au coffre,
  disjoncteur), [ADR 0158](0158-avis-de-livraison-entrants-signes-compares-et-offerts-a-la-reception.md) (signature HMAC des avis),
  [ADR 0161](0161-connecteur-financier-strategies-correspondances-et-boite-d-envoi-comptable.md) (secret client OAuth du connecteur
  comptable)

## Contexte

Les connecteurs fournisseurs et comptables désignent leur secret par un **nom** (`ReferenceSecret`) ; la valeur vient du coffre de
l'exploitation. Jusqu'ici, le coffre était une variable d'environnement JSON (`VINAFOOD_ECHANGES_SECRETS`) lue au démarrage : ajouter
ou faire tourner un secret exigeait un redéploiement (conséquence négative inscrite à l'ADR 0157), et la signature HMAC des avis
(ADR 0158) refusait tous les avis du fournisseur entre la rotation chez lui et le redémarrage chez nous.

Il faut lire le secret **au moment de l'usage**, sans appeler le coffre à chaque requête, prendre une rotation en compte sans
redémarrer, accepter pendant la fenêtre de rotation la signature d'un fournisseur qui n'a pas encore adopté la nouvelle version, et
garder les garanties de l'ADR 0157 : aucun secret en base, dans l'API, dans un journal ou un `toString()`, un tenant ne désigne que
les siens, refus par défaut.

## Options

Accès au coffre :
1. **Agent de l'exploitation** (pilote ECS qui réécrit la variable, ou extension de cache de Lambda) : écartée, l'API reste
   redémarrée pour lire une variable, et l'extension n'existe pas pour Fargate.
2. **Client HTTP signé SigV4 écrit à la main** sur `ClientHttpEchanges` : écartée, la signature, la chaîne des justificatifs du rôle
   de la tâche et les codes d'erreur sont à réécrire et à éprouver, alors que le SDK v2 est déjà au pom (stockage objet, ADR 0117).
3. **SDK AWS v2, module `secretsmanager`**, même transport `url-connection-client` que S3 (ni Netty ni Apache du SDK). **Retenue.**

Mise en cache :
- (a) aucune (le coffre à chaque appel) : coût et latence, et un tiers non authentifié ferait interroger le coffre à chaque avis ;
- (b) bibliothèque de cache d'AWS (`aws-secretsmanager-caching-java`) : écartée, horloge non injectable, invalidation ciblée absente ;
- (c) **garde courte en mémoire** dans un service de l'application, horloge injectée, invalidation explicite. **Retenue.**

Vérification pendant la rotation : (i) version courante seule ; (ii) **courante et précédente** (`AWSCURRENT`, `AWSPREVIOUS`) ;
(iii) toutes les versions conservées. **(ii)** : (iii) prolongerait sans borne la validité d'un secret retiré.

## Décision

- **Port** `integration.application.port.CoffreSecrets` : `VersionsSecret lire(LocataireId, ReferenceSecret)` rend la version
  courante et, si le coffre la garde, la précédente (`ValeurSecrete`, affichage toujours masqué). Exceptions typées du domaine :
  `SecretIntrouvable` (code `integration.echanges.secret-absent` : nom inconnu, secret vide, binaire, supprimé ou marqué pour
  suppression) et `CoffreInjoignable` (code `integration.echanges.coffre-injoignable` : délai, réseau, accès refusé, limitation,
  erreur du service). Toutes deux sont des `EchangeEchoue` : **le disjoncteur existant** (3 échecs, 15 min, ADR 0157) s'applique au
  coffre injoignable comme à un fournisseur injoignable, et le journal d'échanges consigne le code.
- **Adaptateurs**, choisis par configuration (`vinafood.echanges.coffre.type`, jamais par une condition du code métier) :
  - `local` (défaut, poste et essais) : `CoffreSecretsLocalAdaptateur`, la variable JSON d'aujourd'hui, version précédente sous
    `<tenant>/<référence>@precedente` ;
  - `aws` (exploitation) : `CoffreSecretsAwsAdaptateur`, `GetSecretValue` de `<préfixe>/<tenant>/<référence>` aux étiquettes
    `AWSCURRENT` puis `AWSPREVIOUS` ; justificatifs du rôle de la tâche ; chaque lecture bornée à 5 s, reprises du SDK comprises.
  - Une **suite de contrat** (`CoffreSecretsContrat`) s'exécute contre les deux ; le coffre distant s'éprouve en plus par
    `CoffreSecretsDistantContrat` (injoignable), à travers le vrai client du SDK face à une doublure HTTP locale du protocole JSON de
    Secrets Manager (aucun appel réseau réel, LocalStack non retenu : aucune autre suite ne l'emploie).
- **Service** `integration.application.service.SecretsConnecteurs` :
  - garde chaque lecture `garde` (5 min par défaut, `VINAFOOD_ECHANGES_COFFRE_GARDE` ; zéro : relu à chaque usage), mesurée par
    l'horloge injectée ; une horloge qui recule fait relire ; un échec du coffre ne laisse rien en mémoire ;
  - `utiliser(…)` : appel sortant authentifié par la **version courante** ; si le fournisseur ou le serveur d'autorisation répond
    **401 ou 403**, l'adaptateur lève `SecretRefuse`, le secret est **relu une seule fois** et l'appel rejoué ; un second refus est
    l'échec d'échange habituel (`refus-fournisseur`, `authentification-refusee`). Rejouer l'envoi d'un bon est sûr : la clé
    d'idempotence est le numéro de commande ;
  - `relireSiPermis(…)` : après une signature entrante refusée, relecture **au plus une fois par `relecture-minimale`** (30 s par
    défaut) par secret, pour qu'un tiers non authentifié ne puisse pas faire interroger le coffre à volonté.
- **Avis entrants** : la signature est comparée, en temps constant, à la version courante **et** à la précédente (les deux toujours
  calculées) ; refusée, le coffre est relu si permis et la comparaison refaite. Secret absent ou **coffre injoignable : 401
  uniforme** de l'ADR 0158 (aucune information sur la condition échouée ; le fournisseur réessaie).
- **Infrastructure** (`infra/terraform/secrets_echanges.tf`) : clé KMS propre aux secrets des connecteurs (rotation annuelle) ;
  politique du rôle de la tâche limitée à `secretsmanager:GetSecretValue` sur
  `arn:aws:secretsmanager:<région>:<compte>:secret:vinafood-<organisme>-<environnement>/echanges/*`, déchiffrement permis par
  `kms:ViaService = secretsmanager.<région>.amazonaws.com` seulement ; même règle à la relève sur les répliques (clé de relève) ;
  variables `VINAFOOD_ECHANGES_COFFRE=aws`, `…_PREFIXE`, `…_REGION` par le module partagé `configuration_api`. Les secrets eux-mêmes
  ne sont jamais des ressources Terraform (aucune valeur dans l'état) : l'exploitation les dépose et les fait tourner
  ([procédure](../exploitation/rotation-des-secrets-des-connecteurs.md)).

## Conséquences

- **Positives** :
  - une rotation est prise en compte sans redémarrage : aussitôt qu'un fournisseur refuse l'ancien secret, au plus tard à
    l'expiration de la garde ; un nouveau connecteur utilise son secret dès qu'il est déposé ;
  - les avis signés avec l'une ou l'autre version sont acceptés pendant la fenêtre de rotation : le fournisseur et le client n'ont
    plus à basculer à la même minute ;
  - le moindre privilège est vérifiable : préfixe par environnement, aucune liste, clé utilisable par Secrets Manager seulement,
    invariants Terraform ;
  - le domaine et la base sont inchangés ; le poste garde la variable JSON.
- **Négatives** :
  - deux appels au coffre par lecture (courante, précédente) et par période de garde, facturés par AWS ; à surveiller si le nombre
    de connecteurs croît fortement ;
  - pendant la garde, un secret **révoqué** au coffre reste utilisé par l'API jusqu'à 5 minutes (ou jusqu'au premier refus du
    fournisseur) ; réduire `VINAFOOD_ECHANGES_COFFRE_GARDE` si l'exploitation l'exige ;
  - pendant la fenêtre de rotation, l'ancienne version reste acceptée en entrée tant que le coffre garde `AWSPREVIOUS` : la retirer
    (procédure) clôt la fenêtre ;
  - un coffre injoignable rend les avis entrants refusés (401) et ouvre le disjoncteur des appels sortants ; aucune valeur périmée
    n'est servie à défaut (choix de sûreté) ;
  - le coffre local ne change pas sans redémarrage : la lecture à chaud ne s'éprouve sur le poste que par les essais ;
  - le secret des comptes de service des annuaires (ADR 0045) reste lu au démarrage : hors périmètre.
