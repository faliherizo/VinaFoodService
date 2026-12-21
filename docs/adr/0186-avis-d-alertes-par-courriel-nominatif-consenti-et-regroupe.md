# ADR 0186 — Avis d'alertes par courriel : canal nominatif, consentement explicite, résumé regroupé et plafonné

- **Statut :** Accepté · **Date :** 2026-12-20 · **Story :** VF-59 · **Exigences :** EF-47, ENF-05, ENF-11, ENF-24
- **Précise :** [ADR 0178](0178-avis-d-alertes-par-abonnement-dans-l-application.md) (avis par abonnement dans l'application),
  [ADR 0184](0184-conservation-et-compteur-des-avis-d-alertes.md) (conservation et compteur)
- **S'inspire de :** [ADR 0171](0171-avis-au-resident-courriel-consenti-par-demande.md) (courriel consenti au résident)

## Contexte

VF-50 dépose les avis d'alertes dans l'application seulement. Le client souhaite qu'une personne absente de l'écran apprenne qu'une
alerte l'attend (Q-55, hors dépôt). Un courriel sort de la plateforme : il expose une adresse nominative, il peut fuir un
renseignement et il peut inonder une boîte quand plusieurs dizaines d'alertes naissent dans la même passe. La Loi 25 exige pour cet
usage une finalité claire, un consentement manifeste et un retrait aussi simple que l'acceptation (ENF-05).

Un abonnement peut viser un rôle (VF-50) : ses membres n'ont rien choisi eux-mêmes.

## Options

### Adresse

1. **Adresse du compte local, relue à chaque envoi** par un port publié de `identite` (`CourrielsNominatifs`), jamais copiée.
2. Adresse saisie par la personne et conservée dans `pilotage`.
3. Adresse de l'annuaire fédéré (revendication du jeton).

### Consentement

1. **Par personne, explicite** (case décochée par défaut, texte de la finalité lié à la case), daté, avec sa langue et la version de
   la finalité ; retrait daté et conservé comme preuve.
2. Consentement porté par l'abonnement de rôle (l'administrateur abonne et consent pour le rôle).
3. Courriel par défaut, retrait possible (opt-out).

### Contenu et cadence

1. **Un résumé par personne et par passe d'émission**, sans nombre ni détail, menant à « Mes avis » ; **plafond par personne sur
   24 heures glissantes**, donnée du tenant de 1 à 24 (4 sans réglage).
2. Un courriel par avis, avec le type, le site et le détail de l'alerte.
3. Un condensé quotidien à heure fixe.

### Envoi

1. **Après validation de l'émission** (`AFTER_COMMIT`, transaction `REQUIRES_NEW`) : réservation de l'envoi et dépôt dans la file
   des notifications dans une même transaction ; l'expédition et ses trois essais sont ceux du module `notification`.
2. Dans la transaction d'émission.
3. Envoi direct par le relais, hors file.

## Décision

**Adresse : option 1.**
- `identite` publie `CourrielsNominatifs` (port de `commun.application.port`, adaptateur JDBC sous RLS) : adresse du compte local d'un
  utilisateur actif, par sujet ou pour ≤ 5 000 sujets ; un compte fédéré n'en rend pas.
- `pilotage` ne conserve aucune adresse : la vue « mon canal » la relit pour l'afficher, la passe d'envoi la relit au moment d'envoyer.
  Un compte désactivé ou une adresse retirée cesse donc d'être servi sans autre traitement.

**Consentement : option 1.**
- Table `pilotage.canal_courriel_avis`, une ligne par personne (`UNIQUE (locataire_id, destinataire)`), RLS forcée, clé
  `(locataire_id, id)`. Elle garde la date, la langue et la finalité versionnée (`pilotage.avis-alertes.courriel.v1`) du dernier
  consentement, la date du dernier retrait, et le compte d'envois de la fenêtre en cours.
- Le consentement exige l'adresse du compte (422 `pilotage.avis.courriel.adresse-inconnue`) et la case cochée (400
  `pilotage.avis.courriel.consentement-requis` sur `consentement`). Le retrait est toujours admis ; sans canal, il est sans effet.
