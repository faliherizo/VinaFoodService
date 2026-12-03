# ADR 0039 — Connexion par compte local : session signée par la plateforme (RS256), hachage Argon2id

- **Statut :** Accepté · **Date :** 2026-11-27 · **Complète :** [ADR 0026](0026-authentification-par-annuaire-ldap.md),
  [ADR 0036](0036-fournisseur-identite-par-tenant.md) · **Story :** [VM-02](../stories/VM-02.md) · **Complété par :**
  [ADR 0044](0044-connexion-locale-nat-duree-absolue-garde-demarrage.md) (NAT des établissements, durée absolue, garde de démarrage)

## Contexte
DV-4.3 et DV-4.5 exigent une authentification **par code utilisateur et mot de passe** en mode local (« gestion interne par
l'administrateur / pilote de la solution »), coexistant par organisme avec l'annuaire LDAPS (VM-06) ; DV-4.6 impose la complexité du
mot de passe et DV-4.7 la réinitialisation en libre-service. L'ADR 0026 confiait tout mot de passe à Keycloak et deux règles
d'`ArchitectureTest` interdisaient hors des profils `local` et `test` **tout émetteur de jetons** et **tout secret partagé**. Or
l'organisme visé n'a pas confirmé l'exploitation d'un Keycloak (ADR 0024, Q-07), le formulaire de Keycloak échappe aux contrôles
d'accessibilité de la plateforme (SGQRI 008) et la politique de mot de passe doit nommer la règle non respectée dans l'interface.

## Options
1. **Comptes locaux dans un royaume Keycloak par tenant** (prolongement de l'ADR 0026) : aucun émetteur dans l'API, mais un composant
   critique de plus pour un organisme qui n'utiliserait que le mode local ; formulaires, messages et accessibilité hors de la plateforme.
2. **Session côté serveur à jeton opaque** (table des sessions, filtre d'authentification dédié) : révocation immédiate, mais une
   seconde chaîne d'authentification à côté du serveur de ressources JWT, que chaque règle de sécurité devrait couvrir deux fois.
3. **Session locale JWT signée par l'API avec une clé asymétrique (RS256)**, vérifiée par la même chaîne que les jetons des
   fournisseurs (`DecodeurParEmetteur` → validateurs → tenant actif → permissions résolues côté serveur), avec un compteur de
   génération par compte qui révoque les sessions au changement de mot de passe.
4. Même chose avec un secret partagé HS256 : interdit hors développement (secret réutilisable par quiconque le lit).

## Décision
**Option 3.**
- L'émetteur `urn:vinafood:session-locale` (configurable) n'est porté que par `EmetteurSessionLocaleAdaptateur` (module `identite`),
  **seule** classe hors des profils `local`/`test` autorisée à dépendre de `JwtEncoder` ; une règle d'`ArchitectureTest` lui interdit
  tout algorithme ou secret symétrique (`SecretKeySpec`, `ImmutableSecret`, `MacAlgorithm`). La règle du secret partagé est inchangée.
- Clé RSA 2048 : clé privée PKCS#8 fournie par le coffre (`VINAFOOD_SESSION_LOCALE_CLE_PRIVEE`, secret
  `<préfixe>/session-locale` créé par Terraform et rempli une fois par l'exploitation : `openssl genpkey -algorithm RSA -pkeyopt
  rsa_keygen_bits:2048`), partagée par toutes les instances ; **absente, l'API refuse de démarrer**. Seuls les profils `local` et
  `test` admettent une paire éphémère. La clé publique ne quitte pas l'API.
- Le compte local est relu **verrouillé** (`SELECT … FOR UPDATE`) dans une unité de travail (port `UniteDeTravail`, ADR 0012) pour la
  vérification du mot de passe et sa redéfinition : des essais concurrents comptent chacun leur échec, et une connexion ne peut pas
  réécrire un mot de passe redéfini entre-temps.
- Une session locale n'est valable que si le compte a toujours la génération du jeton, que l'utilisateur est actif et que la connexion
  locale du tenant est active : désactiver l'un ou l'autre ferme les sessions dès la requête suivante.
- Le jeton ne porte que `iss`, `aud`, `sub`, `locataire`, `generation`, `iat`, `exp` : **aucune permission** ; le tenant y est
  établi par l'API elle-même au moment de la vérification du mot de passe. Le décodeur `DecodeurSessionLocale` vérifie signature,
  émetteur, audience, expiration, sujet, forme du tenant, puis la **génération en vigueur** du compte (port
  `SessionsLocales`) : changer le mot de passe incrémente la génération et révoque toutes les sessions ouvertes.
- Le jeton local est aiguillé **avant** les fournisseurs des tenants : un fournisseur inscrit avec le même émetteur ne peut pas le
  capter. La production reste, pour tous les autres jetons, un serveur de ressources OIDC (ADR 0036 inchangé).
- Mot de passe haché par **Argon2id** (`Argon2PasswordEncoder` de spring-security-crypto ; m = 19 Mio, t = 2, p = 1, sel de 16 octets,
  paramètres minimaux OWASP 2024) ; Bouncy Castle (`bcprov-jdk18on` 1.87, licence MIT) est ajouté pour l'implémentation d'Argon2.
- Le mode de connexion est une **donnée du tenant** (`identite.parametres_connexion_locale`) ; absente, la connexion locale est
  refusée (refus par défaut). Échecs tolérés, délai d'attente maximal, validité du lien et longueur minimale y sont réglés.
- **Pas de verrouillage dur** (arbitrage du 27 novembre 2026, revue de sécurité) : au-delà des échecs tolérés, chaque échec impose un
  **délai progressif** (1 s, 2 s, 4 s…, plafonné au délai maximal du tenant, 15 min par défaut), calculé depuis l'horloge ; pendant le
  délai, toute tentative reçoit le même 401 après une vérification factice de coût égal. Un tiers ne peut donc retarder la personne
  que du délai borné, jamais la bloquer ; une connexion réussie ou la réinitialisation en libre-service remet le compteur à zéro.
- **Consommation de ressources bornée (API4:2023)** :
  - calculs Argon2id simultanés limités par un sémaphore (8 par instance, attente 200 ms) ; au-delà, 503
    `identite.connexion.capacite-depassee` avec `Retry-After`, quel que soit le compte visé ;
  - quotas en fenêtre glissante, en mémoire de chaque instance : 30 demandes par minute et par origine réseau (en-tête
    `X-Forwarded-For` accepté du seul répartiteur), 600 par minute et par organisation ; au-delà, 429
    `identite.connexion.debit-depasse` avec `Retry-After` ; 5 liens par heure et par compte, jamais deux à moins d'une minute ;
  - règle propre du pare-feu applicatif sur `/api/v1/connexion/locale/*` (100 requêtes par 5 min et par adresse), en plus de la
    limite générale.
- **Fin de session** : l'échéance d'une session locale est le délai d'inactivité du tenant (`identite.parametres_session`) ; le client
  la renouvelle après activité (`POST /api/v1/connexion/locale/renouvellement`) ; la déconnexion
  (`POST /api/v1/connexion/locale/deconnexion`) incrémente la génération et ferme toutes les sessions locales du compte.
- La demande de lien répond toujours 202, même en cas de panne interne : une issue différente ne pourrait apparaître que pour un
  compte réel (oracle). L'émission remplace le lien en cours par une insertion `ON CONFLICT`, sans course possible.

## Conséquences
- (+) DV-4.3, 4.5, 4.6, 4.7 servis sans composant supplémentaire ; formulaires de la plateforme, accessibles et traduits.
- (+) Une seule chaîne de vérification et de résolution des permissions pour tous les jetons ; la révocation par génération coûte
  une lecture indexée par requête de session locale, comme la résolution des permissions.
- (−) L'API détient une clé de signature en production : à placer au coffre, à faire tourner (rotation = redémarrage avec la nouvelle
  clé ; les sessions locales en cours sont fermées). Le premier déploiement exige que l'exploitation ait rempli le secret.
- (−) Les quotas applicatifs sont propres à chaque instance : à N instances, le débit permis est N fois le quota ; la règle du pare-feu
  applicatif, commune, borne l'ensemble.
- (−) Une déconnexion ferme toutes les sessions locales de la personne, sur tous ses appareils.
- (−) L'API reçoit des mots de passe : jamais journalisés, jamais dans un `toString()`, jamais dans une commande journalisée
  (ADR 0013) ; le corps de requête n'est consigné nulle part.
- (−) Les verrouillages et réinitialisations ne sont pas encore inscrits au journal des accès (famille « Accès », 10_securite §4) :
  le journal d'accès n'existe pas encore dans le socle ; à livrer avec VM-06.
