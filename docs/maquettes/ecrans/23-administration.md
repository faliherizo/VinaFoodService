# 23 — Administration : référentiels, paramètres, rôles, connecteurs et reprise

| | |
|---|---|
| Exigences | EF-61 (paramètres configurables), EF-47 (seuils d'alertes), EF-64 et ADR 0104 (stratégie de prévision), EF-59 (reprise des données), EF-56 (intégrations) ; ENF-35, ENF-08 à ENF-10 |
| Stories | VF-00b (**fait** : gabarit de référentiels), VF-14 (seuils), VF-15 (durée hors ligne), VF-16 (stratégie), VF-26 (fédération, rôles), VF-27 et VF-28 (connecteurs), VF-29 (reprise) |
| Rôles | Administrateur : **E** (référentiels, paramètres, rôles, connecteurs) |
| Routes | `/administration/catalogues` (existante), `/administration/parametres`, `/administration/acces` (existante), `/administration/connecteurs` |
| Maquettes | [référentiels](../svg/23-referentiels-portable.svg) · [paramètres](../svg/23-parametres-portable.svg) · [connecteurs et reprise](../svg/23-connecteurs-reprise-portable.svg) |

![Référentiels](../svg/23-referentiels-portable.svg)

## Référentiels

Liste des catalogues du tenant (types de repas, types de plats, familles d'aliments, accords, causes et catégories de pertes,
allergènes, types de traiteur, unités et conversions…) avec leur nombre de valeurs ; le catalogue choisi s'affiche à droite :
code, libellé fr-CA, libellé en-CA, période de validité, « Modifier ». « Ajouter une valeur », « Nouveau catalogue ». Une
valeur ne se supprime pas : elle se ferme à une date (les données historiques la gardent). L'écran existant
« Catalogues et correspondances » du socle est la base ; la maquette précise la présentation en deux volets.

![Paramètres](../svg/23-parametres-portable.svg)

## Paramètres de l'organisation

- **Seuils d'alertes** (EF-47) : date limite, inventaire critique, écart d'inventaire significatif, écart de prix facturé.
- **Tablette hors ligne** (ADR 0102) : durée de vie des données, effacement à la déconnexion, comptage à l'aveugle,
  fréquence des prises d'inventaire.
- **Prévision et recommandations** (ADR 0104) : stratégie de prévision, historique pris en compte, poids de la météo.
- **Tableau de bord de l'organisation** (MT-06 a, VF-52) : composition par défaut (indicateurs retenus et leur ordre), puis
  **Profils du tableau de bord** : chaque profil (nom, priorité, rôles, indicateurs) est présenté avec « Modifier le profil « … » »
  et « Retirer le profil « … » » ; « Nouveau profil » ouvre une modale `<dialog>` (nom, priorité de 1 à 99, cases des rôles,
  indicateurs du profil). Un rôle déjà rattaché à un autre profil est refusé sous sa case. Les indicateurs cochés d'un profil
  forment une liste ordonnée, comme la composition par défaut : « Monter « … » » et « Descendre « … » » par indicateur, au
  clavier ; chaque déplacement est annoncé (« … en position 2 sur 4 ») et le focus reste sur la commande de l'indicateur déplacé
  (VF-56). Un indicateur coché s'ajoute en fin de liste ; décoché, il rejoint les autres dans l'ordre de la plateforme.
- Chaque modification est versionnée et inscrite au journal de configuration.

![Connecteurs et reprise](../svg/23-connecteurs-reprise-portable.svg)

## Connecteurs et reprise des données

- Onglet **Connecteurs** (sans maquette dédiée) : connecteur (financier, fournisseurs, météo, fédération d'identité), état
  (actif, en erreur), dernier échange, prochaine exécution, « Tester », « Journal ».
- Onglet **Reprise des données** (EF-59) : nouveau lot (type de données, fichier selon le gabarit) ; « Valider le lot » ;
  tableau des lots (lot, type, date, lignes, rejetées, état : Validé avec erreurs, Appliqué, Rejeté) ; « Rapport »
  (erreurs ligne par ligne), « Appliquer », « Rejouer ». Bandeau qui cite une erreur type et dit quoi corriger.

VF-29 (**fait**) : écran `/administration/connecteurs` (groupe Administration, `integration.lire` ; dépôt, application et
rejeu avec `integration.reprendre`). Écarts assumés avec la maquette :

- **Pas d'onglets** tant que l'onglet « Connecteurs » n'existe pas (VF-27, VF-28) : un seul onglet serait une liste d'onglets
  vide de sens. Titre « Connecteurs et reprise des données », puis les sections ci-dessous. *Levé par VF-28* : les deux
  onglets existent (voir plus bas).
- **Types proposés** : ceux que l'API publie (denrées, prix, recettes et, depuis VF-49, inventaire d'ouverture : site, denrée,
  quantité, unité, coût unitaire, lieu, numéro de lot, péremption). Aucun type n'est nommé par le client. *Écart résorbé par
  VF-49* : l'inventaire d'ouverture est proposé au dépôt et en gabarit ; un site qui a déjà des mouvements le refuse.
- **Fichier CSV UTF-8 seulement** (au plus 1 Mio, 5 000 lignes), pas de classeur `.xlsx` : la borne est rappelée sous le champ,
  un fichier plus lourd est refusé avant l'envoi.
- **Gabarits** : section dédiée, un bouton « Télécharger le gabarit … » par type, avec ses colonnes dans la langue de
  l'interface, plutôt qu'un seul bouton « Gabarit » à côté du formulaire (il faudrait d'abord choisir le type).
- **Activation des recettes** : case « Activer les recettes reprises » proposée pour le seul type recettes (sinon, brouillons).
- **Date d'ouverture** (VF-64) : champ date facultatif « Date d'ouverture », proposé pour les seuls types que l'API publie comme
  datés (inventaire d'ouverture) ; aide sous l'intitulé, refus sur le champ. La liste des lots l'écrit sous le type (« Ouverture
  du … »). Absent de la maquette, qui montre un lot de recettes.
- **Verdict annoncé** (`role="status"`) après « Valider le lot » : état et compteurs, et « Rapport du lot … ». Le bandeau
  « erreur type » est remplacé par le rapport, où chaque erreur nomme sa colonne et dit quoi corriger.
- **« Rejouer »** est offert sur un lot appliqué comme sur un lot rejeté (« Appliquer » sur un lot validé, avec ou sans
  erreurs) ; une modale `<dialog>` confirme, rappelle « une seule transaction » et que rien n'est dupliqué.
- **Rapport** : section sous la liste (résumé, case « Lignes rejetées seulement », lignes paginées, « Télécharger le rapport
  (CSV) », « Fermer le rapport »), plutôt qu'un écran séparé.

VF-28 (**fait**) : onglets « Connecteurs » et « Reprise des données » (`?onglet=reprise`, onglet actif conservé dans
l'adresse). L'onglet « Connecteurs » se limite aux **connecteurs fournisseurs** (EF-09, EF-37, EF-41). Écarts assumés :

- **Hôtes autorisés** du tenant en tête d'onglet (au plus 20, « Modifier les hôtes autorisés » en modale `<dialog>`) : c'est
  la liste contre laquelle chaque URL de connecteur est validée (SSRF), absente de la maquette.
- **Tableau des connecteurs** par fournisseur : protocole, capacités (prix, bons), état (actif, en erreur, disjoncteur ouvert,
  désactivé), dernier succès, prochain tirage ; « Régler », « Tester », « Tirer les prix », « Journal ». La modale de réglage
  ne demande que le **nom** du secret au coffre, jamais sa valeur. Connecteurs financier, météo et fédération : hors VF-28
  (le financier a son onglet, VF-27 ; le dernier vit dans « Rôles et accès », VF-26).
- **Journal** d'un fournisseur sous le tableau (filtre par type d'échange, résumés sans contenu échangé ni secret), plutôt
  qu'un écran séparé.
- **Envois de bons** (état, tentatives, prochaine reprise, « Relancer » d'un envoi abandonné) et **avis de livraison** reçus
  (« Écarts de l'avis … » ouvre la comparaison à la commande, chaque écart expliqué) : deux sections ajoutées.
- Le pré-remplissage de la réception par l'avis n'est pas encore affiché dans l'écran de réception (API livrée).

VF-27 (**fait**) : onglet « Connecteur financier » entre « Connecteurs » et « Reprise des données » (`?onglet=financier`), sur
le même écran et les mêmes permissions (`integration.lire`, écriture avec `integration.connecter`). Écarts assumés :

- **Onglet dédié** plutôt qu'une ligne « financier » au tableau des connecteurs : le connecteur financier est unique pour le tenant
  et porte ses correspondances, sa boîte d'envoi et ses chargements, qui ne tiennent pas dans une rangée.
- **Résumé** du connecteur (état : en service, en erreur avec la cause, suspendu, inactif, jamais servi ; stratégie ; données
  comptables du … et « l'échange suivant a échoué le … » ; prochains chargements, « à la demande » pour une fréquence 0) ;
  « Régler le connecteur financier » (modale `<dialog>` : stratégie, adresse OData, adresse du serveur de jetons OAuth 2.0, **nom**
  du secret au coffre, échanges assurés, deux fréquences, activation), « Tester la connexion », « Charger les budgets / factures /
  paiements » selon les échanges assurés ; issues annoncées (`aria-live`).
- **Correspondances comptables** : filtre par type, tableau paginé (type, code comptable, objet du tenant), « Ajouter une
  correspondance » (modale : type, code, site ou fournisseur choisi dans une liste ; denrée désignée par son identifiant), « Retirer ».
- **Boîte d'envoi comptable** (engagements, demandes de crédit ou de charge) : filtre par état, essais, cause du dernier échec,
  « Relancer » un envoi abandonné ; elle remplace « Journal » de la maquette pour ce connecteur.
- **Chargements comptables** : tableau paginé (données, fin, déclenchement, issue, lues, importées, déjà présentes, en quarantaine)
  et « Quarantaine » d'un chargement, ouverte sous le tableau : ligne, référence du document, motif qui dit quoi corriger.

## Rôles et accès

Écran existant du socle (`/administration/acces`) : rôles du tenant et permissions codées.

## Fédération et provisionnement

VF-26 (**fait**) : écran dédié `/administration/federation` (groupe Administration, `identite.lire`) plutôt qu'une section de
« Rôles et accès », qui serait trop longue à 390 px. Il suit le gabarit de « Annuaire et second facteur » ; pas de SVG dédié.

- **Provisionnement SCIM** : adresse SCIM à saisir chez le client, état du jeton (« Actif, émis le … » ou « Aucun jeton
  actif ») ; « Émettre un jeton » ou « Renouveler le jeton », « Révoquer le jeton » (confirmation). La modale d'émission
  avertit qu'un renouvellement coupe le provisionnement, puis montre le jeton **une seule fois**, sélectionné au focus,
  avec « Copier le jeton » et un message annoncé (copié, ou copie refusée par le navigateur).
- **Groupes provisionnés** : tableau paginé (groupe, membres, rôles donnés, « Rôles de … ») ; la modale coche les rôles du
  tenant, la liste cochée remplace la précédente.
- **Second facteur de l'administration** : état et preuve attendue ; « Modifier la protection » ouvre une case « Exiger le
  second facteur pour l'administration » et le champ « Preuve attendue (amr ou acrs) ». Exiger sans en porter la preuve est
  refusé, avec le message qui dit d'ouvrir d'abord une session avec second facteur.
- Sans `identite.administrer`, l'écran est en lecture seule (aucune commande d'écriture).

VF-01c (**fait**) ajoute à chaque utilisateur l'action « Organisation de … » : modale qui écrit l'organisation actuelle
(« le donneur d'ordre (aucune organisation partenaire) » ou « CODE — Nom (prestataire | fournisseur) »), puis une liste
déroulante « Organisation » dont l'option vide rend l'utilisateur au donneur d'ordre ; « Enregistrer l'organisation ». Un
utilisateur d'un prestataire ne voit que les sites desservis au jour ; celui d'un fournisseur n'en voit aucun.

## Licences et utilisation

VF-32 (**fait**) : écran dédié `/administration/licences` (groupe Administration, `licences.lire`, fonction administrative),
en lecture seule ; même gabarit que les autres sections d'administration, pas de SVG dédié.

- **Dernier relevé** : « Dernier relevé : 3 mars 2026 », puis « Utilisateurs actifs » et « Sites actifs » en liste de
  définitions. Absent tant qu'aucun relevé n'est pris.
- **Historique des relevés** : formulaire « Du » / « Au » (dates, bornes incluses) et « Afficher » ; tableau paginé
  (Jour, Utilisateurs actifs, Sites actifs, Relevé à), du plus récent au plus ancien. Le tableau est l'alternative textuelle
  de la série : aucun graphique n'est seul porteur de l'information.
- **États** : « Aucun relevé pour cette période. » ; une période inversée affiche, sous « Du », le message qui dit de corriger
  « Du » ou « Au ».
- **Console de la plateforme** : la fiche d'un tenant reprend la section « Historique des relevés » (même filtre, même
  pagination), lue dans la portée de ce tenant.

## États

Valeur de référentiel employée : fermeture permise, suppression absente. Paramètre invalide : « Erreur : la durée doit être
comprise entre 8 et 168 heures ». Lot en cours de validation : état « En validation » annoncé.

## Accessibilité propre

Le catalogue choisi est signalé par un repère visuel **et** `aria-current="true"` ; les libellés bilingues sont deux champs
distincts avec `lang`.

## Responsive

390 px : la liste des catalogues devient un champ de sélection au-dessus des valeurs ; paramètres sur une colonne.

## Annotations

- Référentiels : 1. Valeurs bilingues, datées ; aucune liste fixée par le logiciel.
- Paramètres : 1. Stratégies du logiciel, paramètres du tenant.
- Reprise : 1. Une reprise se valide, puis s'applique ; un lot se rejoue.

## Écarts de la livraison VF-14

Les seuils d'alertes (EF-47) sont livrés par VF-14 ([ADR 0149](../../adr/0149-alertes-metier-calculees-a-la-lecture-registre-de-sources.md)).
Écarts justifiés à la maquette :

| Maquette | Livraison | Motif |
|---|---|---|
| Seuils dans « Paramètres de l'organisation » (`/administration/parametres`) | Écran propre « Seuils des alertes » (`/administration/alertes`), permission `pilotage.alertes.configurer` | Les paramètres de l'organisation n'existent pas encore comme écran commun ; les alertes relèvent du module `pilotage` et de sa permission. |
| Seuils : date limite, inventaire critique, écart d'inventaire, écart de prix facturé | Un réglage par type (activation, seuil dans ses bornes, unité écrite) : utiliser en priorité, date limite, surplus, inventaire critique (marge en %), écart (%) ; plus les **niveaux critiques** par denrée, pour un site ou tous (recherche de denrée) | L'écart de prix facturé relève de VF-21 ; le niveau critique d'une denrée est la donnée qui rend l'inventaire critique calculable. |
| Modification versionnée et journalisée | Enregistrement sur la version lue (409 nommant l'auteur si elle est dépassée) ; journal de configuration `pilotage.alertes.remplacer` | Conforme. |

## Écarts de la livraison VF-40

| Écart | Motif |
|---|---|
| La durée de vie hors ligne des données d'un site a son propre écran, `/administration/synchronisation` (« Durée hors ligne »), plutôt qu'une rubrique des paramètres de l'organisation | Permission administrative distincte (`synchronisation.parametrer`) et version propre (`If-Match`) ; l'effacement à la déconnexion est fixé par l'ADR 0153, le comptage à l'aveugle et la fréquence des prises restent aux paramètres de l'inventaire |

## Écarts de la livraison VF-59

| Écart | Motif |
|---|---|
| L'écran « Seuils des alertes » (`/administration/alertes`) porte une section **« Avis d'alertes par courriel »** : nombre de courriels par personne et par 24 heures, de 1 à 24 (4 sans réglage), « Enregistrer le plafond » | Le plafond borne les courriels d'avis consentis (VF-59, [ADR 0186](../../adr/0186-avis-d-alertes-par-courriel-nominatif-consenti-et-regroupe.md)) ; même permission `pilotage.alertes.configurer`, de portée tenant ; chaque changement est consigné au journal de configuration |
