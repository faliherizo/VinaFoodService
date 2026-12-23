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

## Écarts de la livraison VF-25

La livraison VF-25 sert les profils et les indicateurs (EF-60, [ADR 0141](../../adr/0141-tableaux-de-bord-par-profil-indicateurs-strategies-composition-du-tenant.md)).
Écarts justifiés à la maquette :

| Maquette | Livraison | Motif |
|---|---|---|
| Profils permis « au rôle » ; le chef n'a que « Terrain » | Profils offerts par les **permissions** : terrain dès qu'un indicateur est lisible sur un site ; gestionnaire et direction avec `pilotage.lire` et `cout.lire` sur un site ; organisation avec ces lectures sur tout le tenant | Les rôles sont des données du tenant (ADR 0005) ; un chef qui lit les rapports de son site voit aussi sa semaine et son mois. |
| Profil terrain = « Ma journée » en lecture | Indicateurs du jour pour un site choisi (présences, commandes, inventaire, cycles) | « Ma journée » relève de VF-18. |
| Quatre indicateurs fixes, composition par profil | **Huit** indicateurs retenus et ordonnés par le tenant (écran « Tableau de bord de l'organisation »), une composition pour tous les profils | Composition par profil reportée (point ouvert de VF-25). |
| Coût moyen par repas, contre le budget | Coût moyen **par portion servie** (rapport VF-24), comparé au mois précédent pour la direction et l'organisation | Les présences ne sont pas des repas servis ; le budget relève de `finance` (VF-23). |
| Présences : écart moyen sur 7 jours ; pertes : % des achats ; commandes en retard | Présences prévues du jour ; valeur des pertes de la période ; commandes à valider et commandes envoyées à livrer | Les sources publiées ne rendent pas encore ces ratios (prévision réalisée, achats facturés, échéance de validation). |
| Carte « Alertes » et liste `/alertes` | Absentes | Les alertes relèvent de VF-14 (livrées depuis, écarts ci-dessous). |
| « Sites aujourd'hui » : prestataire, production, réceptions, tablette | Tableau « Par site » : valeur de chaque indicateur ventilé, site par site ; le graphique du coût par portion le précède | Réceptions et tablette relèvent de VF-10 et de la synchronisation ; non publiées. |
| Sélecteur de site du bandeau | Champ « Site » dans la page (terrain et gestionnaire), absent pour l'organisation | Le bandeau n'a pas de sélecteur de site ; le choix vit dans l'adresse (`?profil=…&site=…`). |
| Chaque carte charge indépendamment | Un seul appel ; une source en échec rend sa carte « Indisponible », motif annoncé (`role="status"`) | Même effet pour la personne (une panne n'éteint pas le tableau), un appel au lieu de huit. |
| — | Chaque carte publie sa période, le nombre de sites comptés, « au moins » pour une valeur partielle, et sous « Définition » ce qu'elle mesure et ses facteurs | Recommandations et indicateurs explicables (ADR 0104). |

À 390 px, le tableau « Par site » s'empile en cartes (une par site, indicateurs nommés) ; aucune page ne défile latéralement.

## Écarts de la livraison VF-14

La livraison VF-14 sert les alertes (EF-47, [ADR 0149](../../adr/0149-alertes-metier-calculees-a-la-lecture-registre-de-sources.md),
[ADR 0150](../../adr/0150-accuses-d-alerte-en-ajout-seul.md)). Écarts justifiés à la maquette :

| Maquette | Livraison | Motif |
|---|---|---|
| Carte « Alertes » : les quatre plus **récentes** | Les quatre plus **graves** (critique, avertissement, information), puis par échéance | Les alertes sont calculées à la lecture : elles n'ont pas de date de création, et la gravité dit ce qui presse. |
| Genres « Critique », « Date limite », « Surplus », « Écart » | Cinq types (utiliser en priorité, date limite, surplus, inventaire critique, écart) **et** une gravité écrite (« Critique », « Avertissement », « Information ») | « Critique » est une gravité, pas un type ; les deux se lisent sans dépendre de la couleur. |
| Lien « Voir » vers inventaire, registre, facture | « Voir » vers l'inventaire du site, le registre de congélation, des surplus ou des pertes | Aucune alerte de facture : l'écart de prix facturé relève de VF-21. |
| Liste `/alertes` : genre, objet, site, date, état « nouvelle / vue / traitée » | Même tableau, plus la gravité et les facteurs (lot, échéance, seuil appliqué, quantité) ; filtres site, type, gravité, état ; « Marquer vue » et « Traiter » (modale `<dialog>`, motif exigé) | Recommandations explicables (ADR 0104) ; un traitement se motive (ADR 0150). |
| — | Les quantités des facteurs portent le code de l'unité (« KG ») | Libellé de l'unité non publié par le port des unités (point ouvert de VF-14). |
| — | Une source en panne est annoncée (`role="status"`) ; les autres alertes restent affichées | Même règle que les indicateurs (ADR 0141). |

## Écarts de la livraison VF-52

La livraison VF-52 sert la composition par profil et le budget (EF-60, EF-51,
[ADR 0180](../../adr/0180-profils-de-composition-du-tableau-de-bord-et-indicateur-budget.md)). Écarts justifiés à la maquette :

| Maquette | Livraison | Motif |
|---|---|---|
| Composition des indicateurs par profil | Les **profils de composition**, données du tenant rattachées à ses rôles, composent le tableau ; la ligne « Composition du profil « … » » le nomme sous l'explication. Les onglets restent les horizons | Un horizon n'est pas un profil de personne : le chef qui ouvre l'onglet « direction » garde la composition de son rôle (ADR 0180). |
| Coût moyen par repas, contre le budget | Carte **« Budget consommé »** : réalisé ÷ budget au prorata du jour, en pour cent ; ses facteurs (budget annuel, au jour, réalisé, engagé, disponible) sont écrits dans la devise de tenue | Le budget se lit sur la consommation budgétaire publiée de `finance`. Le coût par repas reste le coût par portion servie (VF-25). |
| — | Sans `finance.budget.lire`, la carte est annoncée « Indisponible » avec le motif « Vous n'avez pas la permission de lire cet indicateur », sans valeur | La carte retenue par un profil ne disparaît pas sans explication ; aucune donnée budgétaire n'est montrée. |

## Écarts de la livraison VF-56

La livraison VF-56 ajoute au bandeau de chaque écran le compteur des avis d'alertes non lus (EF-47,
[ADR 0184](../../adr/0184-conservation-et-compteur-des-avis-d-alertes.md)). Le générateur des maquettes le montre sur le
bandeau portable ; depuis VF-84, aussi sur les bandeaux tablette (« 2 avis non lus », « Aide », « Déconnexion » à droite du titre)
et téléphone (même rangée, passée sous le titre : bandeau de 112 px sur deux lignes). Le nombre est poussé par le serveur
(VF-77, [ADR 0194](../../adr/0194-compteur-des-avis-pousse-par-flux-sse-et-diffusion-postgresql.md)) : rien ne change à l'écran.

| Maquette | Livraison | Motif |
|---|---|---|
| Bandeau : site, personne, « Aide », « Déconnexion » | Lien bordé **« n avis non lus »** avant « Aide », vers la section « Mes avis » de la liste des alertes (le focus s'y place) ; région `aria-live` polie ; « Aucun avis non lu » à zéro ; rien en cas d'échec de lecture. Absent de la console de la plateforme | Le client veut voir ses avis sans ouvrir la liste (Q-56). Le bandeau passe à la ligne sur un écran étroit (tablette, téléphone) plutôt que de recouvrir le titre. |

## Écarts de la livraison VF-59

La livraison VF-59 ajoute l'avis par courriel consenti (EF-47, ENF-05,
[ADR 0186](../../adr/0186-avis-d-alertes-par-courriel-nominatif-consenti-et-regroupe.md)). La liste des alertes n'a pas de maquette dédiée : la section suit le modèle de « Mes avis ».

| Maquette | Livraison | Motif |
|---|---|---|
| Liste `/alertes` : tableau des alertes, « Mes avis » (VF-50) | Section **« Avis par courriel »** sous « Mes avis » : adresse du compte, finalité, case de consentement décochée par défaut (liée à la finalité), langue du courriel, « Recevoir mes avis par courriel » ; une fois consenti, date du consentement, plafond du tenant et « Retirer mon consentement » ; compte sans adresse : explication seule ; résultat annoncé dans une région polie | Loi 25 : finalité lisible avant le choix, consentement manifeste, retrait aussi simple que l'acceptation (Q-55). Une colonne sur téléphone, cibles de 44 px. |
