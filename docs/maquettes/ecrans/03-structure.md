# 03 — Structure : sites, lieux de stockage, organisations partenaires

| | |
|---|---|
| Exigences | EF-61 (paramètres de l'organisation), EF-52 (portée du prestataire) ; ENF-35 |
| Stories | VF-01a (**fait**), VF-01b (**fait** : organisations, affectations), VF-01c (**fait** : portée d'organisation), VF-01d (**fait** : modification d'un site) |
| Rôles | Administrateur : **E** ; conseiller, gestion de contrats : **L** ; chef et gérant : **L (leurs sites)** |
| Routes | `/administration/installations`, `/administration/partenaires` |
| Maquettes | [sites et lieux](../svg/03-sites-et-lieux-portable.svg) · [organisations](../svg/03-organisations-portable.svg) |

![Sites et lieux de stockage](../svg/03-sites-et-lieux-portable.svg)

## Sites et lieux de stockage (écran existant)

La maquette reprend l'écran livré par VF-01a : commandes « Nouveau site », « Régions », « Paramètres » ; tableau paginé
(site : code et nom ; type ; région, fuseau et capacité ; période d'activité ; état ; actions « Modifier », « Lieux » et
« Fermer »). Les modales existantes restent : nouveau site, régions, lieux de stockage d'un site, fermeture, paramètres
(désignation des deux catalogues).

« Modifier » (VF-01d, [fiche](../../stories/VF-01d.md#écran--maquette-03-structure)) ouvre une modale préremplie : nom,
région, fuseau horaire, capacité. Le code, le type et la période ne s'y modifient pas. Une modification concurrente est
signalée dans la modale en nommant l'auteur, avec « Recharger la version courante » (ADR 0040), comme pour les catalogues.
La fermeture termine, à sa date, les affectations encore ouvertes des prestataires du site ; elle est refusée avant une
affectation déjà prévue.

Le bouton de ligne affiche « Lieux », avec le nom accessible complet « Lieux de stockage de CAMP-LV » (repris par VF-01b),
pour tenir dans la colonne à 1280 px.

![Organisations partenaires](../svg/03-organisations-portable.svg)

## Organisations partenaires et affectations (VF-01b)

Écran livré par VF-01b ; les écarts à la première version de cette maquette sont justifiés dans
[la fiche de story](../../stories/VF-01b.md#écran--maquette-03-organisations).

- Bascule « Prestataires (n) » / « Fournisseurs (n) » (boutons `aria-pressed`) ; « Nouvelle organisation » propose la
  nature de la liste affichée.
- Tableau : organisation (code et nom, numéro externe), nature, sites desservis : « Affectations de … » pour un
  prestataire, « Ne dessert pas de site » pour un fournisseur.
- Carte « Affectations de … » du prestataire choisi : site, du, au (exclu, ou « Sans fin prévue »), état au jour
  (« À venir », « En cours », « Terminée ») ; « Affecter à un site » ; « Terminer » tant qu'aucune fin n'est fixée (la fin
  se fixe une fois).
- Deux affectations d'un même prestataire au même site ne se chevauchent pas : le refus nomme le conflit dans la modale.
- Les utilisateurs d'une organisation partenaire y sont rattachés depuis « Accès et rôles » (fiche 23) ; un utilisateur
  d'un prestataire ne voit que les sites où celui-ci est affecté au jour (VF-01c, ADR 0101).
- Plus tard (VF-03, VF-09) : contrat d'approvisionnement en vigueur d'un fournisseur (lien vers la fiche 05).

## États

Vide : « Aucun site n'est configuré pour votre organisation. » (existant) ; « Aucun prestataire n'est inscrit. » / « Aucun fournisseur n'est inscrit. » ; « Ce prestataire n'est affecté à aucun site. » Erreur
d'affectation : bandeau `role="alert"` dans la modale. Site fermé : « Lieux » reste, « Modifier » et « Fermer » disparaissent.

## Accessibilité propre

Boutons de ligne nommés avec l'objet (« Modifier CAMP-LV », « Fermer CAMP-LV », « Terminer l'affectation à CAF-CN — Cafétéria Centre-Nord du 2026-03-15 » ; après une fin, le focus revient au titre de la carte) ; confirmation en
`<dialog>` pour toute fermeture ou fin d'affectation.

## Responsive

390 px : chaque ligne devient une carte (code, nom, état, puis les commandes pleine largeur). 768 px : colonnes « Type » et
« Période » regroupées sous le site.

## Annotations

1. (sites) Commandes de page au-dessus du tableau. (organisations) L'affectation désigne le site desservi, pour la période ; la portée en découle (VF-01c).
