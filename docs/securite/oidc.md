La liaison entre un utilisateur de ta base de données applicative et un utilisateur OIDC (Microsoft Entra ID, Keycloak, etc.) se fait généralement par un mécanisme de correspondance d'identité (Identity Mapping).

Le principe fondamental est le suivant :
- OIDC identifie et authentifie la personne.
- La base de données de ton application connaît l'utilisateur métier, ses rôles, ses permissions et ses données.
- Ton application établit une correspondance entre les deux identités.
Il est important de comprendre que cette liaison n'est pas automatiquement créée par OIDC. C'est généralement l'application, ou son service d'identité, qui la gère.
1. Comprendre les deux identités
Prenons un exemple : une application SaaS développée avec Spring Boot et Angular.
Microsoft Entra ID / Keycloak
Identité OIDC
- sub: 8f92a1...
- iss: https://login.microsoftonline.com/...
- email: jean@example.com
- name: Jean Dupont


Service de correspondance d'identité
Base de données applicative
- user_id: 1250
- tenant_id: 45
- email: jean@example.com
- role: ADMIN
- status: ACTIVE


L'application ne doit pas considérer que sub est égal à user_id. Ce sont deux identifiants différents.
2. Comment se fait concrètement la liaison ?
Il existe trois approches principales.

Approche A — Liaison par identifiant OIDC (recommandée)

À la première authentification, ton backend récupère les claims du token ID :
{
  "iss": "https://identity.example.com",
  "sub": "8f92a1-1234-5678",
  "email": "jean@example.com",
  "email_verified": true
}


Il recherche ensuite une correspondance dans une table dédiée :
SELECT user_id
FROM user_identity
WHERE issuer = 'https://identity.example.com'
AND subject = '8f92a1-1234-5678';


Si la correspondance existe, l'application retrouve son utilisateur interne.

Sinon, elle doit appliquer sa politique de création ou de rattachement de compte.

Approche B — Liaison par adresse courriel

Le backend recherche :
SELECT *
FROM app_user
WHERE email = 'jean@example.com';


Si un utilisateur existe, il peut proposer ou effectuer le rattachement.

Attention : une adresse courriel peut changer ou être réattribuée. Elle ne constitue donc pas une clé d'identité durable et ne devrait pas permettre à elle seule un rattachement automatique non vérifié.

Approche C — Provisionnement (SCIM ou synchronisation)

Un système externe crée ou synchronise les utilisateurs dans la base applicative avant leur première connexion.

Par exemple :
- Entra ID crée un utilisateur.
- Un mécanisme de provisioning transmet son identité à l'application.
- Spring Boot crée ou met à jour l'utilisateur métier.
- Lors de la connexion OIDC, le backend retrouve la correspondance.
3. Modèle de données recommandé
Pour une application multi-tenant, je recommande de ne pas ajouter directement oidc_sub dans la table app_user.

Crée plutôt une table user_identity qui permet de rattacher plusieurs fournisseurs d'identité à un même utilisateur métier.

Exemple PostgreSQL :
CREATE TABLE app_user (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    email VARCHAR(255),
    first_name VARCHAR(100),
    last_name VARCHAR(100),
    status VARCHAR(30) NOT NULL
);

CREATE TABLE user_identity (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES app_user(id),

    issuer VARCHAR(500) NOT NULL,
    subject VARCHAR(255) NOT NULL,

    provider VARCHAR(50),
    external_tenant_id VARCHAR(255),

    created_at TIMESTAMP NOT NULL DEFAULT NOW(),

    UNIQUE (issuer, subject)
);


Exemple de données :

Table app_user
id	tenant_id	email
1250	45	jean@example.com

Table user_identity
user_id	provider	issuer	subject
1250	KEYCLOAK	https://auth.vina.com/realms/vina	abc-123
1250	ENTRA_ID	https://login.microsoftonline.com/...	xyz-789

Ainsi, Jean peut utiliser Keycloak ou Entra ID pour accéder au même compte applicatif, sous réserve que les deux identités aient été correctement rattachées.

La contrainte UNIQUE (issuer, subject) empêche qu'une même identité externe soit attribuée à deux comptes internes.

Pour Entra ID, si tu souhaites une correspondance indépendante du client OIDC, tu peux également stocker tid et oid comme identifiants externes. Microsoft documente oid comme identifiant immuable dans un tenant. 
Microsoft Learn+1

4. Processus complet à la connexion
Voici le processus que je mettrais en place avec Spring Boot BFF et Angular.
Authentification et résolution de l'utilisateur
1. Angular
   
   L'utilisateur clique sur « Se connecter ».
