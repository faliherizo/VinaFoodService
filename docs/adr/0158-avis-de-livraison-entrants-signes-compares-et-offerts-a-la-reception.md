# ADR 0158 — Avis de livraison entrants : signature HMAC par fournisseur, comparaison expliquée, pré-remplissage de la réception

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-28](../stories/VF-28.md) · **Exigence :** EF-41
- **S'appuie sur :** [ADR 0104](0104-recommandations-explicables-par-strategies.md) (constats expliqués), [ADR 0157](0157-connecteurs-fournisseurs-strategies-secrets-au-coffre-ssrf-et-envoi-differe.md)
  (connecteurs, secrets)

## Contexte

Le fournisseur annonce ce qu'il livre (avis d'expédition, ASN) ; le client veut contrôler l'exactitude du bon de livraison
contre la commande (EF-41) avant de recevoir. Le système du fournisseur n'a pas de compte d'utilisateur : la route entrante doit
pourtant refuser par défaut (OWASP API2), résister au rejeu, borner la taille et valider le schéma (API4, API8). La réception
(VF-10) appartient à l'approvisionnement, dont le domaine ne doit pas changer.

## Options

Authentification : (a) jeton client OAuth par fournisseur dans Keycloak ; (b) **signature HMAC-SHA256** de
`horodatage + "." + corps` avec le secret du connecteur (`X-Vinafood-Signature: sha256=<hex>`), horodatage à ± 5 min,
comparaison en temps constant ; (c) adresse IP autorisée.

Comparaison : (i) écrite dans la réception ; (ii) **calculée par `integration`** au moment de recevoir, à partir de la commande lue
par le port publié `CommandesAttendues` (implémenté par l'approvisionnement), et conservée avec l'avis.

Pré-remplissage : (1) nouveau port de l'approvisionnement que la réception appelle ; (2) **lecture par le client** de
`GET /api/v1/integration/avis-livraison?commande=` à l'ouverture de la réception, qui propose les quantités annoncées.

## Décision

**(b), (ii), (2).**
- Route `POST /api/v1/integration/avis-livraison` ouverte au filtre de sécurité (`permitAll`) mais authentifiée par l'application :
  tenant (`X-Vinafood-Locataire`, inscrit et actif), fournisseur (`X-Vinafood-Fournisseur`) au connecteur actif doté de la
  capacité `AVIS` et d'un secret présent au coffre, horodatage en secondes, signature. **Tout refus d'authentification rend la même
  réponse 401** `integration.echanges.avis-non-authentifie`, sans dire quelle condition a échoué.
- Corps lu au plus 256 Kio + 1 octet ; schéma strict (champs connus seulement, types attendus, ≤ 500 lignes, quantités bornées,
  code produit et numéros contrôlés par leurs objets valeur) ; un défaut rend 400 `avis-illisible`.
- Idempotence par (fournisseur, numéro d'avis) : un rejeu rend 200 `dejaRecu=true` sans rien écrire ; une commande inconnue, non
  envoyée ou d'un autre fournisseur rend 422 `avis-commande-inconnue`.
- Comparaison ligne à ligne par code produit : `CONFORME`, `QUANTITE` (différence annoncée moins commandée), `MANQUANT`,
  `SUBSTITUTION` (ligne annoncée qui `remplace` un code commandé), `NON_COMMANDE` ; chaque écart publie la ligne commandée et la ligne
  annoncée qui le fondent.
- Lecture : `integration.lire` (tout le tenant) ou `integration.avis.lire`, filtrée par les sites autorisés (chef de cuisine).

## Conséquences

- **Positives** : aucun compte machine à gérer dans le fournisseur d'identité ; le secret est le même que pour les appels sortants
  du connecteur ; le domaine de l'approvisionnement est intact ; les écarts sont expliqués et conservés tels que reçus.
- **Négatives** :
  - le pré-remplissage se fait dans le client : la réception enregistrée reste saisie (et confirmée) par une personne ;
  - un fournisseur qui annonce à nouveau sous le même numéro n'est pas pris en compte (envoyer un nouveau numéro) ;
  - l'horloge du fournisseur doit être juste à 5 minutes près ;
  - le secret est symétrique : sa rotation se coordonne avec le fournisseur.

## Complément VF-53 (2026-12-20)

L'option de pré-remplissage passe de (2) à **(1)** : la lecture d'une réception (`GET /api/v1/approvisionnement/receptions/{commandeId}`)
joint le **dernier avis reçu** pour la commande (`avisLivraison`, absent sans avis ou une fois la réception attestée), lu par le
port publié `AvisLivraisonPublies` du module `integration`, sur le modèle d'`EnvoisBons`. La réception est déjà filtrée par la
portée d'organisation et les sites autorisés : le chef de cuisine voit l'avis sans la permission `integration.avis.lire`, et le
client ne compose plus deux appels.

- Chaque ligne d'avis peut annoncer un **lot** (`NumeroLotAnnonce`, 40 caractères au plus) et une **date de péremption** ; l'écart
  les publie avec la ligne annoncée.
- Le client propose, à l'ouverture du constat d'un article non encore constaté, la quantité, la péremption et le substitut annoncés,
  avec la mention « proposé par l'avis du fournisseur » ; rien n'est enregistré sans que la personne confirme. Les lignes annoncées
  non commandées sont signalées, jamais ajoutées.
- Le numéro de lot du fournisseur n'est pas conservé dans le constat ni dans le lot d'inventaire (point ouvert de VF-53).
