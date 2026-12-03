# ADR 0045 — Annuaire Active Directory joint en LDAPS par l'API, rôles par groupe à chaque connexion ; second facteur TOTP hors des plages internes

- **Statut :** Accepté · **Date :** 2026-11-27 · **Story :** [VM-06](../stories/VM-06.md) · **Complète :**
  [ADR 0039](0039-session-locale-signee-par-la-plateforme.md), [ADR 0044](0044-connexion-locale-nat-duree-absolue-garde-demarrage.md) ·
  **Remplace en partie :** [ADR 0026](0026-authentification-par-annuaire-ldap.md) (Keycloak n'est plus requis pour l'annuaire)

## Contexte
DV-4.3 exige l'authentification « par l'entremise du protocole LDAPS et le service Active Directory ou en mode local » ; DV-4.4 une
révocation centralisée fondée sur l'appartenance à un rôle ou à un **groupe** ; DV-4.17 une authentification à facteurs multiples en
cas d'exposition à Internet, que l'analyse (EF-33) rend **obligatoire hors du réseau de l'établissement**. L'ADR 0026 confiait l'AD à
un Keycloak fédéré, faute d'émetteur de jetons dans l'API ; l'ADR 0039 a depuis introduit la session RS256 de la plateforme, avec ses
protections (débit, délai progressif, sémaphore, durée absolue). L'organisme n'a pas confirmé exploiter un Keycloak (Q-07), et le
formulaire de Keycloak échappe aux contrôles d'accessibilité de la plateforme. Le flux F3 (LDAPS 636 dans le tunnel IPsec) va de
l'API à l'AD.

## Options
1. **Keycloak fédéré à l'AD** (ADR 0026) : aucun mot de passe AD dans l'API, mais un composant critique de plus, un formulaire hors de
   la plateforme et des groupes exprimés par des *mappers* de royaume plutôt que par une donnée du tenant.
2. **Liaison LDAPS par l'API, session de la plateforme** : recherche par un compte de service, liaison avec les identifiants de la
   personne, groupes lus à chaque connexion ; la même chaîne de session (RS256, génération, durée absolue) et les mêmes protections que
   la connexion locale.
3. **Synchronisation périodique des comptes et des groupes** : désactive sans connexion, mais exige des règles d'appariement, un
   ordonnanceur, et laisse un retrait de groupe sans effet jusqu'au passage suivant.

Pour le second facteur : (a) **TOTP** (RFC 6238) dans une application d'authentification ; (b) SMS ou courriel (hors bande, ASVS
V2.7, sensible au détournement de ligne et à la compromission de la boîte) ; (c) WebAuthn (meilleur, mais clés matérielles à
distribuer au personnel et appareils partagés en soins) ; (d) MFA seulement par la fédération OIDC.

## Décision
**Option 2 et TOTP (a)** ; la fédération OIDC (ADR 0036) et Keycloak (ADR 0026) restent possibles pour un organisme qui les exploite.

### Annuaire
- **Bibliothèque** : UnboundID LDAP SDK 7.0.5 (licence Apache 2.0, aucune dépendance transitive). JNDI écarté : sa fabrique TLS ne
  s'injecte que par nom de classe (état statique) et il ne vérifie pas le nom d'hôte.
- **Paramètres par organisme** (`identite.parametres_annuaire`, verrou optimiste ADR 0040) : URL `ldaps://` **seulement** (contrainte
  `CHECK` en base et objet valeur ; StartTLS jamais utilisé), base de recherche, attribut d'identifiant, base des groupes, DN du compte
  de service, **certificat de l'AC de l'établissement** (PEM). La confiance TLS est **exclusivement** cette AC (ni le magasin de la
  JVM, ni « tout accepter ») ; nom d'hôte vérifié ; TLS 1.2 et 1.3.
- **Secret du compte de service** : jamais en base ni dans l'API. Coffre `<préfixe>/annuaire-comptes-service` (Terraform, rempli par
  l'exploitation), injecté en `VINAFOOD_ANNUAIRE_COMPTES_SERVICE` : objet JSON `{ "<UUID du tenant>": "<secret>" }`. La clé est le
  tenant, jamais un nom choisi par l'administrateur : un tenant ne peut pas désigner le secret d'un autre. Secret absent ⇒ annuaire
  indisponible (503), jamais une liaison anonyme.
