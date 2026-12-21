# ADR 0157 — Connecteurs fournisseurs : stratégies, secrets au coffre, hôtes autorisés, envoi différé hors transaction

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-28](../stories/VF-28.md) · **Exigences :** EF-09, EF-37
- **S'appuie sur :** [ADR 0005](0005-configuration-dynamique-par-catalogues.md) (données du tenant),
  [ADR 0040](0040-edition-concurrente-verrou-optimiste.md) (version lue), [ADR 0112](0112-prix-en-ajout-seul-listes-chargees-et-quarantaine.md)
  (listes de prix et quarantaine), [ADR 0136](0136-reprise-des-donnees-cibles-publiees-par-les-modules-lots-rejouables.md)
  (ports publiés implémentés par les modules cibles)

## Contexte

Le client veut des prix tenus à jour par chargement automatisé, y compris par API (EF-09), et des bons transmis au fournisseur
par API (EF-37). Chaque fournisseur expose un service différent ; le tenant choisit qui se connecte, comment et à quelle cadence.
Un appel sortant ouvre trois risques : fuite d'un secret, falsification de requête côté serveur (SSRF, OWASP API7) et appel réseau
tenu dans une transaction (verrous gardés pendant la latence d'un tiers). Les prix ont déjà leur validation et leur quarantaine
(VF-03) ; les commandes appartiennent à l'approvisionnement.

## Options

Protocoles : (a) un adaptateur par fournisseur dans le code ; (b) **port `ConnecteurFournisseur` à stratégies sélectionnées par un
code** (`rest-json` : API REST JSON générique documentée ; `demonstration` : doublure sans réseau), le connecteur du tenant ne
porte que le code, l'adresse, la référence du secret, les capacités (`PRIX`, `BONS`, `AVIS`), la fréquence et l'activation.

Secrets : (i) chiffrés en base ; (ii) **référencés seulement** (`secret_reference`) et fournis par le coffre de l'exploitation
(`VINAFOOD_ECHANGES_SECRETS`, JSON `<tenant>/<référence>` → secret) : la base, l'API, le journal et les `toString()` n'en voient
jamais la valeur ; un tenant ne peut désigner que les siens.

Envoi des bons : (1) appel dans l'abonné à l'événement, dans la transaction de validation ; (2) abonné après validation
(`@TransactionalEventListener`) : perdu si le processus s'arrête ; (3) **boîte d'envoi** : l'abonné programme l'envoi dans la
transaction de la commande (atomique avec elle), le passage planifié le réserve (`FOR UPDATE SKIP LOCKED`, bail de 5 min) puis
appelle le fournisseur hors de toute transaction.

## Décision

**(b), (ii), (3).**
- Prix : le tirage (à la demande ou à la fréquence du connecteur) reçoit la liste, la confie au port publié `CibleListesPrix`,
  implémenté par la tarification (`ListesPrixConnecteurAdaptateur` → `ChargerListePrixGestionnaire`) : mêmes contrôles et même
  seuil de quarantaine que le fichier VF-03, au nom du compte de service `connecteur-fournisseur`.
- Bons : `BonEmisVersConnecteurEcouteur` (approvisionnement) relit la commande par son port de lecture et appelle le port publié
  `EnvoisBons` ; un envoi par commande (`UNIQUE (locataire_id, commande_id)`), l'en-tête `Idempotency-Key` porte le numéro de
  commande ; reprises à délai doublé de 1 à 30 min, abandon après 6 essais ; relance manuelle d'un envoi abandonné ; état consultable.
- Résilience : délais de connexion (5 s) et de réponse (15 s), réponse bornée (1 Mio), aucune redirection suivie ; disjoncteur par
  connecteur ouvert 15 min après 3 échecs consécutifs ; santé (dernier succès, dernier échec et son code, prochain tirage) et
  journal d'échanges résumé (type, résultat, durée, code, compteurs — ni corps, ni secret, ni donnée personnelle).
- SSRF : l'adresse est `https://` ; son hôte doit figurer dans la **liste d'hôtes autorisés du tenant** (versionnée, joker
  `*.domaine` admis), revérifiée à chaque appel ; toute adresse résolue de boucle locale, privée, lien local, multidiffusion,
  CGNAT ou ULA est refusée (`reseau-interne-admis` n'est vrai qu'en essai, pour le serveur simulé).
- Permissions `integration.lire` et `integration.connecter` (administrative), exigées sur tout le tenant ; journal de
  configuration sur le réglage d'un connecteur et la liste d'hôtes.
- La stratégie sans réseau s'appelle `ConnecteurFictifAdaptateur` (code `demonstration`) : la règle ArchUnit qui réserve les classes
  `*Demonstration*` aux profils local et test ne s'applique pas, car c'est une stratégie de production sans effet externe.

## Conséquences

- **Positives** : un protocole s'ajoute par une classe (OCP) ; aucun secret n'est stocké ni rendu ; un bon n'est jamais perdu ni
  envoyé deux fois par le serveur (idempotence chez le fournisseur) ; aucun verrou n'est tenu pendant un appel ; `integration` reste
  une feuille (la tarification et l'approvisionnement implémentent ou appellent ses ports, sans cycle).
- **Négatives** :
  - ~~**réassociation DNS** (TOCTOU) : l'hôte est résolu et contrôlé, puis le client HTTP du JDK résout à nouveau~~ — levé par
    l'[ADR 0181](0181-epinglage-de-l-adresse-resolue-des-appels-sortants.md) (VF-53) : l'adresse contrôlée est celle de la connexion ;
  - les secrets se fournissent par variable d'environnement : ajouter un secret exige un redéploiement (un gestionnaire de secrets
    interrogé à chaud est une suite) — levée par l'[ADR 0188](0188-secrets-des-connecteurs-lus-a-chaud-au-coffre.md) (VF-61) ;
  - le bon part au plus une minute après l'émission (cadence du passage) ;
  - un tirage mis en quarantaine compte comme un succès du connecteur ; la quarantaine se lit dans la tarification et le tableau
    de bord.
