# ADR 0178 — Avis d'alertes métier par abonnement, dans l'application, calculés sous les permissions de chaque abonné

- **Statut :** Accepté · **Date :** 2026-12-20 · **Story :** VF-50 · **Exigences :** EF-47, ENF-11, ENF-24, ENF-35
- **Précise :** [ADR 0149](0149-alertes-metier-calculees-a-la-lecture-registre-de-sources.md) (alertes calculées à la lecture),
  [ADR 0150](0150-accuses-d-alerte-en-ajout-seul.md) (accusés), [ADR 0163](0163-lectures-composees-du-pilotage-multi-sites-en-une-transaction.md) (lecture unique)

## Contexte

Les alertes métier (VF-14) sont calculées à la lecture, sous les permissions de l'utilisateur de la requête. Personne n'est avisé
d'une alerte qui apparaît : il faut ouvrir la liste. Le module `notification` du socle est une **boîte d'envoi de courriels** :
chaque notification porte un type et une **adresse** (ADR 0014, règle 2), désignée par le tenant par type ou adressée par
l'événement (ADR 0122, 0171). Il ne connaît ni les utilisateurs, ni leurs permissions, ni les rôles.

Trois questions : où vit l'abonnement, par quel canal l'avis parvient, et comment calculer hors requête les alertes **qu'un
abonné a le droit de lire**.

## Options

### Canal
1. **Courriel par la boîte d'envoi.** Écarté : l'adresse d'un utilisateur n'est pas une donnée du socle (le sujet du fournisseur
   d'identité seul est gardé) ; il faudrait recueillir et consentir une adresse par personne, comme VF-43 l'a fait pour le seul
   résident et pour la durée d'une demande. Ce n'est pas trivial : hors périmètre.
2. **Avis dans l'application**, nominatif (sujet), lu dans l'écran des alertes. **Retenu.**

### Lieu
1. **Nouveau type de `notification`**, alimenté par un événement de `pilotage`. Écarté : le module est adressé par courriel, sans
   destinataire nominatif ; y ajouter une boîte de réception nominative changerait son contrat pour un seul usage.
2. **Abonnements et avis dans `pilotage`**, contexte des alertes. **Retenu** : la clé de l'alerte, son type, son site et la portée
   de lecture y sont déjà ; aucun module n'en lit un autre hors de ses ports.

### Calcul hors requête
1. **Calcul unique sans portée, filtré ensuite par abonné.** Écarté : la permission exigée dépend de la source (deux sources pour
   l'écart), et certaines sources (anomalies) appliquent elles-mêmes la portée courante ; on dupliquerait la règle.
2. **Calcul sous la portée de chaque abonné**, la même que la liste (VF-14, VF-34b), en posant ses permissions résolues comme
   contexte de sécurité le temps du calcul. **Retenu**, avec un calcul par **jeu de permissions distinct** : les abonnés d'un même
   rôle à la même portée partagent un calcul.

### Doublons et concurrence
1. **Verrou distribué de la tâche planifiée.** Écarté : le dépôt n'en a pas, et il ne protège pas d'une reprise après panne.
2. **Clé unique en base** `(locataire_id, cle, destinataire)` et `INSERT … ON CONFLICT DO NOTHING`. **Retenu** : deux passages ou
   deux instances ne produisent qu'un avis ; une concurrence ne coûte qu'un calcul.

## Décision

- **Abonnement** : un abonné est un **utilisateur** (son sujet, jamais lu du corps) ou un **rôle** du tenant (donnée du tenant,
  désignée par `pilotage.alertes.configurer` sur tout le tenant, journalisée). Une cible est un type d'alerte, pour un site ou pour
  tous les sites lisibles ; au plus 50 cibles. Un utilisateur ne s'abonne qu'aux types dont il lit la source sur le site visé (ou
  sur au moins un site) ; un site hors portée rend 404.
- **Émission** : tâche planifiée par tenant actif (`vinafood.pilotage.avis-alertes.active`, `intervalle`). Membres **actifs** des
  rôles abonnés lus par le port publié `commun.RolesAttribues` (identite) ; permissions de chaque abonné résolues comme pour une
  requête (`ResolutionPermissions`, puis modules du tenant). Une alerte produit un avis si elle est **nouvelle** (aucun accusé :
  une alerte vue ou traitée n'est jamais notifiée) et couverte par une cible de l'abonné. « Nouvelle depuis le dernier passage »
  est garanti par la clé unique : un avis déjà émis ne l'est plus.
- **Contenu** : type, site, instant et lien `/alertes?site=…&type=…` ; ni facteur, ni nom d'objet, ni donnée personnelle.
- **Lecture** : mes avis paginés et le nombre de non lus ; seul `lu_le` est modifiable (droit de colonne).
- **Destruction et portabilité** : les tables des alertes portent `locataire_id` ; `detruire_tenant` et l'export les parcourent par
  le catalogue. Les essais nomment désormais chaque table des alertes.

## Conséquences

- Un utilisateur nouvellement abonné reçoit, au passage suivant, un avis pour chaque alerte encore nouvelle qu'il peut lire : c'est
  voulu (il demande à être tenu informé), et borné par ses cibles.
- Le coût d'un passage croît avec le nombre de jeux de permissions distincts, pas avec le nombre d'abonnés ; la tâche est coupée
  par propriété.
- Une perte de permission retire les avis suivants (calcul sous la portée du moment) ; les avis déjà émis restent lisibles par
  leur destinataire, sans contenu sensible.
- Les avis s'accumulent : leur rétention reste à inscrire au module `retention` (point ouvert de VF-50).
- Le courriel pourra s'ajouter par un adaptateur si une adresse nominative consentie entre au socle, sans changer l'abonnement.
