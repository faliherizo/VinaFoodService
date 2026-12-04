# 01 — Tableau de bord et alertes

| | |
|---|---|
| Exigences | EF-60 (tableaux de bord par profil), EF-47 (alertes), EF-53 (information par site et consolidée) |
| Stories | VF-25 (tableaux de bord), VF-14 (alertes) |
| Rôles | Conseiller, gestion de contrats, gérant (ses sites), chef (profil terrain), administrateur : **L** |
| Route | `/` (existante) ; liste complète des alertes : `/alertes` |
| Maquettes | [portable, clair](../svg/01-tableau-de-bord-portable.svg) · [portable, sombre](../svg/01-tableau-de-bord-portable-sombre.svg) |

![Tableau de bord, profil gestionnaire](../svg/01-tableau-de-bord-portable.svg)

## Objet

Donner en un coup d'œil l'état de la semaine et du jour pour les sites de la portée : coût par repas, présences, pertes,
commandes à valider, alertes métier, état de chaque site et de sa tablette.

## Contenu

1. **Onglets de profil** (EF-60) : Terrain, Gestionnaire, Direction, Organisation. Seuls les profils permis au rôle
   apparaissent ; le chef n'a que « Terrain », qui reprend « Ma journée » en lecture.
2. **Quatre indicateurs** : coût moyen par repas (contre le budget), présences prévues du jour (écart moyen sur 7 jours),
   pertes de la semaine (en % des achats), commandes à valider (en retard signalées). La composition des indicateurs par profil
   est un paramètre du tenant (écran du socle « Tableau de bord du tenant »).
3. **Alertes** : les quatre plus récentes, chacune avec son genre écrit (« Critique », « Date limite », « Surplus », « Écart »),
   sa phrase et le lien « Voir » qui mène à l'objet (inventaire, registre, facture) ; lien « Toutes les alertes (n) ».
4. **Coût par repas, par site** : barres horizontales doublées de la valeur écrite ; lien « Afficher les données du graphique
   en tableau ».
5. **Sites aujourd'hui** : site et prestataire, présences prévues, production, réceptions du jour, état de la tablette (hors
   ligne et saisies en attente, synchronisée à telle heure, conflit).

## Actions

« Voir » (alerte), « Toutes les alertes », « Afficher en tableau », choix du profil, sélecteur de site du bandeau. Aucune
écriture.

**Liste des alertes** (`/alertes`, sans maquette dédiée) : tableau paginé (genre, objet, site, date, état « nouvelle / vue /
traitée »), filtres par genre et par site, mêmes libellés que la carte.

## États

- Chargement : chaque carte charge indépendamment (`aria-busy`) ; une carte en erreur n'empêche pas les autres.
- Vide : « Aucune alerte » ; « Aucun site dans votre portée » (avec le contact de l'administratrice).
- Refus : un indicateur non permis n'est pas affiché (jamais un chiffre à zéro).

## Accessibilité propre

- Les onglets suivent le motif `tablist` ; les indicateurs sont une liste (`ul.indicateurs`).
- Une alerte se lit d'une traite : « Critique : Farine tout usage, stock critique, Lac-Vert. Voir. » ; le lien « Voir » porte
  un nom complet masqué visuellement (« Voir l'alerte Farine tout usage »).
- Le graphique est une `figure` avec `figcaption` ; le tableau de données équivalent est atteignable.

## Responsive

390 px : indicateurs empilés, cartes l'une sous l'autre, tableau des sites en deux niveaux (site et prestataire, puis les
états). 768 px : indicateurs 2 × 2. 1680 px : indicateurs sur une ligne, cartes à 3 colonnes si le profil en a trois.

## Annotations

1. Profils limités aux permissions du rôle (EF-60).
2. Les seuils des alertes sont des paramètres du tenant (fiche 23) ; chaque alerte mène à son objet.
3. Graphique jamais seul : valeur écrite et tableau équivalent.

Thème sombre : même structure, jetons sombres (README §2.3) ; voir la maquette sombre.
