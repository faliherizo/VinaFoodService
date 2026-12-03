# ADR 0036 — Fournisseur d'identité OIDC par tenant, tenant déduit de l'émetteur

- **Statut :** Accepté (25 novembre 2026)

## Contexte
La production n'accepte qu'un émetteur OIDC, l'audience n'est pas contrôlée et le tenant vient d'une revendication `locataire` que
Entra ID n'émet pas d'office. Plusieurs organisations, chacune avec son répertoire, doivent se connecter à la même plateforme.

## Options
1. **Un fournisseur par tenant au registre** ; le tenant est déduit de l'émetteur vérifié.
2. **Courtier unique (Keycloak)** fédérant les répertoires et émettant la revendication `locataire`.
3. **Application Entra multi-répertoires** (émetteur commun) et correspondance du répertoire `tid` vers le tenant.

## Décision
**Option 1.** Un émetteur est propre à un répertoire et signé : le tenant ne dépend ni d'un choix à l'écran ni d'une revendication
personnalisée. L'option 2 ajoute un composant critique à exploiter ; elle reste compatible (un royaume par tenant) et sert aux
organisations sans OIDC (annuaire LDAP, ADR 0026). L'option 3 ne sert qu'Entra ID et accepte par défaut tout répertoire.

## Conséquences
- Complète ADR 0004 : le tenant reste issu du jeton, par son émetteur ; la revendication `locataire` n'est plus qu'un contrôle.
- La portée plateforme (ADR 0011) garde son propre émetteur, jamais confondu avec celui d'un tenant.
- L'audience et l'expiration deviennent obligatoires ; les fournisseurs existants doivent déclarer leur audience avant migration.
- Les adresses saisies par l'éditeur sont appelées par le serveur : HTTPS exigé et réseaux internes refusés (SSRF), sauf profil local.

## Liaison entre l'identité externe et le compte
Conception fournie par le responsable du produit ([note](../securite/oidc.md)), adaptée à la plateforme (API sans état, pas de BFF ni de
Redis) :
- table `identite.identite_externe` (tenant, émetteur, sujet externe, utilisateur), unique par tenant, émetteur et sujet, RLS
  forcée ; un utilisateur peut en avoir plusieurs, donc changer de fournisseur sans perdre son compte ;
- l'identifiant externe n'est jamais la clé de l'utilisateur ; pour Entra ID, le sujet externe est `oid` (l'émetteur porte `tid`) ;
- **aucun rattachement par le courriel ni création automatique** : l'administrateur du tenant rattache l'identité au compte, ou la
  personne la rattache par une **invitation** à usage unique et à durée limitée ;
- un compte désactivé dans l'application est refusé même si le fournisseur l'authentifie.

## Mise en œuvre (25 novembre 2026)
- Le fournisseur est une colonne JSONB `fournisseur_identite` du registre des tenants (seule table de la portée plateforme, ADR 0011) ;
  index unique sur l'émetteur. La lecture par émetteur précède l'authentification : elle ne rend que des données de l'éditeur.
- `DecodeurFournisseurs` choisit le fournisseur **actif** par l'émetteur annoncé, vérifie signature (RS256), émetteur, audience,
  expiration et format du sujet, puis **reconstruit** le jeton : tenant, émetteur, sujet externe et sujet du compte rattaché ; aucune
  autre revendication du fournisseur n'est gardée (`portee`, `permissions`, groupes).
- Sans compte rattaché, le sujet devient « non rattache <sujet externe> » : l'espace, interdit dans un sujet inscrit, exclut toute
  confusion ; la personne n'a aucune permission, mais peut lire `GET /connexion/compte` et accepter une invitation.
- Démarrage d'un tenant : le sujet externe désigné par l'éditeur comme administrateur initial vaut rattachement chez l'émetteur
  propre à ce tenant ; il ne reçoit que l'administration des accès.
- Clés : cache de 5 minutes, relecture sur `kid` inconnu au plus toutes les 30 secondes, 2 s de connexion et 3 s de lecture, 64 Kio,
  aucune redirection, HTTPS et adresse publique résolue à l'appel (réseau interne admis en profil local seulement). Clés injoignables :
  401, jamais 500 (E-03).
- L'émetteur configuré par l'environnement (`VINAFOOD_JETON_EMETTEUR`) n'ouvre plus que la console de l'éditeur ; son audience est
  obligatoire (`VINAFOOD_JETON_AUDIENCE`).
- Client : lien direct `/connexion?organisation=<code>`, PKCE S256 et `nonce`, étendue de l'API demandée ; CSP `connect-src` alimentée
  par `VINAFOOD_CSP_CONNEXION` ; relais `/oidc/` restreint au royaume de démonstration (E-14).
- Risques résiduels : un administrateur du tenant peut rattacher une identité qu'il contrôle à un compte plus puissant que le sien (geste
  journalisé, ADR 0013) ; la résolution DNS de l'adresse des clés est contrôlée, pas la connexion qui suit (rebinding DNS).

## Contraintes propres à Entra ID
- Le client doit demander l'étendue de l'API (`api://<API>/<étendue>`) : avec `openid` seul, le jeton vise Graph et ne peut être validé.
- L'API doit demander des jetons v2 (`requestedAccessTokenVersion` = 2) ; `aud` est alors l'identifiant client de l'API.
- Le client est d'une autre origine que le fournisseur : la CSP (`connect-src`) doit nommer les origines des fournisseurs actifs.
- Clés en cache, relues sur `kid` inconnu avec une limite de fréquence.

## Autres décisions du 25 novembre 2026
- E-01 : remplacée le même jour par l'interdiction de s'attribuer un rôle ([ADR 0037](0037-attribution-par-une-autre-personne.md)) :
  la règle « droits détenus » aurait empêché l'administrateur initial, sans accès clinique, de configurer son tenant.
- E-11 : l'archive CSV de portabilité reste fidèle ; un avertissement accompagne l'archive.
- Organisations masquées du choix par défaut, avec un lien direct.
