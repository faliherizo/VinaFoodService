# ADR 0120 — Cycle de menus versionné, validation par une autre personne, historique des repas en ajout seul

- **Statut :** Accepté · **Date :** 2026-12-05 · **Story :** [VF-08](../stories/VF-08.md) · **Exigences :** EF-18, EF-27 ;
  ENF-11
- **S'appuie sur :** [ADR 0040](0040-edition-concurrente-verrou-optimiste.md) (verrou optimiste),
  [ADR 0003](0003-cqrs-sans-event-sourcing.md) (CQRS)

## Contexte

Plusieurs personnes composent le même cycle (conseillère, gestion de contrats), qui passe ensuite en validation. L'appel exige
que la modification d'un choix soit tracée (EF-27) et la maquette prévoit une validation par la gestion de contrats. VF-07 a
laissé le cycle sans verrou (point ouvert).

## Options

Concurrence : (a) dernier écrivain gagnant ; (b) **version du cycle**, `If-Match` sur chaque écriture du cycle ; (c) version
par repas.

Trace : (i) journal de configuration ; (ii) **historique propre au menu, en ajout seul** (avant, après, motif, auteur, instant) ;
(iii) événements rejoués.

Validation : (α) simple changement d'état par qui a la permission ; (β) **décision par une autre personne que celle qui a
soumis**.

## Décision

**(b), (ii), (β).**
- Le cycle porte une révision (ADR 0040). Composer un repas, soumettre, approuver et retourner exigent `If-Match` (428), sinon
  409 nommant l'auteur. L'écriture est une mise à jour conditionnelle sur la version lue.
- Machine d'états du domaine : `BROUILLON` → `EN_VALIDATION` → `APPROUVE` | `RETOURNE` → `EN_VALIDATION`. Seuls le brouillon et
  le cycle retourné se modifient. La soumission est refusée pour un cycle vide ou non conforme aux règles bloquantes.
- `menu.modification_menu` reçoit, dans la transaction du remplacement, les choix avant et après, le motif, l'auteur (sujet) et
  l'instant ; le rôle applicatif n'a que `SELECT, INSERT`.
- `menu.valider` décide ; celui qui a soumis ne décide pas (séparation des tâches).
- Les journées d'exception (routes de VF-07, sans `If-Match`) passent sous la **même version** : l'adaptateur incrémente la
  version du cycle par une mise à jour conditionnelle sur la version chargée **et** un état modifiable. Zéro ligne : 409
  `menu.cycle.non-modifiable` si le cycle a été soumis entre-temps, sinon 409 de version concurrente. Une journée d'exception
  ne peut donc plus changer un cycle en validation ni écraser une composition simultanée.

## Conséquences

- **Positives** : aucune perte silencieuse ; l'historique répond à EF-27 sans alourdir le journal de configuration ; la
  validation n'est pas une formalité.
- **Négatives** : une seule version pour tout le cycle — deux personnes qui composent deux jours différents se gênent (409,
  rechargement). Un tenant d'une seule personne ne peut pas approuver ses propres cycles.
- **Suivi** : version par repas si les conflits gênent (mesure en exploitation) ; nouvelle version d'un cycle approuvé ;
  publication aux chefs ; `If-Match` sur les routes des journées d'exception (le verrou est pris sur la version chargée,
  pas encore sur la version lue par le client) et auteur de la révision mis à jour par ces routes.

## Options écartées

- **(a)** : perte silencieuse d'une saisie (ADR 0040).
- **(c)** : plus fin, mais la soumission et la validation portent sur le cycle entier ; deux niveaux de version compliquent le
  client sans demande.
- **(i)** : le journal de configuration est réservé à la configuration du tenant (ADR 0013) ; un menu est une donnée de
  planification.
- **(iii)** : CQRS sans event sourcing (ADR 0003).
- **(α)** : la validation par la gestion de contrats n'aurait pas de sens si l'auteur pouvait s'approuver.
