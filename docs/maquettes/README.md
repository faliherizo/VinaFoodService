# Maquettes de l'interface — VinaFoodService

Référence visuelle des écrans du client web (portable, tablette de cuisine, téléphone). Les maquettes découlent des
exigences fonctionnelles `EF-xx` du dossier d'analyse et de la matrice des opérations par rôle. Ce sont des **fils de fer de
moyenne fidélité** : elles fixent la structure, le contenu, les commandes, les états et le comportement ; la feuille de styles
(`frontend/src/app/demarrage/styles.css`) fixe le rendu final.

> **Exemples fictifs.** Sites, organisations, personnes, prix et quantités sont inventés.

## 1. Règle d'usage

1. **Toute story qui touche l'interface suit la maquette de son écran** (index au §4) : mêmes zones, mêmes commandes, même
   ordre de lecture, mêmes états.
2. **Un écart se justifie dans la fiche de la story** (section « Conception », ligne « Écart à la maquette ») et **met la
   maquette à jour dans le même changement** : fiche `.md` de l'écran et générateur (§7), puis SVG régénérés.
3. Une story qui crée un écran absent de l'index **ajoute d'abord sa maquette** : fiche, SVG, ligne d'index, lien de navigation
   (§3), puis ses lignes dans la matrice des opérations par rôle et son entrée dans `e2e/donnees/ecrans.json`.
4. Les libellés des maquettes sont des **libellés de référence fr-CA**. Dans le code, ils passent par les ressources i18n
   (`fr-CA.json`, `en-CA.json`), jamais en dur.
5. Les données d'exemple sont fictives. Les listes de valeurs montrées (types de repas, causes de pertes, types de plats…) sont
   des **données du tenant** ([ADR 0005](../adr/0005-configuration-dynamique-par-catalogues.md)) : le code ne les connaît pas.
6. Les **pastilles violettes numérotées** sont des annotations. Elles renvoient à la section « Annotations » de la fiche de
   l'écran et ne font pas partie de l'interface.

## 2. Système de design

### 2.1 Gabarits et grille

| Gabarit | Largeur de référence | Structure |
|---|---|---|
| **Portable** | 1280 px (et grand écran 1680 px) | Bandeau de 60 px **dans le flux** (jamais fixe). Barre latérale de 16 rem (256 px) dès 1024 px. Contenu : marge de 16 px, largeur utile 992 px à 1280 px, au plus 1400 px (`main`). Grilles en `repeat(auto-fit, minmax(min(100%, 12rem), 1fr))`. |
| **Tablette** | 768 px, portrait | Écrans de terrain (cuisine). Menu replié sous le bouton « Menu ». **Bandeau d'état de connexion** de 64 px sous le bandeau, toujours visible. Une colonne, marges de 24 px. Cibles de 56 px. |
| **Téléphone** | 390 px | Écrans du résident. Bandeau sur deux lignes (112 px) : compteur des avis, « Aide » et « Déconnexion » passent sous le titre. Une colonne, marges de 16 px. Modales plein écran. Commandes pleine largeur. |

À toutes les largeurs : **aucun défilement horizontal de la page** ni **aucune superposition**. Un tableau trop large défile
dans sa propre région focalisable (`.defilement-horizontal`, `tabindex="0"`, nom accessible). Seule la modale `<dialog>` et
son voile recouvrent la page, ce qui est leur rôle.

### 2.2 Typographie

| Usage | Rendu (CSS) | Fils de fer |
|---|---|---|
| Police | Police système : `system-ui, "Segoe UI", Roboto, Arial, sans-serif` (aucune police distante) | Idem |
| Corps de texte | 1 rem (16 px), interligne 1,5 | 14 à 15 px pour tenir le contenu ; **la feuille de styles fait foi** |
| Titre de page (`h1`) | `clamp(1.375rem, 3vw, 1.625rem)`, gras, couleur `titre` | 26 px |
| Titre de section (`h2`) | 1,0625 à 1,25 rem, gras | 17 à 20 px |
| Texte secondaire | 0,875 rem, couleur `secondaire` | 13 à 14 px |
| Valeur d'indicateur | 2 rem, gras | 26 à 30 px |
| Nombres | `font-variant-numeric: tabular-nums`, alignés à droite | Alignés à droite |

Une ligne de texte ne dépasse pas 80 caractères en lecture continue. Les nombres s'écrivent à la française
(`14,82 $`, `1 240`), selon la langue active (`Intl.NumberFormat`).

### 2.3 Couleurs et contrastes calculés

