# ADR 0184 — Conservation des avis d'alertes par la rétention du tenant, et compteur des non lus par une lecture dédiée

- **Statut :** Accepté · **Date :** 2026-12-20 · **Story :** VF-56 · **Exigences :** EF-47, ENF-05, ENF-11, ENF-24
- **Précise :** [ADR 0178](0178-avis-d-alertes-par-abonnement-dans-l-application.md) (avis d'alertes par abonnement),
  [ADR 0105](0105-categories-de-conservation-du-socle-alimentaire.md) (catégories de conservation),
  [ADR 0015](0015-purge-par-fonction-de-base-a-liste-blanche.md) (destruction par fonction propriétaire)

## Contexte

VF-50 émet un avis par alerte nouvelle et par abonné (`pilotage.avis_alerte`). Rien ne retire ces avis : un tenant de 200 sites et
de quelques dizaines d'abonnés en produit des milliers par mois, qui ne servent plus une fois l'alerte traitée. Le client n'a pas
fixé leur durée de conservation (question Q-56 : hypothèse de 90 jours, réglable).

Les avis ne se lisent aujourd'hui que dans l'écran des alertes. Le client attend un compteur des non lus visible partout (maquette 01,
Q-56). L'en-tête est rendu sur chaque écran : sa lecture doit être légère et ne pas alourdir la session.

## Options

### Conservation

1. **Catégorie `AVIS_ALERTES` du module `retention`** (famille administrative, 7 à 730 jours, 90 par défaut), purgée par la tâche
   planifiée existante et la fonction propriétaire `retention.purger`.
2. Paramètre propre aux alertes (`pilotage.parametres_alerte`) et tâche de purge dans `pilotage`.
3. Aucune purge ; un plafond d'avis par personne.

### Compteur

1. **Route dédiée** `GET /api/v1/pilotage/alertes/avis/non-lus` rendant `{nonLus}`.
2. Champ de la session (`GET /configuration/session`).
3. Lecture de la première page des avis (`GET …/avis?taille=1`) et de son champ `nonLus`.

## Décision

**Conservation : option 1.**
- La durée est une donnée du tenant, réglée à l'écran « Conservation et archivage » comme les autres catégories (ADR 0005) ; sans
  choix du tenant, 90 jours (`CategorieRetention.parDefaut`, même mécanisme que le journal des accès).
- La purge planifiée de la rétention sert chaque tenant actif, par lots de 1 000 (fonction : 5 000 au plus), avec l'horloge
  injectée ; chaque destruction non vide est consignée au registre des opérations (journal de la rétention).
- Les avis partent **lus ou non**, à l'échéance comptée depuis leur émission : l'alerte elle-même est recalculée à la lecture
  (ADR 0149) ; un avis échu n'apprend plus rien.
- Le rôle applicatif n'a toujours aucun `DELETE` sur `pilotage.avis_alerte` ; seule la fonction propriétaire retire des lignes, et
  refuse un tenant autre que celui de la transaction. Un tenant qui fixe une durée d'archivage obtient l'archivage en famille
  administrative, comme pour les notifications.
- Le changeset `retention:011-avis-alertes` reprend les trois fonctions en entier (ADR 0105) ; un index `(locataire_id, emis_le)`
  borne la recherche des avis échus.

**Compteur : option 1.**
- Un compte sur un index partiel des avis non lus du destinataire (`WHERE lu_le IS NULL`) ; le destinataire est le sujet de la
  session, jamais un paramètre. Ouvert à toute session du tenant, comme « mes avis » (ADR 0178).
- Le client lit le compteur sous une clé préfixée du tenant, rangée sous celle des avis : « Marquer comme lu » l'invalide avec la
  liste. Il le relit au plus une fois par minute tant que la page est visible ; SLO de lecture unitaire (L1, 150 ms).
- L'en-tête affiche un lien « n avis non lus » vers « Mes avis », dans une région `aria-live` polie, sans rôle `status` (chaque écran
  garde son message d'état propre). En échec, rien n'est affiché plutôt qu'un chiffre faux.

## Options écartées

- **Conservation 2** : dupliquerait la planification, le registre, les bornes et l'écran que la rétention fournit déjà, et
  donnerait au rôle applicatif un `DELETE` sur la table.
- **Conservation 3** : un plafond garde des avis sans objet et en retire de récents ; il ne répond pas à la minimisation (ENF-05).
- **Compteur 2** : la session est lue et mise en cache longtemps par le client ; elle relèverait du module `configuration`, qui
  devrait lire `pilotage` à chaque ouverture, et le compteur serait périmé dès le premier avis.
- **Compteur 3** : lit une page, le nom des sites et compte tous les avis : plus lourd, pour un seul nombre.

## Conséquences

- (+) Aucune table ni tâche nouvelle ; la durée des avis se règle, s'archive et se consigne comme celle des autres données.
- (+) Le compteur coûte un compte indexé par minute et par session visible.
- (−) Toute story qui ajoute une catégorie de conservation doit reprendre la branche `AVIS_ALERTES` des trois fonctions (la purge
  par défaut de chaque tenant échouerait sinon : `PurgeAdaptateurTest` et `RetentionControllerTest` le détectent).
- (−) Le compteur ne se met pas à jour en direct à l'émission d'un avis : il suit au plus une minute plus tard.