- **SSRF** : l'hôte est résolu **une fois par connexion**, chaque adresse doit appartenir aux réseaux déclarés par l'exploitation
  (`VINAFOOD_ANNUAIRE_RESEAUX_PERMIS`, CIDR : les destinations du tunnel), puis la connexion se fait à l'adresse ainsi vérifiée — jamais
  par une seconde résolution (rebinding DNS) — le nom restant celui que le certificat doit porter ; port parmi les ports permis
  (`VINAFOOD_ANNUAIRE_PORTS_PERMIS`, 636 et 3269 par défaut) ; aucune référence LDAP suivie. Connexion 3 s, réponse 5 s.
- **Liaison** : mot de passe vide refusé avant tout appel ; recherche `(&(objectClass=*)(<attribut>=<identifiant>))` construite par
  `Filter.createEqualityFilter` (RFC 4515), 2 résultats au plus (ambigu = refus) ; liaison au DN trouvé, sur une connexion à part ;
  groupes par `(member=<DN>)` sous la base des groupes (500 au plus, au-delà : 403 `identite.annuaire.trop-de-groupes`, motif exact,
  jamais « annuaire indisponible »), lus par le compte de service. Contrat du port (`AuthentificationAnnuaireContrat`) exécuté contre la
  doublure et contre OpenLDAP réel en LDAPS.
- **Règle d'architecture** : la règle 6 ter d'`ArchitectureTest` (sockets et TLS du JDK confinés au transport MLLP) admet aussi le
  paquet `identite.infrastructure.annuaire` : client sortant seulement, vers les réseaux permis ; aucun autre paquet n'y est ajouté. La
  règle 6 quater confine le SDK (`com.unboundid..`) au même paquet.
- **Coût borné comme Argon2** : sémaphore propre aux liaisons (8 par instance, attente 200 ms ⇒ 503 `identite.connexion.capacite-depassee`).
- **Rattachement** : l'utilisateur doit exister et être actif dans le tenant avec pour sujet l'identifiant d'annuaire (inscription par
  l'administrateur, plafond de licences, ADR 0036 : aucune création automatique) ; le compte d'annuaire (génération, échecs, délai)
  est créé à la première connexion réussie.
- **Rôles par groupe (EF-31)** : `identite.correspondance_groupe` (DN de groupe → rôle). À **chaque** connexion, les attributions de
  source `annuaire` sont remplacées par les rôles des groupes présents ; un rôle retiré est inscrit au journal des accès. **Aucun groupe
  correspondant ⇒ connexion refusée**. Les attributions manuelles ne sont pas touchées.
- **Anti-énumération** : même 401 `identite.connexion.refusee` ; utilisateur inconnu ou délai d'attente : aucune liaison **au nom de
  la personne** (aucun verrouillage AD d'un tiers), mais une **sonde** de l'annuaire par le compte de service, sous les mêmes permis,
  puis vérification factice Argon2id. La panne (annuaire injoignable, certificat refusé, compte de service refusé, secret absent,
  liaisons saturées) se décide ainsi **avant** de savoir si l'identifiant désigne quelqu'un : 503 `identite.annuaire.indisponible` (ou
  `capacite-depassee`) commun à toutes les personnes, inscrite ou non, jamais compté comme un échec. Annuaire inactif ou organisation
  inconnue : 401 sans sonde (réponse identique pour tous les identifiants du tenant).
- **Session** : celle de l'ADR 0039, avec la revendication `methode` (`locale` | `annuaire`, absente = `locale`) ; le décodeur vérifie
  la génération du compte de cette méthode et que la méthode est encore active dans le tenant.

### Second facteur
- **Décision par l'adresse source** : celle que Tomcat établit depuis `X-Forwarded-For` du seul répartiteur (`RemoteIpValve`,
  ADR 0044) ; Tomcat ne croit X-Forwarded-For que des mandataires déclarés — en production les seuls sous-réseaux du répartiteur et du
  client web (`VINAFOOD_MANDATAIRES_INTERNES`, déduit par Terraform), jamais un poste du réseau privé de l'établissement. Elle est
  comparée aux **plages internes** de l'organisme (`identite.plage_reseau_interne`) : une plage déclarable est **privée** (RFC 1918,
  boucle locale, fc00::/7) et au plus large /16 en IPv4, /48 en IPv6. Hors plage — **ou aucune plage déclarée** (refus par défaut) — le second facteur est exigé, pour les deux modes.
- **TOTP** : HMAC-SHA-1, 6 chiffres, 30 s (compatibilité avec les applications courantes), fenêtre ±1 pas ; le dernier pas accepté est
  retenu et tout pas inférieur ou égal refusé (rejeu). Secret de 160 bits, **AES-256-GCM** avec une clé dérivée par tenant (HKDF) d'une
  clé maîtresse du coffre (`VINAFOOD_SECOND_FACTEUR_CLE`, obligatoire hors `local`/`test`), tenant et utilisateur en données associées.
