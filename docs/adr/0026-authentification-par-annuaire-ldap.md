# ADR 0026 — Authentification par l'annuaire Active Directory via un fournisseur d'identité OIDC fédéré en LDAP (Keycloak)

- **Statut :** Accepté (arbitrage du 19 novembre 2026), remplacé en partie par l'[ADR 0045](0045-annuaire-ldaps-direct-et-second-facteur-hors-reseau.md)
  (l'API joint désormais l'AD en LDAPS ; Keycloak reste possible) · **Date :** 2026-11-19

## Contexte
DV-4.3 exige l'authentification **par LDAPS et Active Directory** ou en mode local, DV-4.17 une authentification à facteurs
multiples en cas d'exposition à Internet ; la plateforme d'origine exigeait aussi une fin de session par inactivité **paramétrable
par l'organisme** et un verrouillage après un nombre **paramétrable** d'essais infructueux, conservés ici.
L'API est un serveur de ressources : en production, elle n'accepte que les jetons du fournisseur d'identité (`ConfigurationJetonOidc`) ;
deux règles exécutables d'`ArchitectureTest` interdisent tout émetteur de jetons et tout secret partagé hors des profils `local` et
`test`. Le mode d'hébergement reste ouvert (ADR 0024) ; liaison directe ou fédération, et portée du MFA, restent à confirmer.

## Options
1. **Liaison LDAP par la plateforme et jetons émis par la plateforme** : formulaire propre, mais émetteur de jetons et décodeur à secret
   partagé en production — il faudrait assouplir les deux règles de sécurité exécutables.
2. **Fédération directe à AD FS / Entra ID (OIDC)** : aucune pièce de plus, mais dépend d'une fédération que l'organisme n'a pas
   confirmée ; ni l'inactivité ni le verrouillage ne seraient réglables par la plateforme.
3. **Fournisseur d'identité Keycloak livré avec la solution, fédéré à l'Active Directory de l'organisme par LDAP** : l'API reste un
   serveur de ressources OIDC ; le client ouvre la session par le flux *authorization code* avec PKCE.

## Décision
Option 3.
- Un **royaume Keycloak par tenant** ; sa fédération d'utilisateurs LDAP pointe sur l'Active Directory de l'organisme (lecture seule,
  liaison du compte de service conservée par Keycloak, jamais par la plateforme). Le mot de passe n'atteint jamais l'API.
- **Inactivité** : délai d'inactivité de la session SSO du royaume (`ssoSessionIdleTimeout`), réglé par l'administrateur de l'organisme ; le
  client renouvelle son jeton d'accès (durée courte) seulement s'il y a eu activité, et la session s'éteint à l'échéance de l'inactivité.
- **Verrouillage** : détection des attaques par force brute du royaume (nombre d'échecs, durée de verrouillage), réglée par l'organisme.
- Jeton d'accès : revendication `locataire` (UUID du tenant) ajoutée par un *mapper* du client ; le **sujet** de la plateforme est lu
  dans une revendication configurable (`vinafood.securite.jeton.revendication-sujet`, `preferred_username` pour Keycloak, `sub` par défaut),
  normalisée au décodage. Les permissions restent résolues côté serveur.
- En profil `local`, le décodeur accepte, en plus des jetons de démonstration (ADR 0018), ceux du royaume de démonstration (aiguillage
  par l'émetteur) ; en production, `ConfigurationJetonOidc` inchangé dans son principe. **Aucune règle de sécurité n'est assouplie.**
- Démonstration : Keycloak (`start-dev`, royaume importé) et un annuaire OpenLDAP fictif dans la pile conteneurisée.
- CAPTCHA et MFA (DV-4.17) : fonctions de Keycloak, activables par royaume selon l'exposition de l'installation.

## Conséquences
- (+) LDAPS/AD (DV-4.3), inactivité et verrouillage satisfaits par un composant éprouvé, paramétrables par l'organisme ; base de l'OIDC du tenant.
- (+) Une fédération AD FS / Entra ID, si l'organisme l'exige, se branche dans Keycloak (*identity brokering*) ou directement (option 2), sans
  changer l'API.
- (−) Un composant de plus à exploiter (Keycloak, sa base, ses sauvegardes, ses mises à jour de sécurité) dans l'installation dédiée.
- (−) Le formulaire de connexion est celui de Keycloak : son thème et son accessibilité (SGQRI 008) relèvent de la configuration du
  royaume, hors des contrôles axe-core des écrans de la plateforme.
