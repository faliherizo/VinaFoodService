# ADR 0111 — Provisionnement SCIM 2.0 par tenant, rôles portés par les groupes provisionnés, second facteur de l'administration

- **Statut :** Accepté · **Date :** 2026-12-04 · **Story :** VF-26 · **Exigences :** ENF-08, ENF-09, ENF-10
- **Complète :** [ADR 0036](0036-fournisseur-identite-par-tenant.md) (fournisseur OIDC par tenant, rattachement des identités),
  [ADR 0045](0045-annuaire-ldaps-direct-et-second-facteur-hors-reseau.md) (rôles par groupe, second facteur TOTP),
  [ADR 0007](0007-permissions-codees-roles-configurables.md) (permissions codées, rôles du tenant)

## Contexte
Le socle authentifie déjà par le fournisseur OIDC de chaque tenant (Entra ID, Entra External ID, ADR 0036). Le tenant est déduit
de l'émetteur, et une identité externe n'ouvre un compte qu'une fois **rattachée** par l'administration ou par une invitation.
Le client demande trois choses de plus :
- la création, la modification et la suppression **automatisées** des comptes (ENF-08) ;
- des autorisations **déléguées** à son système, avec des droits octroyés et retirés de façon cohérente (ENF-09) ;
- un **second facteur** pour les fonctions administratives (ENF-10).

Entra ID provisionne par SCIM 2.0 (RFC 7643, 7644). Il appelle un point d'entrée avec un **jeton porteur secret** saisi dans
l'application d'entreprise. Ses jetons d'accès v2 ne portent pas forcément `amr`. La preuve du second facteur passe alors par
l'accès conditionnel : `amr` contient `mfa` (jetons v1), ou `acrs` contient un contexte d'authentification (`c1`…).

Quatre questions structurantes se posent :
1. Comment le point SCIM connaît-il le tenant, sans lecture hors RLS ?
2. Comment un groupe du répertoire donne-t-il des rôles ?
3. Que vaut la preuve du second facteur d'une session fédérée ?
4. Quelles permissions sont « administratives » ?

## Décision

### 1. Jeton SCIM par tenant, préfixé du tenant
- L'administration du tenant émet un **jeton SCIM**, au plus un actif par tenant. Le jeton a la forme `<locataire>.<secret>` :
  - `<secret>` : 32 octets aléatoires (générateur injecté), en base64url ;
  - le jeton n'est rendu **qu'une fois**, à l'émission ;
  - seule son **empreinte SHA-256** est conservée (`identite.jeton_scim`, RLS forcée).
- Une nouvelle émission remplace l'ancien jeton (rotation). La révocation le supprime.
- Le préfixe désigne le tenant. L'empreinte est cherchée **dans ce tenant**, sous RLS, et comparée en temps constant. Un tenant
  inconnu, suspendu ou sans jeton rend le même 401 qu'un secret faux. Un secret bien formé est toujours condensé, même sans jeton
  à lui comparer (empreinte factice) ; la lecture du jeton, elle, n'a lieu que pour un tenant actif, ce qui ne révèle que
  l'existence du tenant, dont l'identifiant n'est pas secret.
- Les refus de cette chaîne suivent RFC 7644 §3.12 (`application/scim+json`, `status` en texte, code stable dans `detail`) : 401
  avec `WWW-Authenticate: Bearer`, 403, et **429 avec `Retry-After`** au-delà du **quota du tenant** (fenêtre glissante par
  instance, 300 requêtes par minute par défaut, `vinafood.scim.par-tenant`). Le pare-feu applicatif borne l'ensemble par adresse
  (règle `limite-scim`) ; il ne peut pas compter par tenant, les adresses du service de provisionnement étant partagées.
- Bornes vérifiées avant toute lecture de la base : au plus 100 opérations par `PATCH`, au plus 10 000 membres par groupe, que
  ce soit à la création ou sur l'ensemble des opérations d'un `PATCH`. Le relais nginx borne le corps à 2 Mo.
- `/scim/v2/**` a sa **propre chaîne de sécurité** : une chaîne sans session, qui n'accepte que ce jeton. Les jetons OIDC n'y
  ouvrent rien, et le jeton SCIM n'ouvre aucune autre route. L'autorité du client SCIM n'est pas une permission. Elle ne figure
  pas au catalogue (`PermissionsConnues`), et aucun rôle ne peut la recevoir.

