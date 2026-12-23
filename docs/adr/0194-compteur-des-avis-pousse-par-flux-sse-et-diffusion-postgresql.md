# ADR 0194 — Compteur des avis non lus poussé par un flux SSE lu par `fetch`, diffusé entre les instances par la base

- **Statut :** Accepté · **Date :** 2026-12-22 · **Story :** VF-77 · **Exigences :** EF-47, ENF-11, ENF-24
- **Précise :** [ADR 0184](0184-conservation-et-compteur-des-avis-d-alertes.md) (compteur relu chaque minute, qui reste la source de
  vérité) · **Applique :** [ADR 0189](0189-portabilite-entre-sgbd-hql-et-ports-de-capacite.md) (capacité propre au SGBD derrière un
  port, adaptateur en paquet de dialecte), [ADR 0004](0004-multi-tenant-rls.md) et [ADR 0011](0011-portee-plateforme-et-registre-des-tenants.md)
  (tenant du jeton, inscrit et actif), [ADR 0102](0102-tablette-hors-ligne-pwa-file-de-synchronisation.md) (tablette hors ligne)

## Contexte

Le compteur de l'en-tête (VF-56) est relu au plus une fois par minute tant que la page est visible. Un avis émis par le passage
planifié (VF-50, toutes les 15 minutes par défaut) n'apparaît donc qu'avec jusqu'à une minute de retard ; un avis marqué lu dans un
onglet ne baisse le compteur des autres onglets de la même personne qu'à leur relecture suivante. EF-47 demande d'être avisé des
alertes nouvelles.

L'application n'a aucun canal de poussée. Contraintes :

- **Plusieurs instances de l'API** derrière le répartiteur AWS (`aws_ecs_service.api`, `var.api.instances`) : l'avis est émis par la
  tâche planifiée d'une instance, ou lu par une requête servie par une autre ; le client peut être relié à une troisième.
- **Jeton porteur seulement** (API sans session ni cookie, `ConfigurationSecurite`) : `EventSource` du navigateur ne pose pas
  d'en-tête `Authorization`, et le jeton ne va jamais dans une adresse (journaux du répartiteur, de nginx, historique).
