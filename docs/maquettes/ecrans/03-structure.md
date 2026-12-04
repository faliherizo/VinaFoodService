# 03 — Structure : sites, lieux de stockage, organisations partenaires

| | |
|---|---|
| Exigences | EF-61 (paramètres de l'organisation), EF-52 (portée du prestataire) ; ENF-35 |
| Stories | VF-01a (**fait**), VF-01b (organisations, affectations, modification d'un site), VF-01c (portée d'organisation) |
| Rôles | Administrateur : **E** ; conseiller, gestion de contrats : **L** ; chef et gérant : **L (leurs sites)** |
| Routes | `/administration/installations` (existante), `/administration/organisations` |
| Maquettes | [sites et lieux](../svg/03-sites-et-lieux-portable.svg) · [organisations](../svg/03-organisations-portable.svg) |

![Sites et lieux de stockage](../svg/03-sites-et-lieux-portable.svg)

## Sites et lieux de stockage (écran existant)

La maquette reprend l'écran livré par VF-01a : commandes « Nouveau site », « Régions », « Paramètres » ; tableau paginé
(site : code et nom ; type ; région, fuseau et capacité ; période d'activité ; état ; actions « Lieux » et « Fermer »). Les
modales existantes restent : nouveau site, régions, lieux de stockage d'un site, fermeture, paramètres (désignation des deux
catalogues).

**Écart connu, à reprendre par VF-01b** : le bouton de ligne affiche « Lieux de stockage de CAMP-LV » ; la maquette propose
le libellé visible « Lieux », avec le nom accessible complet, pour tenir dans la colonne à 1280 px.

![Organisations partenaires](../svg/03-organisations-portable.svg)

## Organisations partenaires et affectations (VF-01b)

- Onglets « Prestataires (n) » et « Fournisseurs (n) » ; « Nouvelle organisation ».
- Tableau : organisation (nom, identifiant d'entreprise), type, sites affectés, état.
- Carte « Affectations de … » : site, du, au (exclu), état ; « Affecter à un site », « Modifier », « Terminer ». Le
  chevauchement de deux prestataires sur un même site est refusé par un message qui nomme le conflit.
- Les utilisateurs d'une organisation partenaire y sont rattachés (VF-01b) ; leur portée en découle (VF-01c, ADR 0101).
- Onglet « Fournisseurs » : mêmes colonnes, plus les sites desservis et le contrat d'approvisionnement en vigueur (lien vers
  la fiche 05).

## États

Vide : « Aucun site n'est configuré pour votre organisation. » (existant) ; « Aucune organisation partenaire. » Erreur
d'affectation : bandeau `role="alert"` dans la modale. Site fermé : « Lieux » reste, « Fermer » disparaît.

## Accessibilité propre

Boutons de ligne nommés avec l'objet (« Fermer CAMP-LV », « Terminer l'affectation Camp Lac-Vert ») ; confirmation en
`<dialog>` pour toute fermeture ou fin d'affectation.

## Responsive

390 px : chaque ligne devient une carte (code, nom, état, puis les commandes pleine largeur). 768 px : colonnes « Type » et
« Période » regroupées sous le site.

## Annotations

1. (sites) Commandes de page au-dessus du tableau. (organisations) L'affectation donne la portée sur le site, pour la période.