- **Défi** : la vérification du mot de passe rend 202 et un défi (256 bits, conservé haché, 5 min, 5 essais, usage unique) ; la
  session n'est émise qu'après le code. Un défi expiré ou épuisé est retiré au refus, et par une purge planifiée (15 min, tenant par
  tenant, index `defi_second_facteur_expire_ix`). Au-delà de 5 codes faux consécutifs, délai progressif sur le second facteur (1 s, 2 s…, 15 min).
- **Enrôlement** depuis une session ouverte seulement, **depuis une plage interne** (même règle que le renouvellement) **et après
  ressaisie du mot de passe** (ASVS V2.5 / V3.7.1), au démarrage comme à la confirmation : un jeton `pwd` volé et rejoué depuis Internet
  n'enrôle jamais l'appareil de l'attaquant ; refus journalisé (`REAUTHENTIFICATION_REFUSEE`). Hors réseau sans second facteur : 403 `identite.second-facteur.enrolement-requis`
  (après un mot de passe juste). QR d'enrôlement produit par la plateforme (URL `otpauth://totp/VinaFoodService:<sujet>?secret=…&issuer=VinaFoodService`,
  paramètres par défaut omis, version ≤ 10 au niveau de correction M) **et** clé lisible (WCAG 1.1.1). 10 codes de secours de 80 bits,
  hachés SHA-256 (l'entropie rend un hachage lent inutile), à usage unique. L'administrateur peut réinitialiser le second facteur.
- **Session ouverte sans second facteur** (réseau interne) : `amr = ["pwd"]` ; son renouvellement est refusé hors réseau.

### Journal des accès
L'ADR 0039 l'avait reporté : `identite.journal_acces`, en **ajout seul** (droits `SELECT, INSERT`), par tenant, RLS forcée :
connexion réussie ou refusée, second facteur exigé, réussi, refusé, enrôlé, réinitialisé, rôles retirés par l'annuaire, déconnexion.
Ni mot de passe, ni code, ni défi, ni jeton ; le sujet n'est inscrit que s'il désigne un utilisateur du tenant (un identifiant
inconnu peut être un mot de passe saisi dans le mauvais champ). Lecture paginée sous `identite.administrer`.

## Conséquences
- (+) DV-4.3 (LDAPS / AD et local, coexistants par organisme), DV-4.4 (révocation par groupe à la connexion suivante), DV-4.17 servis
  sans composant de plus ; formulaires de la plateforme, accessibles et traduits.
- (+) Une seule chaîne de session et de protections pour les deux modes.
- (−) Le mot de passe AD transite par l'API (TLS jusqu'à l'API, LDAPS jusqu'à l'AD) ; jamais conservé ni journalisé.
- (−) Un retrait de groupe n'agit qu'à la connexion suivante : une session ouverte vit jusqu'à son échéance (inactivité, 8 h au plus).
- (−) Groupes imbriqués non lus (groupes directs seulement).
- (−) Un administrateur du tenant peut pointer l'URL vers un serveur qu'il contrôle, à qui l'API enverrait le secret du compte de
  service **de son propre tenant** et les mots de passe saisis : borné aux réseaux permis par l'exploitation, geste inscrit au journal de
  configuration (ADR 0013).
- (−) Une personne jamais passée par le réseau de l'établissement ne peut pas s'enrôler seule : l'administrateur ou le soutien doit
  l'accueillir sur place (ou l'organisme raccorder son VPN au tunnel, dont les adresses privées sont déclarables). Une sortie Internet
  publique de l'établissement n'est **pas** déclarable comme plage interne : elle dispenserait du second facteur tout poste qui la partage.
- (−) **Risque résiduel nommé** : pour un identifiant inscrit, la réponse 202 (défi) ou 403 (enrôlement requis) confirme que le mot de
  passe AD saisi est juste avant le second facteur. L'information est bornée par le débit par origine + identifiant (10/min), le délai
  progressif par compte et la politique de verrouillage de l'AD ; elle ne donne aucun accès sans le second facteur. Accepté, faute
  d'alternative qui n'oblige pas à présenter le code avant le mot de passe.
- (−) Une tentative pendant le délai d'attente coûte un Argon2id factice au lieu d'une liaison : son temps de réponse peut différer de
  celui d'une liaison réelle (risque résiduel accepté : l'information ne porte que sur un compte déjà visé).
