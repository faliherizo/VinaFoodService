# 20 — Espace résident (menu du jour, traiteur) et examen des demandes

| | |
|---|---|
| Exigences | EF-57 (demande de service de traiteur, sortie d'inventaire), EF-58 (mobile iOS et Android) ; matrice : le résident **lit le menu du jour** |
| Stories | VF-30 (traiteur) ; menu du jour : **aucune story** (point ouvert, README §6), lecture du cycle de VF-08 |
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

- **Menu du jour** (`/resident/menu-du-jour`) : non livré, faute de story (point ouvert, README §6). L'espace résident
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