Jetons de `styles.css`, plus **six jetons d'état proposés** par les maquettes (`succes`, `attention`, `info`, `neutre` et leurs
fonds ; `fond_erreur`). La première story qui affiche un état les ajoute à la feuille de styles avec ces valeurs, dans les deux
thèmes, et les reporte dans [03-design-ux-accessibilite.md](../architecture/03-design-ux-accessibilite.md) §2. Le violet
`annotation` est réservé aux maquettes.

Ratios **calculés** par `python3 docs/maquettes/outils/contrastes.py` (luminance relative WCAG 2.x, ratio tronqué à deux
décimales ; le script échoue si un seuil est manqué). Seuils : **4,5:1** pour le texte, **3:1** pour une limite de composant ou
un contour de focus (1.4.11). Le client a un thème sombre (`prefers-color-scheme: dark`) : les deux thèmes sont vérifiés.

<!-- debut-contrastes : bloc produit par outils/contrastes.py, ne pas modifier à la main -->
| Paire (thème clair) | Avant-plan | Arrière-plan | Ratio | Seuil | Usage |
|---|---|---|---:|---:|---|
| `texte` / `fond` | `#1f2d3d` | `#ffffff` | 13,99:1 | 4,5 | texte courant sur une carte |
| `texte` / `page` | `#1f2d3d` | `#f4f6fa` | 12,93:1 | 4,5 | texte courant sur la page |
| `titre` / `page` | `#10243a` | `#f4f6fa` | 14,53:1 | 4,5 | titres sur la page |
| `secondaire` / `fond` | `#3d4f63` | `#ffffff` | 8,41:1 | 4,5 | texte secondaire sur une carte |
| `secondaire` / `page` | `#3d4f63` | `#f4f6fa` | 7,77:1 | 4,5 | texte secondaire (fil d'Ariane) sur la page |
| `primaire` / `fond` | `#1d5fa8` | `#ffffff` | 6,45:1 | 4,5 | liens et boutons secondaires sur une carte |
| `primaire` / `page` | `#1d5fa8` | `#f4f6fa` | 5,96:1 | 4,5 | liens sur la page |
| `sur_primaire` / `primaire` | `#ffffff` | `#1d5fa8` | 6,45:1 | 4,5 | libellé d'un bouton principal |
| `sur_entete` / `entete` | `#ffffff` | `#10243a` | 15,72:1 | 4,5 | bandeau et barre latérale |
| `sur_entete` / `actif` | `#ffffff` | `#24476e` | 9,53:1 | 4,5 | lien courant de la barre latérale |
| `accent_entete` / `entete` | `#8cc0f5` | `#10243a` | 8,21:1 | 3,0 | repère du lien courant (limite) |
| `erreur` / `fond` | `#a4262c` | `#ffffff` | 7,26:1 | 4,5 | message d'erreur sur une carte |
| `erreur` / `fond_erreur` | `#a4262c` | `#fbe9ea` | 6,20:1 | 4,5 | pastille ou bandeau d'erreur |
| `succes` / `fond_succes` | `#1b5e20` | `#e6f2e8` | 6,83:1 | 4,5 | pastille ou bandeau de succès (en ligne) |
| `attention` / `fond_attention` | `#6b4600` | `#fdf1d6` | 7,48:1 | 4,5 | pastille ou bandeau d'attention (hors ligne) |
| `info` / `fond_info` | `#1d5fa8` | `#e6eef8` | 5,51:1 | 4,5 | pastille ou bandeau d'information (synchronisation) |
| `neutre` / `fond_neutre` | `#3d4f63` | `#eef1f5` | 7,42:1 | 4,5 | pastille neutre (brouillon) |
| `texte` / `fond_attention` | `#1f2d3d` | `#fdf1d6` | 12,47:1 | 4,5 | texte courant dans le bandeau hors ligne |
| `bordure` / `fond` | `#6b7c89` | `#ffffff` | 4,31:1 | 3,0 | bordure de champ sur une carte (limite) |
| `bordure` / `page` | `#6b7c89` | `#f4f6fa` | 3,98:1 | 3,0 | bordure de champ sur la page (limite) |
| `primaire` / `fond` | `#1d5fa8` | `#ffffff` | 6,45:1 | 3,0 | contour de focus et bordure de bouton (limite) |
| `erreur` / `fond` | `#a4262c` | `#ffffff` | 7,26:1 | 3,0 | bordure d'un champ en erreur (limite) |
| `sur_annotation` / `annotation` | `#ffffff` | `#6a1b9a` | 9,39:1 | 4,5 | pastille d'annotation (maquette seulement) |

| Paire (thème sombre) | Avant-plan | Arrière-plan | Ratio | Seuil | Usage |
|---|---|---|---:|---:|---|
| `texte` / `fond` | `#e6edf3` | `#1b252e` | 13,15:1 | 4,5 | texte courant sur une carte |
| `texte` / `page` | `#e6edf3` | `#11181f` | 15,13:1 | 4,5 | texte courant sur la page |
| `titre` / `page` | `#e6edf3` | `#11181f` | 15,13:1 | 4,5 | titres sur la page |
| `secondaire` / `fond` | `#b8c4cf` | `#1b252e` | 8,76:1 | 4,5 | texte secondaire sur une carte |
| `secondaire` / `page` | `#b8c4cf` | `#11181f` | 10,07:1 | 4,5 | texte secondaire (fil d'Ariane) sur la page |
| `primaire` / `fond` | `#8cc0f5` | `#1b252e` | 8,12:1 | 4,5 | liens et boutons secondaires sur une carte |
| `primaire` / `page` | `#8cc0f5` | `#11181f` | 9,34:1 | 4,5 | liens sur la page |
| `sur_primaire` / `primaire` | `#11181f` | `#8cc0f5` | 9,34:1 | 4,5 | libellé d'un bouton principal |
| `sur_entete` / `entete` | `#e6edf3` | `#0b1a2a` | 14,86:1 | 4,5 | bandeau et barre latérale |
| `sur_entete` / `actif` | `#e6edf3` | `#1f3d5e` | 9,41:1 | 4,5 | lien courant de la barre latérale |
| `accent_entete` / `entete` | `#8cc0f5` | `#0b1a2a` | 9,17:1 | 3,0 | repère du lien courant (limite) |
| `erreur` / `fond` | `#ff9c9c` | `#1b252e` | 7,76:1 | 4,5 | message d'erreur sur une carte |
| `erreur` / `fond_erreur` | `#ff9c9c` | `#3d1f22` | 7,39:1 | 4,5 | pastille ou bandeau d'erreur |
| `succes` / `fond_succes` | `#9fdcae` | `#1d3326` | 8,57:1 | 4,5 | pastille ou bandeau de succès (en ligne) |
| `attention` / `fond_attention` | `#f5c46b` | `#3a2e14` | 8,21:1 | 4,5 | pastille ou bandeau d'attention (hors ligne) |
| `info` / `fond_info` | `#8cc0f5` | `#1a2c40` | 7,42:1 | 4,5 | pastille ou bandeau d'information (synchronisation) |
| `neutre` / `fond_neutre` | `#b8c4cf` | `#26323d` | 7,36:1 | 4,5 | pastille neutre (brouillon) |
| `texte` / `fond_attention` | `#e6edf3` | `#3a2e14` | 11,24:1 | 4,5 | texte courant dans le bandeau hors ligne |
| `bordure` / `fond` | `#8a99a6` | `#1b252e` | 5,32:1 | 3,0 | bordure de champ sur une carte (limite) |
| `bordure` / `page` | `#8a99a6` | `#11181f` | 6,12:1 | 3,0 | bordure de champ sur la page (limite) |
| `primaire` / `fond` | `#8cc0f5` | `#1b252e` | 8,12:1 | 3,0 | contour de focus et bordure de bouton (limite) |
| `erreur` / `fond` | `#ff9c9c` | `#1b252e` | 7,76:1 | 3,0 | bordure d'un champ en erreur (limite) |
| `sur_annotation` / `annotation` | `#11181f` | `#e1bee7` | 10,83:1 | 4,5 | pastille d'annotation (maquette seulement) |
<!-- fin-contrastes -->

Règles de couleur :
- **Jamais la couleur seule** (1.4.1) : un état s'écrit (« Hors ligne », « Plus cher », « Conflit ») ; la pastille ou la
  bordure le double. Les séries d'un graphique se distinguent par la forme (plein / contour) et portent leur valeur écrite.
- Les bordures de carte (`carte`) sont décoratives ; tout composant interactif porte une bordure `bordure`, `primaire` ou
  `erreur` (≥ 3:1).
- Sur le bandeau foncé, le contour de focus est de la couleur du texte du bandeau (le bleu primaire y manque 3:1).
- L'identité visuelle d'un tenant, si elle est permise, respecte les mêmes ratios, recalculés à l'enregistrement.

### 2.4 Espacements, formes

| Jeton | Valeur | Usage |
|---|---|---|
| `--espace` | 16 px | Marge du contenu, rembourrage des cartes, écart entre cartes |
| Écart entre commandes | **12 px** (jamais moins de 8 px) | Boutons voisins, boutons d'une cellule, case et libellé |
| Écart étiquette → champ | 8 px ; aide ou erreur 4 px sous le champ | Formulaires |
| Rayons | 10 px (carte), 8 px (modale), 6 px (bouton, champ), 12 px (pastille) | — |
| Lignes de tableau | 48 à 60 px portable, 56 à 64 px tablette | Une cellule qui contient un bouton fait au moins 52 px |

### 2.5 Cibles

- **44 px** au minimum pour tout lien, bouton, champ, onglet, case (la case de 24 px est dans une cible de 44 px, libellé
  compris) : jeton `--cible`.
- **56 px** sur les écrans de terrain de la tablette (gants, mains mouillées, appareil posé) : jeton proposé `--cible-terrain`,
  appliqué par une classe de gabarit `.terrain`. Boutons « − » et « + » de 56 × 56 px autour d'un champ numérique.
- Deux cibles voisines ne sont **jamais collées** : 8 px au moins, 12 px dans les maquettes.

### 2.6 Composants

| Composant | Règle | Élément natif |
|---|---|---|
| Bouton principal | Fond `primaire`, texte `sur_primaire` ; **un seul par zone** | `button` |
| Bouton secondaire | Fond `fond`, bordure et texte `primaire` | `button` |
| Bouton destructeur | Bordure et texte `erreur` ; ouvre toujours une confirmation | `button` |
| Lien | Souligné, couleur `primaire` ; mène à une page, ne déclenche pas d'action | `a` |
| Champ | Étiquette **au-dessus** (jamais en surimpression), « (obligatoire) » écrit, aide dessous ; erreur « Erreur : … » qui dit quoi corriger, reliée par `aria-describedby`, bordure `erreur` 2 px | `label` + `input`/`select`/`textarea` |
| Pastille d'état | Texte de l'état + fond teinté du genre (succès, attention, erreur, info, neutre) | `span` (ou `strong`) |
| Bandeau d'alerte | Fond teinté, bordure gauche 4 px, titre « Attention : … » ; `role="alert"` s'il naît d'une action | `section` |
| Carte | Fond `fond`, bordure décorative, titre `h2` | `section` |
| Onglets | Motif ARIA `tablist` : flèches gauche/droite, onglet choisi en gras et souligné de 3 px | `button role="tab"` |
| Tableau | `caption`, `th scope`, nombres à droite ; colonnes à largeur fixe ; défilement dans sa région si nécessaire | `table` |
| Pagination | **10 éléments par page**, « Précédente », « Page n de N », « Suivante » ; côté serveur pour une liste d'API | `nav` |
| Modale | `<dialog>` + `showModal()`, titre en `h2`, bouton « Fermer », focus piégé et rendu à l'élément d'origine ; plein écran sous 768 px | `dialog` |
| Graphique | Toujours accompagné de ses valeurs écrites **et** d'un lien « Afficher en tableau » | `figure` + `table` |
| Bandeau de synchronisation | Tablette seulement : état écrit + pictogramme, nombre de saisies en attente, date des données, action | `section aria-live="polite"` |

### 2.7 États (chaque écran les prévoit tous)

| État | Présentation | Vérification |
|---|---|---|
| Chargement | Zone marquée `aria-busy="true"`, texte « Chargement… » ; aucune mise en page qui saute | axe-core dans l'état |
| Vide | Phrase qui dit ce qui manque et, si le rôle le peut, la commande pour commencer (« Aucune commande. Préparer une commande ») | axe-core |
| Erreur | Bandeau `role="alert"` qui dit quoi faire (« Réessayer », « Corriger la ligne 88 ») ; le formulaire garde la saisie | axe-core |
| Refus (403) | « Vous n'avez pas la permission de … » ; aucune commande inaccessible n'est affichée : elle est **absente**, pas désactivée | E2E par rôle |
| Hors portée (404) | Un site, une commande ou un article hors de la portée d'organisation est **introuvable** (ADR 0101), comme un autre tenant | E2E par population |
| Conflit de version | `AlerteConflitVersion` existante : rechargement proposé, saisie conservée (ADR 0040) | Test de page |
| Hors ligne, synchronisation, conflit de synchronisation | Tablette : bandeau d'état (§2.6), file de synchronisation (fiche 16) | E2E hors ligne |

### 2.8 Accessibilité transversale (WCAG 2.2 AA, SGQRI 008 3.0)

- Lien d'évitement « Aller au contenu », repères `header`, `nav`, `main` ; un seul `h1` par page ; fil d'Ariane en `nav`
  `ol` ; titre du document = titre de la page.
- Ordre de tabulation = ordre de lecture des maquettes (haut-gauche vers bas-droite, puis la colonne de droite) ; focus
  toujours visible (contour 3 px), jamais piégé hors des modales ; aucun raccourci à une seule touche.
- Toute action par glissement a une alternative par boutons (2.5.7). Aucun contenu n'apparaît au seul survol.
- Messages d'état (« Perte enregistrée », « 3 saisies en attente ») annoncés par une région `aria-live="polite"`.
- Les dates sont saisissables au clavier (`input type="date"`) ; la durée de session n'efface pas une saisie en cours.
- Les écrans sont vérifiés par axe-core **dans chaque état** et aux 4 largeurs (`e2e/tests/ecrans.spec.ts`).

### 2.9 Comportement responsive commun

| Largeur | Comportement |
|---|---|
| **390 px** | Menu replié ; une colonne ; indicateurs empilés ; formulaires d'une colonne ; commandes de page pleine largeur sous le titre ; tableaux : colonnes secondaires masquées au profit d'une ligne en deux niveaux, ou défilement dans leur région ; modales plein écran. |
| **768 px** | Menu replié ; indicateurs en deux colonnes ; formulaires en deux colonnes ; cartes côte à côte passées l'une sous l'autre ; écrans de terrain dans leur gabarit tablette. |
| **1280 px** | Gabarit de référence des maquettes portables : barre latérale ouverte, grilles à 2, 3 ou 4 colonnes. |
| **1680 px** | Même structure, `main` plafonné à 1400 px ; les indicateurs passent à 5 ou 6 colonnes s'il y en a ; aucune ligne de texte ne s'étire au-delà de 80 caractères. |

## 3. Carte de navigation

La barre latérale regroupe les liens par **contexte métier**. Un rôle ne voit que les liens de ses permissions (matrice des
opérations par rôle) ; la portée d'organisation filtre ensuite les données. Les groupes se replient ; la maquette montre le
groupe courant déplié. Le sélecteur « Site » du bandeau fixe le site de travail parmi ceux de la portée (il est absent pour
les rôles sans site : fournisseur, résident, administrateur).

| Groupe → lien | Route proposée | Cons. | Contrats | Chef | Gérant | Fourn. | Résident | Admin |
|---|---|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| **Vue d'ensemble** → Tableau de bord | `/` (existante) | ✓ | ✓ | ✓ terrain | ✓ | — | — | ✓ |
| → Alertes | `/alertes` | ✓ | — | ✓ | — | — | — | — |
| **Site au quotidien** → Ma journée | `/site/journee` | — | — | ✓ | — | — | — | — |
| → Inventaire | `/site/inventaire` | ✓ | ✓ | ✓ | ✓ | — | — | — |
| → Prises d'inventaire | `/site/prises-inventaire` | — | — | ✓ | — | — | — | — |
| → Registres (congélation, surplus, pertes) | `/site/registres` | ✓ | ✓ | ✓ | ✓ | — | — | — |
| → Transferts intersites | `/site/transferts` | ✓ | ✓ | ✓ | ✓ | — | — | — |
| → Demandes de traiteur | `/site/traiteur` | ✓ | — | ✓ | ✓ | — | — | — |
| → Synchronisation | `/site/synchronisation` | — | — | ✓ | — | — | — | — |
| **Planification** → Bottin de recettes | `/planification/recettes` | ✓ | ✓ | ✓ | ✓ | — | — | ✓ |
| → Coût de revient | `/planification/couts` | ✓ | ✓ | ✓ | ✓ | — | — | — |
| → Cycles et menus | `/planification/cycles` | ✓ | ✓ | ✓ | ✓ | — | — | — |
| → Règles de composition | `/planification/regles` | ✓ | ✓ | — | — | — | — | ✓ |
| → Recommandations | `/planification/recommandations` | ✓ | — | — | — | — | — | — |
| → Contingents et présences | `/planification/contingents` | ✓ | ✓ | ✓ | ✓ | — | — | — |
| → Prévisions | `/planification/previsions` | ✓ | ✓ | ✓ | ✓ | — | — | — |
| **Approvisionnement** → Catalogue des denrées | `/approvisionnement/catalogue` | ✓ | ✓ | ✓ | ✓ | — | — | ✓ |
| → Prix et contrats | `/approvisionnement/prix` | ✓ | ✓ | ✓ | — | — | — | ✓ |
| → Commandes | `/approvisionnement/commandes` | ✓ | ✓ | ✓ | ✓ | — | — | — |
| → Réceptions | `/approvisionnement/receptions` | ✓ | ✓ | ✓ | ✓ | — | — | — |
| **Finances** → Prix facturés | `/finances/prix-factures` | ✓ | ✓ | — | — | — | — | — |
| → Budgets | `/finances/budgets` | ✓ | ✓ | — | ✓ | — | — | — |
| → Rapports | `/finances/rapports` | ✓ | ✓ | — | ✓ | — | — | — |
| **Structure** → Sites et lieux de stockage | `/administration/installations` (existante) | ✓ | ✓ | ✓ | ✓ | — | — | ✓ |
| → Organisations partenaires | `/administration/organisations` | ✓ | ✓ | — | — | — | — | ✓ |
| **Espace fournisseur** → Mes commandes, Mes articles, Mes listes de prix, Mes crédits et charges | `/fournisseur/…` | — | — | — | — | ✓ | — | — |
| **Espace résident** → Menu du jour, Mes demandes de traiteur | `/resident/…` | — | — | — | — | — | ✓ | — |
| **Administration** → Référentiels | `/administration/catalogues` (existante) | — | — | — | — | — | — | ✓ |
| → Paramètres | `/administration/parametres` | — | — | — | — | — | — | ✓ |
| → Rôles et accès | `/administration/acces` (existante) | — | — | — | — | — | — | ✓ |
| → Connecteurs et reprise | `/administration/connecteurs` | — | — | — | — | — | — | ✓ |
| → Journaux et anomalies | `/administration/journal` (existante) | — | — | — | — | — | — | ✓ |
| **Mon compte** → Profil et langue, second facteur | `/compte/…` (existante) | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |

- **Page d'accueil par rôle** : tableau de bord (conseiller, gestion de contrats, gérant, administrateur) ; « Ma journée »
  (chef cuisinier) ; « Mes commandes » (fournisseur) ; « Menu du jour » (résident).
- **Ordre des groupes par rôle** : le groupe principal du rôle vient en premier (« Site au quotidien » pour le chef,
  « Espace fournisseur » pour le fournisseur). Ordre retenu dans `outils/composants.py` (`NAVIGATION`).
- Les écrans du socle (notifications, rétention, archives, portabilité, preuves, sécurité, annuaire, formulaires, aides) restent
  dans « Administration », inchangés ; la console de la plateforme reste réservée à l'opérateur de la plateforme.
- Les rôles sont des **rôles par défaut** du gabarit de tenant : un tenant qui les renomme ou les combine change la navigation
  par les permissions, pas par le code.

## 4. Index des écrans

| # | Écran | Gabarits | Exigences servies | Stories | Fiche | Maquettes |
|---|---|---|---|---|---|---|
| 01 | Tableau de bord et alertes | Portable (clair, sombre) | EF-60, EF-47, EF-53 | VF-25, VF-14 | [01](ecrans/01-tableau-de-bord.md) | [clair](svg/01-tableau-de-bord-portable.svg) · [sombre](svg/01-tableau-de-bord-portable-sombre.svg) |
| 02 | Ma journée (chef) | **Tablette** | EF-25, EF-38, EF-45, EF-47, EF-55, EF-64 | VF-13, VF-15, VF-18 | [02](ecrans/02-journee-du-site.md) | [tablette](svg/02-journee-du-site-tablette.svg) |
| 03 | Sites, lieux de stockage, organisations partenaires et affectations | Portable | EF-61, EF-52 | VF-01a (fait), VF-01b, VF-01c | [03](ecrans/03-structure.md) | [sites](svg/03-sites-et-lieux-portable.svg) · [organisations](svg/03-organisations-portable.svg) |
| 04 | Catalogue des denrées et fiche denrée | Portable | EF-29, EF-30 | VF-02 | [04](ecrans/04-catalogue-denrees.md) | [liste](svg/04-catalogue-portable.svg) · [fiche](svg/04-fiche-denree-portable.svg) |
| 05 | Prix fournisseurs et contrats d'approvisionnement | Portable | EF-09, EF-10, EF-43 (prix convenus) | VF-03, VF-28 | [05](ecrans/05-prix-et-contrats.md) | [portable](svg/05-prix-et-contrats-portable.svg) |
| 06 | Bottin de recettes, fiche recette, recette en cuisine | Portable, **tablette** | EF-01 à EF-07, EF-08 | VF-04, VF-05, VF-06 | [06](ecrans/06-recettes.md) | [bottin](svg/06-bottin-recettes-portable.svg) · [fiche](svg/06-fiche-recette-portable.svg) · [cuisine](svg/06-recette-en-cuisine-tablette.svg) |
| 07 | Coût de revient | Portable | EF-08, EF-10, EF-12 | VF-06 | [07](ecrans/07-cout-de-revient.md) | [portable](svg/07-cout-de-revient-portable.svg) |
| 08 | Contingents, cédules et présences | Portable | EF-17, EF-19, EF-55 | VF-07, VF-16 | [08](ecrans/08-contingents-presences.md) | [portable](svg/08-contingents-presences-portable.svg) |
| 09 | Cycle de menus et règles de composition | Portable | EF-11, EF-17 à EF-22, EF-27, EF-12 | VF-07, VF-08 | [09](ecrans/09-cycles-et-menus.md) | [cycle](svg/09-cycle-de-menus-portable.svg) · [règles](svg/09-regles-de-composition-portable.svg) |
| 10 | Recommandations de menus et simulation | Portable | EF-23, EF-24, EF-26, EF-28, EF-48, EF-49, EF-64 | VF-17, VF-19, VF-20 | [10](ecrans/10-recommandations-simulation.md) | [portable](svg/10-recommandations-simulation-portable.svg) |
| 11 | Prévisions et quantités recommandées | Portable + modale | EF-25, EF-55, EF-64, EF-27 | VF-16, VF-18 | [11](ecrans/11-previsions.md) | [liste](svg/11-previsions-portable.svg) · [facteurs](svg/11-previsions-facteurs-modale.svg) |
| 12 | Commandes | Portable, **tablette** | EF-36, EF-37, EF-38 | VF-09, VF-15 | [12](ecrans/12-commandes.md) | [préparation](svg/12-commande-preparation-portable.svg) · [saisie](svg/12-commande-saisie-tablette.svg) |
| 13 | Réception, retours, attestation | **Tablette** | EF-39 à EF-42, EF-38 | VF-10, VF-15 | [13](ecrans/13-receptions.md) | [tablette](svg/13-reception-tablette.svg) |
| 14 | Inventaire et prises d'inventaire | Portable, **tablette** | EF-31 à EF-35, EF-47, EF-63 | VF-11, VF-12, VF-14, VF-15 | [14](ecrans/14-inventaire.md) | [inventaire](svg/14-inventaire-portable.svg) · [prise](svg/14-prise-inventaire-tablette.svg) |
| 15 | Registres : congélation, surplus, pertes | **Tablette** | EF-44, EF-45, EF-46, EF-48, EF-50 | VF-12, VF-13, VF-15 | [15](ecrans/15-registres.md) | [congélation](svg/15-registre-congelation-tablette.svg) · [surplus](svg/15-registre-surplus-tablette.svg) · [pertes](svg/15-registre-pertes-tablette.svg) |
| 16 | Synchronisation et conflits | **Tablette** | EF-38, EF-58 (ENF-15) | VF-15 | [16](ecrans/16-synchronisation.md) | [tablette](svg/16-synchronisation-tablette.svg) |
| 17 | Contrôle des prix facturés, crédits et charges | Portable | EF-43, EF-51 | VF-21 | [17](ecrans/17-controle-prix-factures.md) | [portable](svg/17-controle-prix-factures-portable.svg) |
| 18 | Budgets et information financière | Portable | EF-51, EF-52, EF-53, EF-56 | VF-22, VF-27 | [18](ecrans/18-budgets-finances.md) | [portable](svg/18-budgets-finances-portable.svg) |
| 19 | Transactions intersites | Portable | EF-54 | VF-23 | [19](ecrans/19-transferts-intersites.md) | [portable](svg/19-transferts-intersites-portable.svg) |
| 20 | Espace résident (menu du jour, traiteur) et examen des demandes | **Téléphone**, portable | EF-57, EF-58 | VF-30, VF-08 (lecture) | [20](ecrans/20-espace-resident-traiteur.md) | [menu](svg/20-menu-du-jour-telephone.svg) · [demande](svg/20-traiteur-demande-telephone.svg) · [mes demandes](svg/20-traiteur-mes-demandes-telephone.svg) · [examen](svg/20-traiteur-examen-portable.svg) |
| 21 | Rapports de coûts | Portable | EF-13 à EF-16, EF-53 | VF-24 | [21](ecrans/21-rapports.md) | [portable](svg/21-rapports-portable.svg) |
| 22 | Espace fournisseur | Portable | EF-09, EF-37, EF-41, EF-43 | VF-03, VF-09, VF-21, VF-28 | [22](ecrans/22-espace-fournisseur.md) | [portable](svg/22-espace-fournisseur-portable.svg) |
| 23 | Administration : référentiels, paramètres, rôles, connecteurs et reprise | Portable | EF-61, EF-47, EF-59, EF-56, EF-64 | VF-00b (fait), VF-14, VF-26, VF-29 | [23](ecrans/23-administration.md) | [référentiels](svg/23-referentiels-portable.svg) · [paramètres](svg/23-parametres-portable.svg) · [reprise](svg/23-connecteurs-reprise-portable.svg) |
| 24 | Journaux et anomalies | Portable | EF-62, EF-63 | VF-31 | [24](ecrans/24-journaux-anomalies.md) | [portable](svg/24-journaux-anomalies-portable.svg) |

**Couverture des EF** : les 64 exigences fonctionnelles sont rattachées à un écran, sauf celles du §6.

## 5. Tablette et téléphone : écrans retenus et pourquoi

- **Tablette (768 px, hors ligne d'abord)** : les écrans où le chef saisit **en cuisine, au quai ou dans la chambre froide**,
  là où le réseau manque (EF-38, ENF-15, ADR 0102) : « Ma journée » (production), recette en cuisine, saisie de commande,
  réception, prise d'inventaire, registres de congélation, de surplus et de pertes, file de synchronisation. Ils ne paginent
  pas côté serveur : ils lisent les **données du site téléchargées**. Chaque saisie devient une commande locale idempotente ;
  le bandeau d'état dit en permanence si l'appareil est en ligne, combien de saisies attendent et de quand datent les données.
- **Les écrans de gestion** (prix, rapports, budgets, règles, administration) restent **en ligne** et responsives ; sur une
  tablette, ils s'affichent dans leur gabarit à 768 px, sans fonction hors ligne.
- **Téléphone (390 px)** : l'**espace résident**, parce que le résident consulte le menu et demande un service de traiteur
  depuis son appareil personnel (EF-57, EF-58 ; la matrice lui ouvre le menu du jour). Tous les autres écrans restent
  utilisables à 390 px (exigence permanente), sans maquette dédiée.
- **iOS et Android** (EF-58) : une seule PWA installable ; aucune maquette « native ». L'enveloppe hybride reste en réserve
  (question au client Q-13, ADR 0102).

## 6. Exigences non couvertes par une maquette, points ouverts

| Sujet | Raison | Suite |
|---|---|---|
| EF-56 Intégration facturation et relation prestataire | Échange de système à système (connecteur financier) ; seul son état paraît (fiche 23, onglet « Connecteurs ») | VF-27 |
| EF-59 Reprise des données | Maquette du lot de reprise (fiche 23) ; l'assistant de correspondance des colonnes est à concevoir avec VF-29 | VF-29 |
| EF-62 Traçabilité | Pas d'écran propre : historique de chaque objet (« Historique ») et journaux (fiche 24) | VF-31 |
| EF-02 Gabarits de recettes | Composante substituable montrée dans la fiche recette ; l'éditeur de gabarit n'a pas de maquette dédiée | VF-05 : maquette à ajouter |
| EF-16 Attribution des variations | Tableau d'attribution (fiche 21) ; la méthode de décomposition reste à fixer | VF-24 |
| Rôles et accès | Écran existant du socle (`/administration/acces`) ; la matrice des permissions alimentaires s'y ajoute sans nouvelle maquette | VF-26 |
| Licences et utilisation | Écran `/administration/licences` décrit dans la fiche 23 (dernier relevé, historique paginé) ; pas de SVG dédié | VF-32 (fait) |
| Menu du jour du résident | La matrice ouvre la lecture du menu du jour au résident, mais **aucune story** ne la porte | Ajouter une ligne au carnet (ou l'intégrer à VF-30) |
| Alertes (`/alertes`) | Liste paginée des alertes, même colonnes que la carte du tableau de bord ; pas de maquette dédiée | VF-14 |
| Popularité (EF-23) | Montrée dans la fiche 10 ; un écran d'analyse dédié n'est pas prévu | VF-17 |
| Libellés en-CA | Les maquettes ne montrent que fr-CA ; la parité est vérifiée par le client | Chaque story |
| Identité visuelle du tenant | Non maquettée ; mêmes ratios exigés | Hors lot A |
| Saisie vocale, lecteur de codes-barres en réception | Non exigés par l'appel ; à évaluer avec les chefs | Question au client |

## 7. Outils

| Commande | Effet |
|---|---|
| `python3 docs/maquettes/outils/generer_maquettes.py` | Régénère les 40 SVG de `svg/`. Échoue si un SVG est mal formé, si un texte borné déborde de son conteneur (estimation prudente), si un bouton sort de sa cellule ou si un élément sort de la toile. |
| `python3 docs/maquettes/outils/generer_maquettes.py --verifier` | N'écrit rien ; échoue si un SVG du dépôt diffère du générateur (modification à la main). |
| `python3 docs/maquettes/outils/contrastes.py [--ecrire]` | Calcule les ratios du §2.3 et échoue si l'un manque son seuil ; `--ecrire` met à jour le bloc du §2.3. |

Les SVG sont **autonomes** : aucune image externe, aucune police distante, styles internes, `<title>` et `<desc>` pour les
technologies d'assistance. Les écrans se décrivent dans `outils/ecrans_planification.py`, `ecrans_terrain.py` et
`ecrans_gestion.py`, avec les composants de `outils/composants.py` et la palette de `outils/palette.py`. Pour modifier une
maquette : modifier le générateur, régénérer, vérifier, mettre à jour la fiche `.md`.
