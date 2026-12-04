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
