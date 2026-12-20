# 20 — Espace résident (menu du jour, traiteur) et examen des demandes

| | |
|---|---|
| Exigences | EF-57 (demande de service de traiteur, sortie d'inventaire), EF-58 (mobile iOS et Android) ; matrice : le résident **lit le menu du jour** |
| Stories | VF-30 (traiteur) ; menu du jour : [VF-42](../../stories/VF-42.md) (ADR 0170), lecture du cycle approuvé de VF-08 |
| Rôles | Résident : **E (ses demandes)**, **L (menu du jour)** ; chef : **E (examiner)** ; conseiller, gérant : **L** |
| Routes | `/resident/menu-du-jour`, `/resident/traiteur`, `/resident/traiteur/nouvelle`, `/site/traiteur` |
| Maquettes | [menu du jour](../svg/20-menu-du-jour-telephone.svg) · [demande](../svg/20-traiteur-demande-telephone.svg) · [mes demandes](../svg/20-traiteur-mes-demandes-telephone.svg) · [examen, portable](../svg/20-traiteur-examen-portable.svg) |

## Téléphone (390 px) : espace résident

![Menu du jour](../svg/20-menu-du-jour-telephone.svg)

**Menu du jour** : site et date ; « Jour précédent », « Jour suivant » ; onglets des types de repas ; une carte par plat :
nom, type, **allergènes écrits** (ou « Aucun allergène déclaré ») ; lien « Demander un service de traiteur ». Aucune
donnée personnelle affichée ; aucun coût.

![Demande de service de traiteur](../svg/20-traiteur-demande-telephone.svg)

**Nouvelle demande** : type de service (référentiel du tenant : gâteau, BBQ, 5 à 7, pause-café, dîner de travail,
breuvages…), date, heure (avec le délai minimal du tenant en aide), nombre de personnes, lieu, restrictions alimentaires ;
« Envoyer la demande » et « Annuler », pleine largeur.

![Mes demandes](../svg/20-traiteur-mes-demandes-telephone.svg)

**Mes demandes** : « Nouvelle demande » ; une carte par demande : objet, date et lieu, état écrit (En examen, Acceptée,
Refusée, Modification proposée), motif d'un refus ; pagination.

## Portable : examen par le chef

![Examen des demandes](../svg/20-traiteur-examen-portable.svg)

Onglets « À examiner (n) », « Acceptées », « Refusées » ; tableau (demande, demandeur, date, personnes, état) ; carte de
détail : lieu, restrictions, proposition, **coût estimé**, message au résident ; « Accepter », « Proposer une
modification », « Refuser avec un motif » (destructeur). Une demande acceptée crée une production et sa **sortie
d'inventaire** (EF-57).

## États

Délai minimal non respecté : « Erreur : la demande doit être faite au moins 72 heures à l'avance. » Aucun menu publié : « Le
menu de ce jour n'est pas encore publié. » Service désactivé par le tenant (exigence facultative) : l'espace résident ne
montre que le menu du jour.

## Accessibilité propre

Téléphone : cibles de 44 px au moins, pleine largeur ; champs `type="date"` et `type="time"` ; erreurs reliées aux champs ;
la confirmation d'envoi est annoncée et renvoie à « Mes demandes ».

## Responsive

Les écrans du résident sont conçus à 390 px ; à 768 px et plus, ils gardent une colonne de 40 rem centrée. L'examen par le
chef suit le gabarit portable ; à 390 px, le détail s'ouvre en plein écran.

## Annotations

- Menu : 1. Types de repas du tenant ; allergènes écrits.
- Demande : 1. Types de service du tenant ; délai minimal en aide.
- Mes demandes : 1. État et motif écrits.
- Examen : 1. Décision du chef ; l'acceptation crée la production et la sortie d'inventaire.

## Écarts de la livraison VF-30

Livrés avec [VF-30](../../stories/VF-30.md) ; le menu du jour reste hors de cette story.

- **Menu du jour** (`/resident/menu-du-jour`) : non livré avec VF-30 ; livré avec VF-42 (voir plus bas). L'espace résident
  compte « Mes demandes » et « Nouvelle demande », regroupées sous « Espace résident » dans la navigation.
- **« Modification proposée » devient « Précision demandée »** : le chef ne réécrit pas la demande, il demande une précision
  par un message (obligatoire) ; le résident lit ce message sur sa carte et modifie lui-même sa demande, qui repasse en examen.
  La commande du chef devient « Demander une précision » (SVG d'examen mis à jour). Une demande en précision ne peut plus
  qu'être refusée par le chef, ou modifiée ou annulée par le résident.
- **Mes demandes** : chaque carte porte « Modifier la demande » (en examen ou en précision) et « Annuler la demande »
  (destructeur, confirmé dans une modale `<dialog>`, permis jusqu'à l'acceptation incluse). Le message du chef s'écrit selon
  l'état : « Motif : », « Précision demandée : », « Message du chef : ». La confirmation d'envoi est annoncée en tête de la
  liste (`role="status"`).
- **Nouvelle demande** : champ « Site » ajouté, présélectionné lorsqu'un seul site est ouvert aux demandes du résident ;
  champ « Mets souhaités ou remarques » ajouté ; l'aide des restrictions demande des nombres de personnes (« 2 sans
  gluten ») et interdit de nommer quelqu'un. Le délai minimal s'affiche en aide de la **date** ; son refus est relié au champ
  « Date » (« La demande doit être faite plus tôt : respectez le délai minimal indiqué. »), le délai étant une donnée du tenant.
- **Examen** : choix du « Site examiné » en tête (l'adresse garde site, onglet, page et demande ouverte) ; troisième onglet
  « Refusées ou annulées » (SVG mis à jour) ; le tableau garde ses colonnes, la colonne « Action » porte « Examiner ».
- **Proposition** : éditeur ajouté — mets du bottin (en portions, le nombre de personnes par défaut, bottin paginé) et
  denrées cherchées par nom (dans leur unité principale), quantités modifiables, au plus 30 articles. « Estimer le coût »
  chiffre la proposition au site et à la date de la demande sans rien enregistrer ; le coût retenu est **figé** à
  l'acceptation. Un coût partiel le dit ; sans accès aux coûts du site, le coût n'est pas affiché et la phrase l'explique.
- **« Marquer comme servie »** ajouté sur une demande acceptée : c'est le service, et non l'acceptation, qui enregistre la
  **sortie d'inventaire** (EF-57, ADR 0145) ; l'acceptation fige la proposition et son coût.
- **« Paramètres »** ajouté (permission `traiteur.parametrer`) : délai minimal en heures (0 à 720), donnée du tenant
  (ADR 0005), versionnée ; un conflit de version nomme l'auteur et recharge sans effacer la saisie.
- **Historique** de la demande (états successifs et messages) replié dans le détail.
- **Responsive** : le détail s'affiche à droite du tableau à partir de 1200 px ; en deçà, il s'empile sous le tableau en pleine
  largeur au lieu de s'ouvrir en plein écran (aucune superposition, focus conservé). Après un refus, la commande disparaissant,
  le focus revient sur la carte de détail.
- **Avis au résident** : aucun courriel ni notification ; le résident lit l'état et le message dans « Mes demandes ».

## Écarts de la livraison VF-42

Livré avec [VF-42](../../stories/VF-42.md) (ADR 0170, permission `menu.consulter-jour`).

- **Menu du jour** : premier lien de « Espace résident ». Seul le menu d'un cycle **approuvé** est montré ; un jour sans
  cycle approuvé affiche « Le menu de ce jour n'est pas encore publié. », un jour publié sans repas « Aucun repas n'est servi
  ce jour. ». Le jour courant est celui du **fuseau du site** ; la date s'écrit en toutes lettres, suivie de « (aujourd'hui) ».
- **Site** : nommé en tête (« Site : … ») quand le résident n'en lit qu'un ; sinon liste « Site » et « Afficher le menu ».
  Sans site consultable : « Aucun site ne vous donne accès à son menu du jour. »
- **Jours** : « Jour précédent », « Aujourd'hui » (ajouté) et « Jour suivant », dans une fenêtre de 7 jours avant et après
  aujourd'hui ; au bord de la fenêtre, la commande reste atteignable au clavier mais inactive (`aria-disabled`), sans perdre le
  focus. Le changement de jour est annoncé (`role="status"`). L'adresse garde site, jour et repas.
- **Cartes** : nom du plat, « Type : … » quand le mets est classé, « Allergènes : … » ou « Aucun allergène déclaré », et
  « Traces possibles : … » à part. Allergènes calculés des ingrédients de la version active de la recette.
- **Lien « Demander un service de traiteur »** : affiché seulement avec `traiteur.demander`.

## Écarts de la livraison VF-43 — avis par courriel

Livré avec [VF-43](../../stories/VF-43.md) ([ADR 0171](../../adr/0171-avis-au-resident-courriel-consenti-par-demande.md),
hypothèse Q-30). Remplace, quand le tenant l'active, la note « Avis au résident : aucun courriel » de VF-30.

- **Paramètres du traiteur (modale du chef)** : case « Aviser les résidents par courriel », décochée par défaut, sous le délai
  minimal, avec son aide (« Désactivé, aucune adresse n'est recueillie »). Enregistrée avec le délai, sur la version lue.
- **Nouvelle demande et modification** : groupe « Avis par courriel (facultatif) » (`fieldset` + `legend`) sous les remarques,
  affiché seulement si le tenant offre l'avis, ou si la demande modifiée porte déjà une adresse (pour pouvoir la vider). Champ
  « Courriel pour être avisé » (type `email`), puis case « J'accepte de recevoir ces avis à cette adresse », **décochée à chaque
  envoi** ; chaque aide dit ce que contient l'avis (un lien vers « Mes demandes », rien de la demande) et quand l'adresse est
  effacée. Une adresse sans case cochée est refusée sur la case.
- **Carte de « Mes demandes »** : ligne « Avis par courriel à … » et commande « Retirer l'adresse d'avis », tant que la demande
  n'est ni refusée, ni servie, ni annulée ; le retrait est annoncé (`role="status"`).
- **Détail côté chef** : ligne « Avis au résident par courriel : oui / non » — jamais l'adresse.

## Écarts de la livraison VF-48 — imputation des services servis

Livré avec [VF-48](../../stories/VF-48.md) ([ADR 0176](../../adr/0176-imputation-interne-des-services-de-traiteur-servis.md)).
Aucun écran nouveau.

- **Paramètres du traiteur (modale du chef)** : deux onglets (motif « tabs » de l'APG, flèches, Début et Fin) : « Délai et
  avis » (contenu antérieur, inchangé) et « Imputation au budget ». Le second porte une phrase d'explication (coût de revient =
  sorties d'inventaire + forfait par personne ; imputé au budget du site à la date du service ; aucune facture au résident), la
  liste « Catégorie budgétaire » (Consommation, Engagement, Aucune imputation) avec son aide, puis le groupe « Forfait par
  personne, par type de service » : un champ numérique par type **en vigueur**, libellé du nom du type, vide valant 0 ; une
  erreur est écrite sous le champ en cause. Enregistrement sur la version lue ; un conflit nomme l'auteur et recharge sans
  effacer la saisie.
- **Détail d'une demande servie** : section « Coût du service » sous le reste du détail — sorties d'inventaire, forfait
  (« 2,50 $ × 12 personnes »), coût de revient, puis la phrase d'imputation avec la référence `TRAITEUR-XXXXXXXX` et la date
  d'établissement. Sans accès aux coûts du site, les montants ne sont pas affichés et la phrase l'explique ; la catégorie et la
  référence restent lisibles. Un coût nul dit que rien n'est imputé.