- **Relais** : nginx (`proxy_read_timeout 60s`, tampon de réponse actif par défaut), ALB (délai d'inactivité de 60 s par défaut).
- **Tablette hors ligne** (ADR 0102) : le canal tombe ; rien ne doit en dépendre.
- **Portabilité** (ADR 0189) : tout ce qui est propre à PostgreSQL vit derrière un port, en paquet de dialecte.

## Options

### Canal vers le navigateur

| Option | Pour | Contre | Retenue |
|---|---|---|---|
| 1. Relecture plus fréquente (10 s) | Rien à construire | Six fois plus de comptes pour des avis émis toutes les 15 minutes ; toujours en retard ; budget de l'en-tête (ADR 0184) dépassé | Non |
| 2. `EventSource` (SSE natif) | Reconnexion native | Aucun en-tête : le jeton irait dans l'adresse ou un cookie, que l'API n'a pas (CSRF à rouvrir) | Non |
| 3. WebSocket | Bidirectionnel | Aucun besoin du client vers le serveur ; poignée de main sans en-tête `Authorization` côté navigateur (même problème qu'en 2) ; mise à niveau à traverser nginx et l'ALB ; dépendance et sécurité propres (STOMP ou protocole maison) | Non |
| **4. SSE (`text/event-stream`) lu par `fetch` en flux** | En-tête `Authorization` comme toute requête ; HTTP ordinaire (nginx, ALB, chaîne Spring Security, `ReglesAccesPilotage`) ; `SseEmitter` de Spring MVC, sans dépendance | Reconnexion et analyse des trames à écrire côté client | **Oui** |
| 5. Invalidation seule (pousser « relis », pas le nombre) | Charge utile vide | Un aller-retour de plus par avis et par onglet, pour un nombre que le serveur vient de compter | Non : le nombre est poussé (il est le même que celui de la route `non-lus`) |

### Diffusion entre les instances

| Option | Pour | Contre | Retenue |
|---|---|---|---|
| a. Aucune (instance locale seulement) | Simple | Un avis émis ou lu sur une instance n'atteint pas le client relié à une autre : faux avec plus d'une instance | Non |
| b. Courtier (Redis, SNS/SQS, ElastiCache) | Conçu pour cela | Service de plus à exploiter, chiffrer, surveiller et chiffrer au contrat ; pour un signal par avis | Non |
| c. Table de signaux relue par chaque instance | Portable | Relecture périodique : retard et charge de nouveau ; table à purger | Non |
| **d. `LISTEN` / `NOTIFY` de PostgreSQL** | Base déjà partagée par les instances ; livraison **après validation** de la transaction qui publie (aucun signal d'une écriture annulée) ; aucun service nouveau | Propre au SGBD ; une connexion dédiée par instance ; signaux perdus pendant une coupure (pas de file) ; charge utile ≤ 8 000 octets | **Oui, derrière un port** |

## Décision

**Canal : option 4. Diffusion : option d, derrière le port de capacité `DiffusionEntreInstances`.**

1. **Route** `GET /api/v1/pilotage/alertes/avis/non-lus/flux` (`text/event-stream`), déclarée dans `ReglesAccesPilotage`
   (`authenticated()`, comme `non-lus`) : jeton porteur validé par la chaîne ordinaire (signature, expiration, tenant inscrit et actif).
   *Précisé par VF-84 (2026-12-23) : la règle `authenticated()` devient `SessionDuTenant` (jeton de tenant exigé ; la console de
   la plateforme reçoit 403 au lieu de 500).*
   Le destinataire est le sujet du jeton, jamais un paramètre. Événement `non-lus`, donnée `{"nonLus": n}` et rien d'autre ; battement
   par commentaire SSE. En-têtes `Cache-Control: no-store` et `X-Accel-Buffering: no` (nginx ne retient pas les trames).
2. **Ouverture** (`SuivreAvisNonLusGestionnaire`) : la fin du flux est le plus tôt de l'expiration du jeton et de 15 minutes
   (`DUREE_MAXIMALE`) ; le client se reconnecte alors avec son jeton du moment. Le nombre courant est envoyé dès l'ouverture.
   L'ordre entre ce premier nombre et un signal reçu au même moment n'est pas garanti : un nombre plus ancien peut arriver après un
   plus récent ; l'écart est corrigé au signal suivant de cette personne, ou au plus tard par la relecture d'une minute.
3. **Diffusion** : après la validation d'une émission (`AvisAlertesEmis`, existant) ou du passage d'un avis de non lu à lu
   (`AvisAlerteLu`, nouveau ; marquer de nouveau un avis déjà lu ne publie rien), un écouteur publie sur le canal
   `vinafood_avis_non_lus` un signal par destinataire : `tenant` et **empreinte du sujet**, **sans** nombre, type ni site. Un signal
   refusé avant la base (message invalide) est écarté seul ; les autres destinataires du lot sont signalés.
   Chaque instance qui tient un flux de cette personne **recompte** elle-même (`AvisAlertesLecture.nonLus`, portée du tenant et RLS) :
   le signal ne porte aucune donnée à croire. Un signal sans flux local est ignoré.
   *Empreinte* : SHA-256 de `tenant` et `sujet`, en Base64 URL. Le sujet ne passe pas en clair par la base (journal des requêtes,
   `pg_stat_activity`). Le tenant sert de sel : la même personne a une empreinte différente d'un tenant à l'autre. Un HMAC aurait
   exigé une clé commune à toutes les instances, donc un secret de plus à distribuer et à faire tourner, pour protéger des sujets
   qui sont en pratique des identifiants opaques du fournisseur d'identité : la protection visée (aucun sujet lisible
   dans la base ou ses journaux) est obtenue sans clé.
4. **Port de capacité** `commun.infrastructure.diffusion.DiffusionEntreInstances` (`publier(canal, message)`, `ecouter(canal,
   recepteur)`), dans `commun.infrastructure` comme les ports de l'ADR 0189 §2 (aucun gestionnaire ne le voit). Adaptateur
   `DiffusionEntreInstancesPostgresqlAdaptateur`, paquet `commun.infrastructure.diffusion.dialecte.postgresql.adaptateur`, retenu par
   `@DialectePostgresql`, nommé dans `AccesAuxDonneesTest`. `publier` passe par `pg_notify` sur la connexion de la transaction en
   cours (livré à la validation) ou seule (livré aussitôt) ; `ecouter` tient **une connexion dédiée** par instance, prise au pool, et
   la rétablit avec une attente croissante si elle tombe. Une connexion à demi ouverte (bascule de la base, NAT, pare-feu) ne lève
   rien pendant l'attente des notifications : l'écoute la sonde (`isValid`, 5 s) toutes les 30 s, mesurées par l'horloge injectée ;
   une sonde en échec coupe la connexion (`abort`) et déclenche le même rétablissement. Les essais le montrent avec une connexion
   doublée déclarée injoignable ; une vraie coupure réseau n'est pas reproduite. À chaque (r)établissement, le récepteur est prévenu
   (`reprendre`) et les
   flux locaux sont recomptés, puisque les signaux de la coupure sont perdus. Suite de contrat `DiffusionEntreInstancesContrat`.
   L'adaptateur lit les notifications par `org.postgresql.PGConnection` : le pilote passe de la portée `runtime` à la portée de
   compilation, et `AccesAuxDonneesTest` confine désormais `org.postgresql.` aux paquets de dialecte (règle renforcée, aucune
   affaiblie).
5. **Limites, par instance** (`vinafood.pilotage.flux-avis`) : 5 flux par personne, 1 000 flux en tout ; au-delà, 429
   `pilotage.avis.flux-sature`. Battement toutes les 25 s (sous les 60 s de nginx et de l'ALB), sur un fil dédié : une écriture SSE
   lente ne retarde pas le planificateur partagé, et un battement en échec n'empêche pas le suivant ; à chaque battement, les flux échus
   sont fermés et le tenant de chaque flux est relu au registre (`RegistreLocataires.estActif`, une lecture par tenant) : un tenant
   suspendu perd ses flux dans les 25 s sur toutes les instances.
6. **Client** : `ClientHttp.ecouter` lit le flux par `fetch` (jeton d'une session ouverte, comme toute requête) ; `useFluxAvisNonLus`
   range chaque nombre reçu dans la clé du compteur (préfixée du tenant), n'ouvre le flux que page visible et réseau présent, le
   ferme sinon, et se reconnecte avec une attente croissante (1 s doublée à chaque échec, 60 s au plus, part aléatoire injectée),
   jamais plus courte que le `Retry-After` d'un refus 429.
   **La relecture d'une minute (ADR 0184) reste** : elle est la source de vérité quand le flux est absent, coupé ou refusé.
7. **Annonce** : la région `aria-live="polite"` du lien de l'en-tête est inchangée. Un nombre poussé identique ne change pas le texte,
   donc rien n'est annoncé ; un nombre ne change qu'à un passage d'émission (15 minutes par défaut) ou à une lecture de la personne
   elle-même : pas de rafale à annoncer.

## Options écartées

- **1** : coûte plus pour rester en retard ; ne répond pas au besoin.
- **2, 3** : forcent le jeton dans l'adresse ou un cookie ; 3 ajoute un protocole et une mise à niveau à traverser.
- **5** : un aller-retour par avis et par onglet ; le nombre poussé est déjà celui que la route rendrait.
- **a** : faux dès deux instances. **b** : service nouveau pour un signal. **c** : retour à la relecture périodique.

## Conséquences

- (+) Un avis émis ou lu est poussé à l'en-tête de la personne sans attendre la relecture, sur toute instance reliée à la même
  base : les essais d'intégration le vérifient (deux instances, PostgreSQL réel) avec une attente bornée à 10 s ; aucun délai n'est
  mesuré ni promis ici (plan `vf77` à tirer). La relecture d'une minute reste le filet.
- (+) Aucune dépendance ni service nouveau ; la route suit la chaîne de sécurité ordinaire ; la charge utile est un nombre.
- (−) **Une connexion du pool par instance** est tenue par l'écoute (20 par défaut, `VINAFOOD_DB_POOL_MAXIMUM`).
- (−) **Signaux perdus** pendant une coupure de l'écoute : rattrapés au rétablissement (recompte de tous les flux locaux), et au pire
  par la relecture d'une minute. Aucune garantie de livraison n'est donnée ni nécessaire.
- (−) Les limites sont **par instance** : avec *n* instances, une personne peut tenir jusqu'à 5 × *n* flux. Le nombre d'onglets réel
  reste petit ; un plafond global demanderait un état partagé, non justifié ici.
- (−) Une session **révoquée** garde son flux jusqu'à sa fin (au plus 15 minutes, ou l'expiration du jeton) : ce flux ne livre que le
  nombre d'avis non lus de cette personne. La suspension du tenant, elle, ferme les flux au battement suivant.
- (−) Le flux est propre à PostgreSQL : un second SGBD (ADR 0189) devra fournir son adaptateur de `DiffusionEntreInstances` (ou un
  courrier, option b), faute de quoi l'application ne démarre pas, comme pour les autres capacités.
- (−) Le pilote PostgreSQL est visible à la compilation de tout le code ; seule la règle ArchUnit en confine l'usage.
- (−) Un jeton de la plateforme sur cette route rend 500, comme sur les autres routes du tenant (le tenant absent du jeton n'est pas
  refusé avant le contrôleur) : constat préexistant, hors de cette décision.
- (−) Le compteur ne baisse pas par poussée quand la purge de la rétention détruit des avis non lus : la relecture d'une minute le
  rattrape.
