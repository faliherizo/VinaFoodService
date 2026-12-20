# ADR 0174 — Réponse du fournisseur à une demande de crédit ou de charge par le portail ; canal déterminé par le serveur

- **Statut :** Accepté (hypothèse de travail, Q-31 ouverte) · **Date :** 2026-12-19 · **Story :** VF-46 · **Exigences :** EF-43,
  ENF-24
- **Précise :** [ADR 0147](0147-controle-des-prix-factures-calcule-a-la-lecture.md) (cycle d'une demande) et
  [ADR 0101](0101-portee-d-organisation-donneur-prestataire-fournisseur.md) (portée d'organisation)

## Contexte

Une demande de crédit ou de charge émise au fournisseur est acceptée ou refusée par lui. Aujourd'hui, l'acheteur consigne cette
réponse (`POST …/demandes/{id}/reponse`). Le fournisseur rattaché lit déjà, dans le portail, ses factures et les demandes qui lui
sont émises : la portée est résolue en base, jamais lue du jeton.

La question Q-31 (le fournisseur répond-il lui-même ?) reste sans réponse. En attendant, l'acheteur ressaisit des réponses reçues
par courriel.

## Options

1. **Statu quo** (l'acheteur consigne). Écarté comme défaut : c'est une ressaisie, et un délai de plus avant le crédit.
2. **Route distincte pour le fournisseur.** Écarté : elle double la transition, ses contrôles et ses tests de contrat pour un même
   geste du domaine.
3. **Même transition, canal déterminé par la portée de l'appelant.** Retenu.

## Décision

- **Permission** `finance.controle.repondre`, distincte de la consignation. Elle n'est accordée qu'au rôle du fournisseur dans
  les données de démonstration. La règle d'accès de la route `…/reponse` admet l'une ou l'autre permission.
- **Canal** : le serveur détermine le canal de la réponse à partir de la portée résolue, jamais à partir du corps :
  - `PORTAIL_FOURNISSEUR` si l'appelant est rattaché à un fournisseur ;
  - `CONSIGNEE` sinon.

  Le canal est enregistré dans la réponse (`ReponseFournisseur.canal`) et publié dans le détail de la demande.
- **Portée** : un fournisseur ne répond qu'aux demandes **émises à son nom**. Une demande d'un autre fournisseur, ou d'un autre
  tenant, rend 404 ; une demande qui n'est pas émise rend la transition invalide. Le premier qui répond l'emporte : la réponse
  exige la version lue (`If-Match`), et le second reçoit 409 (`ModificationConcurrente`, ADR 0040), comme toute écriture sur une
  version dépassée de la plateforme.
- **Paramètre du tenant** `reponseDemandes` dans les paramètres du contrôle :
  - valeurs : `ACHETEUR`, `FOURNISSEUR` ou `LES_DEUX` (défaut) ;
  - un canal non permis par ce paramètre rend 403 (`finance.demande.canal-refuse`) ;
  - le paramètre est remplacé sous `If-Match` et inscrit au journal de configuration.
- **Avis** : une réponse par le portail prépare une notification `REPONSE_FOURNISSEUR`, désignable : le tenant en désigne les
  destinataires, comme pour les autres avis. Le message ne contient que le type et le lien.
- **Écran** : le portail du fournisseur liste les demandes qui lui sont émises, avec deux gestes, « Accepter » et « Refuser ».
  « Refuser » ouvre un `<dialog>` qui exige le motif.

## Conséquences

- Positives :
  - aucune ressaisie ;
  - la réponse est attribuable : le canal et l'acte sont publiés ;
  - une seule transition reste à tester ;
  - le tenant revient au comportement actuel par un paramètre.
- Négatives : le fournisseur dispose d'un geste d'écriture dans le tenant. Ce geste reste borné à ses demandes émises et au seul
  choix entre accepter et refuser ; la matrice d'accès du test d'intrusion le couvre.
- **Si le client répond autrement** : le paramètre passe à `ACHETEUR`.

## Précisions de l'implémentation (VF-46)

- Le statut du second répondant est 409 et non 412 : la plateforme rend 409 à toute écriture sur une version dépassée, en nommant
  l'auteur de la version courante (ADR 0040).
- La permission utilisée pour résoudre la portée est `finance.controle.repondre` si l'appelant la détient, sinon
  `finance.controle.saisir`. Le canal découle de la nature du périmètre obtenu : `PORTAIL_FOURNISSEUR` pour un fournisseur rattaché,
  `CONSIGNEE` pour le tenant ou des sites.
- L'événement publié s'appelle `ReponseFournisseurDonnee` (demande, numéro, canal, instant) ; il est publié pour chaque réponse,
  et seul l'écouteur de la notification filtre le canal du portail.
- Données : colonnes `finance.demande_ajustement.reponse_canal` (réponses antérieures reprises en `CONSIGNEE`) et
  `finance.parametres_controle.reponse_demandes` (défaut `LES_DEUX`).
- Écran : `/fournisseur/credits` (« Espace fournisseur » → « Mes crédits et charges »), route de la maquette 22.
