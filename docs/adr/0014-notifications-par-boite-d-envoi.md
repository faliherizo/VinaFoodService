# ADR 0014 — Notifications courriel : boîte d'envoi transactionnelle, expédition planifiée, canal SMTP de l'exploitation

- **Statut :** Accepté · **Date :** 2026-11-12

## Contexte
Les avis exigent de prévenir par courriel les destinataires désignés par le tenant lorsqu'un message d'interface est mis en
exception ou qu'un événement de sécurité est détecté ; les alertes d'antibiogouvernance du module `decision` suivront la même voie.
Ces événements naissent dans la transaction d'un message HL7 ou d'une commande (`integration`, `incident`). Un serveur SMTP est lent, peut être indisponible et ne participe pas à la transaction ;
l'API peut tourner en plusieurs instances. Aucun renseignement de santé ne doit sortir par courriel.

## Options
1. **Envoi direct dans l'écouteur de l'événement.** Simple, mais la transaction du message HL7 attend le serveur SMTP ; une
   panne SMTP met le message en exception ou perd le courriel ; un courriel peut partir pour une transaction annulée.
2. **Écouteur après validation (`AFTER_COMMIT`) avec envoi asynchrone.** Plus d'attente, mais un arrêt de l'API entre la
   validation et l'envoi perd le courriel ; aucune reprise ni trace consultable.
3. **Courtier de messages (RabbitMQ, Kafka).** Fiable, mais un composant d'infrastructure de plus à exploiter, chiffrer et
   surveiller, pour deux types de notification.
4. **Boîte d'envoi (« outbox ») en base, préparée dans la transaction de l'événement, expédiée par un traitement planifié.**

## Décision
Option 4, dans un module `notification` :
1. les écouteurs (`MessageEnExceptionEcouteur`, par exemple) préparent, **dans la transaction de l'événement**, une
   notification par adresse désignée (type et destinataire seulement) : validée avec l'événement, annulée avec lui ;
2. l'expédition planifiée (`vinafood.notification.intervalle`, coupée par `expedition-active: false`) parcourt les tenants actifs,
   **page par page**, par le port publié `RepertoireLocatairesActifs` du module `locataire` (seul détenteur de la portée
   plateforme, ADR 0011), puis traite un lot par tenant **dans sa propre transaction, sous sa RLS** ;
3. le lot est lu `FOR UPDATE SKIP LOCKED` : deux instances n'expédient jamais la même notification ;
4. le canal SMTP (`spring-boot-starter-mail`) s'active par `spring.mail.host` et `vinafood.notification.expediteur`, fournis par
   l'exploitation (secrets au coffre) ; sans eux, la notification échoue « canal non configuré » sans nouvelle tentative. Une
   erreur SMTP est un échec passager, retenté au plus 3 fois, puis la notification passe en échec ;
5. le courriel est rédigé depuis `messages*.properties` (fr-CA puis en-CA) : texte générique du type et lien absolu
   (`vinafood.notification.adresse-application`) vers la vue, où l'authentification et les permissions s'appliquent.

## Conséquences
- **Positives :** aucune perte (la notification existe dès que l'événement est validé) ; la transaction HL7 n'attend jamais
  SMTP ; reprises bornées et motif consultable dans la boîte d'envoi ; aucun composant d'infrastructure ajouté.
- **Négatives :** délai d'expédition jusqu'à un intervalle (1 min par défaut) ; la boîte d'envoi grandit : sa purge relève de la
  rétention par catégorie ; la planification est locale à chaque instance (le verrou de lot suffit, aucun ordonnanceur
  distribué).
- **Vérification :** contrats de port (doublure et PostgreSQL), test d'intégration avec un vrai message HL7 en exception,
  expéditeur SMTP simulé (envoi, panne, canal absent), E2E `mt08-notifications.spec.ts`.