2. Identity Provider
   
   Redirection vers Entra ID ou Keycloak. L'utilisateur s'authentifie.
3. Spring Boot BFF
   
   Reçoit le résultat OIDC, valide les tokens, notamment signature, issuer, audience, expiration et nonce.
4. Identity Resolution Service
   
   Extrait iss et sub, puis recherche dans user_identity.
5. Correspondance trouvée ?
   - Oui : récupération du user_id interne.
   - Non : déclenchement du processus de rattachement ou de provisionnement.
6. Authorization Service
   
   Vérifie le statut du compte, le tenant, les rôles et les permissions.
7. Création de session
   
   Création de la session serveur et émission du cookie HttpOnly, Secure, SameSite.
Utilisateur authentifié et autorisé

La distinction est importante : être authentifié par Entra ID ne signifie pas automatiquement être autorisé à accéder à ton application.
5. Que faire lorsqu'il n'existe aucune correspondance ?
C'est ici que se trouve la principale décision d'architecture.

Je distingue trois situations :
Situation	Comportement
Utilisateur déjà connu	Connexion directe
Utilisateur préexistant sans identité OIDC	Rattachement après vérification
Nouvel utilisateur	Création selon les règles d'inscription

Exemple : Jean existe déjà dans ta base métier avec user_id = 1250, mais il n'a jamais utilisé Entra ID.

Lors de sa première connexion :
1. Entra ID authentifie Jean.
2. Spring Boot ne trouve pas son identité dans user_identity.
3. Le backend ne doit pas créer aveuglément un deuxième compte.
4. Il recherche éventuellement un compte existant à partir du courriel comme indice.
5. Il exige une preuve de possession du compte existant (invitation, authentification précédente ou validation administrateur).
6. Il associe l'identité OIDC à user_id = 1250.
Attention : ne rattache jamais automatiquement un compte existant uniquement parce que l'adresse courriel du token correspond. Même avec email_verified=true, cela ne prouve pas que la personne possède déjà le compte applicatif.
6. Comment Entra ID et Keycloak gèrent-ils cela ?
Les deux fonctionnent selon le même principe OIDC, mais leurs identifiants présentent quelques particularités.
Élément	Microsoft Entra ID	Keycloak
Identifiant OIDC	sub	sub
Identifiant utilisateur interne	oid	ID utilisateur Keycloak
Tenant / domaine	tid	Realm
Adresse courriel	email	email
Groupes / rôles	Groups, App Roles	Groups, Realm Roles, Client Roles

Microsoft Entra ID

Pour identifier un utilisateur de façon commune à plusieurs applications dans un même tenant, utilise :
tid + oid


Le sub est également stable, mais peut être différent selon le client OIDC.

Keycloak

Keycloak possède son propre identifiant utilisateur. Lorsqu'il émet un ID Token, le claim sub identifie le sujet auprès de ton application.

Si tu utilises plusieurs realms, il faut tenir compte de l'issuer pour éviter les collisions.

Documentation :
- OpenID Connect Core – identification par iss et sub
- Microsoft Entra ID – ID Token Claims
- Keycloak – documentation officielle
7. Ma recommandation pour ton architecture SaaS Vina IT Solution
Je privilégierais cette architecture :








scalekit.com


- Angular : interface utilisateur.
- Spring Boot BFF : authentification OIDC.
- Identity Resolution Service : correspondance entre identités externes et utilisateurs internes.
- User Management Service : gestion des utilisateurs métier.
- Authorization Service : rôles, permissions et tenants.
- PostgreSQL : stockage des utilisateurs et des identités.
- Redis : sessions utilisateurs.
Je recommande aussi les règles suivantes :
1. L'identité OIDC ne doit jamais être la clé primaire de ton utilisateur métier.
2. Un utilisateur peut avoir plusieurs identités externes.
3. Un utilisateur ne peut pas être rattaché à un autre tenant sans autorisation explicite.
4. Le changement de fournisseur OIDC ne doit pas entraîner la perte du compte métier.
5. La désactivation d'un compte dans ton application doit bloquer son accès même si Entra ID ou Keycloak continue de l'authentifier.
Le principe architectural à retenir :

OIDC Identity → User Identity Mapping → Application User → Tenant → Roles & Permissions

C'est cette séparation qui te permettra de changer de fournisseur d'identité (Keycloak, Entra ID, SAG du gouvernement du Québec, etc.) sans modifier le modèle métier de ton SaaS.