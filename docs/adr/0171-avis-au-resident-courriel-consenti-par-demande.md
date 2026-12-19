# ADR 0171 — Avis au résident : courriel facultatif, consenti par demande, effacé à la fin de la demande

- **Statut :** Accepté (hypothèse de travail, Q-30 ouverte) · **Date :** 2026-12-19 · **Story :** VF-43 · **Exigences :** EF-57,
  ENF-12
- **Précise :** [ADR 0014](0014-notifications-par-boite-d-envoi.md) (boîte d'envoi des notifications, sans donnée de l'événement) ; suit l'avis au fournisseur de l'[ADR 0122](0122-commandes-fournisseurs-besoins-a-la-lecture-commande-figee-validation-et-avis.md)

## Contexte

Le résident dépose une demande de traiteur (VF-30) et en suit l'état dans « Mes demandes ». Pour minimiser les renseignements
personnels, il n'y est connu que par le sujet de son jeton : aucun nom ni aucune adresse n'est conservé.

Un refus, ou une demande de précision du chef, appelle pourtant une réaction rapide avant l'événement. La question Q-30 (canal :
courriel ou texto ?) reste sans réponse.

## Options

1. **Ne rien envoyer** ; le résident consulte « Mes demandes ». Écarté : une précision demandée reste sans réponse, et la demande
   est refusée faute de réponse.
2. **Adresse lue dans l'annuaire du tenant** à partir du sujet. Écarté : cela introduit une dépendance à un annuaire nominatif
   que le résident ne contrôle pas, et une adresse conservée hors de son choix.
3. **Texto.** Écarté pour l'instant : il demande un fournisseur d'envoi et un numéro de téléphone, encore plus nominatif ; aucun
   fournisseur n'est retenu au contrat.
4. **Courriel facultatif, donné par le résident à la demande, avec son consentement explicite.** Retenu.

## Décision

- **Activation par le tenant** : un paramètre versionné du traiteur, « avis au résident par courriel », désactivé par défaut. Il
  est remplacé sous `If-Match`, inscrit au journal de configuration, sous la permission `traiteur.parametrer`.
- **Au dépôt d'une demande**, si le canal est activé, le résident peut donner une adresse courriel et cocher son consentement.
  - Une adresse sans consentement est refusée (`traiteur.avis.consentement-requis`) ;
  - une adresse alors que le canal est désactivé est refusée (`traiteur.avis.canal-inactif`).
  - Le résident peut la retirer tant que la demande n'est pas finale.
- **Événement de domaine** `EtatDemandeTraiteurChange` (tenant, demande, nouvel état, adresse facultative), publié à chaque
  passage fait par **une autre personne que le demandeur** : acceptée, refusée, précision demandée, servie. Le résident n'est pas
  avisé de ses propres gestes.
- **Notification** : le module `notification` écoute l'événement et, si une adresse est présente, adresse une notification
  `DEMANDE_TRAITEUR`, non désignable. Le message ne contient que le type et le lien vers « Mes demandes », jamais le contenu de
  la demande ni le motif (règle 2 de l'ADR 0014).
- **Effacement** :
  - l'adresse est effacée de la demande dans la même transaction que son passage à un état final (refusée, servie, annulée) ;
  - la notification déjà préparée garde l'adresse jusqu'à son expédition, puis suit la rétention des notifications ;
  - la destruction et la portabilité du tenant couvrent la nouvelle colonne.
- **Lecture** : seul le demandeur voit son adresse, dans le détail de sa demande ; le chef et le gestionnaire ne voient
  qu'« avis par courriel : oui ou non ».

## Conséquences

- Positives :
  - aucune adresse n'est conservée sans le geste du résident, ni au-delà de la vie de la demande ;
  - le canal texto s'ajoutera comme un nouvel adaptateur du port d'expédition, sans toucher au traiteur ;
  - le comportement actuel (aucun avis) reste le défaut.
- Négatives :
  - le résident ressaisit son adresse à chaque demande. C'est le prix de la minimisation ; une préférence durable par résident
    reste à arbitrer avec le client (Q-30) ;
  - l'adresse transite en clair dans la base du tenant pendant la vie de la demande, protégée par la RLS et le chiffrement au
    repos de la base, comme les adresses des canaux fournisseurs.
- **Si le client répond autrement** :
  - texto : un adaptateur `ExpediteurTexto` et un champ téléphone soumis aux mêmes règles ;
  - aucun avis : le tenant laisse le canal désactivé.