### 2. Rôles portés par le groupe provisionné, attributions de source `federation`
- Un groupe poussé par SCIM devient un **groupe provisionné** du tenant : nom, identifiant externe, membres. L'administration
  **lie des rôles du tenant** à ce groupe, par son identifiant stable, et non par son nom.
- Les rôles d'une personne provisionnée valent l'**union des rôles de ses groupes**. Ils sont posés comme attributions de source
  `federation`, à tout le tenant. Ces attributions sont **recalculées** pour les membres concernés à chaque changement : ajout ou
  retrait d'un membre, liaison de rôles, suppression d'un groupe ou d'un compte. Les attributions manuelles et celles de
  l'annuaire ne sont jamais touchées.
- Les permissions sont résolues à chaque requête (MT-07). Un retrait poussé par SCIM vaut donc **dès la requête suivante**. La
  désactivation d'un compte (`active=false`, `DELETE`) le prive de toute permission.
- Le compte provisionné est **rattaché** à son identité externe, `externalId` chez le fournisseur actif du tenant. Il n'y a
  donc ni rattachement par le courriel ni création à la première connexion (ADR 0036).
- *Amendé à la revue de VF-26* : le sujet du compte est **opaque**, l'identifiant du compte, et non le `userName`. Le `userName`
  est souvent un courriel : c'est un renseignement personnel, qui ne doit pas entrer aux journaux par le sujet (règle 11). Il
  n'est conservé que dans `compte_provisionne`. Le sujet `scim`, celui du client SCIM aux journaux, est réservé : aucun compte ne
  peut le porter.
- **Séparation des pouvoirs** (ADR 0037) : qui est membre d'un groupe provisionné n'en change pas les rôles (422
  `identite.attribution.auto-attribution`), sauf l'administrateur initial tant qu'il est le seul utilisateur actif du tenant,
  comme pour l'attribution manuelle.
- **Attribution manuelle et attribution fédérée du même rôle** : une seule ligne existe par (personne, rôle, portée), quelle que
  soit sa source (`attribution_unique_uk`). La première posée l'emporte :
  - rôle déjà attribué à la main : l'attribution fédérée n'est pas posée ; retirer la personne du groupe ne retire jamais
    l'attribution manuelle. Si l'administration retire ensuite l'attribution manuelle, la personne perd le rôle jusqu'au prochain
    recalcul de ses rôles fédérés (changement de ses groupes ou de leurs rôles) ;
  - rôle déjà fédéré : l'attribution manuelle du même rôle à tout le tenant est refusée comme un doublon.

  Ce comportement est voulu : la source dit qui retire le rôle, et jamais un retrait n'efface ce qu'une autre source a posé. Un
  recalcul immédiat après un retrait manuel est un point ouvert de VF-26.
- Les écritures passent par Spring Data JPA (ADR 0009) ; les recherches filtrées et paginées aussi depuis VF-67
  ([ADR 0189](0189-portabilite-entre-sgbd-hql-et-ports-de-capacite.md)).

### 3. Protection de l'administration par le second facteur
- Paramètre du tenant : « second facteur exigé pour l'administration », et la **preuve attendue** du fournisseur fédéré (par
  défaut `mfa`, ou un contexte d'authentification de l'accès conditionnel, par exemple `c1`).
- La preuve d'une session vaut :
  - les méthodes `amr` du jeton : `otp` pour la session locale ou d'annuaire après TOTP (ADR 0045), `mfa` pour le fournisseur ;
  - les contextes `acrs` du fournisseur.

  `DecodeurFournisseurs` recopie ces deux revendications, et elles seules, du jeton vérifié du fournisseur.
- Sans preuve, une session garde ses autres permissions. Elle **perd ses permissions administratives**, ce qui est vérifié à
  chaque requête dans `ConvertisseurJeton` par le port `ProtectionFonctionsAdministratives`.
- Exiger le second facteur demande une session qui en porte la preuve : l'administration ne peut pas s'enfermer dehors.
- La preuve attendue d'un tenant ne peut pas être une méthode RFC 8176 qui ne prouve qu'un facteur (`pwd`, `pin`, `kba`, `sms`,
  `tel`, `hwk`, `swk`, `fpt`, `face`…), refusée par `identite.protection.preuve-facteur-unique`.

### 4. Fonction administrative = permission marquée au catalogue
*Amendé à la revue de VF-26.* La première rédaction déduisait la fonction administrative du suffixe `.administrer`. Des
permissions d'administration y échappaient : `portabilite.exporter`, `audit.*`, `retention.archives.lire`,
`securite.evenements.gerer`, `configuration.formulaire.publier`, `prevision.parametrer`.