- Un abonnement de rôle n'envoie de courriel qu'aux membres qui ont eux-mêmes consenti ; l'administrateur ne consent pour personne.
- Toute route est « la mienne » : la personne est le sujet de la session, jamais un paramètre.

**Contenu et cadence : option 1.**
- `EmettreAvisAlertesGestionnaire` publie `AvisAlertesEmis` avec les seuls destinataires des avis réellement ajoutés (une alerte déjà
  avisée ne compte plus). La passe d'envoi charge les canaux consentis de ces destinataires sous verrou (`PESSIMISTIC_WRITE`), puis
  réserve un envoi par personne si son plafond le permet : une seule réservation par passe, quel que soit le nombre d'avis.
- Le courriel est rédigé dans la langue choisie au consentement (fr-CA à défaut), par les gabarits `notification.courriel.AVIS_ALERTES`
  ; il ne porte que le lien vers `/alertes#mes-avis`, ni nombre, ni site, ni type, ni nom d'un tiers.
- Plafond : `pilotage.parametres_courriels_avis`, borné par une contrainte (1 à 24), réglé par `pilotage.alertes.configurer` de portée
  tenant, consigné au journal de configuration. Au-delà, les avis restent dans l'application.

**Envoi : option 1.**
- Un écouteur `AFTER_COMMIT` lance `AviserParCourrielGestionnaire` dans une transaction neuve ; `CourrielsAvisDemandes` y est traité
  par `notification` (écouteur synchrone) qui dépose une notification `AVIS_ALERTES` par adresse, avec sa langue (nouvelle colonne
  `notification.notification.langue`). Réservation et dépôt sont validés ou annulés ensemble.
- Un échec de cette étape est journalisé (tenant et type d'exception seulement, jamais l'adresse) ; l'émission, déjà validée, n'est
  pas défaite, et les avis restent dans l'application.

Les nouvelles tables entrent dans la destruction du tenant (`EffacementTenantAdaptateur`) et la portabilité (tables du schéma
`pilotage` et colonne `langue` des notifications).

## Options écartées

- **Adresse 2** : une seconde copie de l'adresse, à vérifier, à tenir à jour et à détruire ; elle ouvre l'envoi vers une adresse que
  la plateforme n'a jamais authentifiée.
- **Adresse 3** : la revendication du jeton n'est disponible qu'à la connexion ; la passe d'envoi est planifiée, sans jeton.
- **Consentement 2** : l'administrateur ne peut consentir pour autrui ; l'adresse est personnelle (Loi 25).
- **Consentement 3** : l'opt-out n'est pas un consentement manifeste.
- **Cadence 2** : inonde une boîte à chaque passe chargée et sort du détail opérationnel de la plateforme.
- **Cadence 3** : retarde l'avis jusqu'à un jour ; une heure fixe par tenant serait une référence de plus à régler, sans demande.
- **Envoi 2** : une panne du relais ou de la rédaction ferait échouer l'émission des avis dans l'application.
- **Envoi 3** : perd les trois essais, le suivi et la purge de la file existante.

## Conséquences

- (+) Aucune adresse dans `pilotage` ; le consentement et son retrait sont prouvés et datés ; la destruction et la portabilité du
  tenant les couvrent.
- (+) Au plus un courriel par personne et par passe, au plus `plafond` par 24 heures, sans renseignement d'un tiers.
- (−) Les comptes fédérés (Entra, annuaire) n'ont pas d'adresse connue : ils ne peuvent pas choisir le courriel (question au client).
- (−) Un échec de l'étape d'envoi n'est pas rejoué : le résumé de cette passe est perdu, les avis restent dans l'application.
- (−) La liste d'administration des notifications montre l'adresse du destinataire, comme pour les autres types existants.
- (−) Le plafond (4 par défaut, 1 à 24) et la fenêtre glissante de 24 heures sont des hypothèses à confirmer par le client.