Chaque module **marque** ses permissions administratives dans ses règles d'accès (`ReglesAcces.permissionsAdministratives()`), à
côté de celles qu'il déclare. Le catalogue (`PermissionsConnuesAdaptateur`) les réunit dans le port `PermissionsAdministratives`,
et refuse de démarrer si une permission marquée n'est pas déclarée. Sont marquées :
- toutes les permissions de `identite` (lecture comprise : qui lit les rôles et les comptes prépare leur modification),
  `configuration`, `audit`, `retention`, `portabilite` et `incident` (`securite.evenements.gerer`) ;
- `prevision.parametrer`, `referentiel.administrer`, `organisation.administrer`, `notification.administrer`.

Un **test d'architecture** (`RoutesAdministrationProtegeesTest`) parcourt toutes les routes publiées sous `/api/v1/acces`,
`/configuration`, `/audit`, `/retention`, `/portabilite` et `/securite`. Il exige qu'une session dotée de **toutes les autres
permissions** y soit refusée (403). Seules deux routes en sont exemptées, nommément et avec leur motif : la configuration de la
session et l'aide d'un écran, ouvertes à toute session. Une permission nouvelle non marquée sur ces routes fait échouer la
construction. Ce marquage reste un invariant du code (ADR 0007), et non une liste fonctionnelle du tenant.

## Options écartées
- **Déduire la fonction administrative du nom de la permission** (suffixe `.administrer`), première rédaction du §4 : une
  permission d'administration nommée autrement (`exporter`, `gerer`, `publier`, `parametrer`) y échappait en silence.
- **Jeton SCIM opaque, cherché dans tous les tenants** : la recherche précède le tenant. Il faudrait une lecture hors RLS
  (fonction `SECURITY DEFINER` ou table de plateforme) pour un simple secret. Le préfixe garde la lecture dans son tenant, et il
  ne révèle rien : l'identifiant du tenant n'est pas secret.
- **Jeton OAuth 2.0 « client credentials » émis par Entra pour le point SCIM** : Entra ne le propose que pour certaines
  applications de la galerie. Le jeton porteur secret est le mode général des applications hors galerie.
- **Rôles par la revendication `groups` du jeton d'accès** : Entra plafonne à 200 groupes, au-delà il faut appeler Graph. La
  revendication n'est relue qu'au jeton suivant, et elle n'agit pas sur un compte qui ne se connecte plus. Elle reste possible
  plus tard, sur la même liaison groupe → rôles.
- **Correspondance par le nom du groupe**, comme pour l'annuaire LDAP (ADR 0045) : un groupe renommé dans Entra perdrait ses
  rôles en silence. L'identifiant stable du groupe provisionné l'évite.
- **Rôles d'application Entra (`roles`)** : ils dupliqueraient dans Entra les rôles du tenant, que l'ADR 0007 veut configurables
  dans l'application.
- **Refuser toute la session sans second facteur** : cela bloquerait le personnel de cuisine, que l'exigence ne vise pas.
  Seules les fonctions administratives sont visées (CI §13.2).

## Conséquences
- (+) Création, modification, désactivation et suppression de comptes automatisées. Droits octroyés et retirés de façon cohérente
  par les groupes. Aucune revendication de rôle n'est lue d'un jeton tiers.
- (+) Le second facteur de l'administration vaut pour toutes les méthodes : locale, annuaire, fédération.
- (−) Exiger le second facteur retire aussi la **lecture** de l'administration des accès (`identite.lire`) aux sessions sans
  preuve : un lecteur des accès doit, lui aussi, se connecter avec un second facteur.
- (−) Une lecture de plus par requête authentifiée de tenant (paramètres de protection). Elle reste à mesurer, comme la
  résolution des permissions (MT-07).
- (−) Le recalcul porte sur chaque membre concerné. Un groupe est donc borné, à 10 000 membres, et le traitement reste synchrone.
- (−) L'Entra du client doit envoyer `objectId` comme `externalId` : ce n'est pas le réglage par défaut. Cette consigne figure au
  guide d'exploitation de la fédération.
- Le point SCIM ne couvre que ce qu'Entra emploie : `Users`, `Groups`, `ServiceProviderConfig`, le filtre `eq` et `PATCH`. Ni
  `PUT`, ni `/Bulk`, ni `/Schemas` (VF-26, hors périmètre).
