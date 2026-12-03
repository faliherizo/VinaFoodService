# Design, UX et accessibilité

> **WCAG 2.2 niveau AA et SGQRI 008 3.0** sur tout écran (norme de l'équipe, et exigences non fonctionnelles du
> [dossier d'analyse](../SQCN-SRI-2026-5126-01_Dossier_Analyse/02_exigences/02_exigences_non_fonctionnelles.md)). Les écrans
> d'antibiogouvernance suivent les opérations par rôle de la
> [matrice des opérations](../SQCN-SRI-2026-5126-01_Dossier_Analyse/02_exigences/06_matrice_operations_par_role.md).

## 1. Règles

| Règle | Vérification |
|---|---|
| 0 violation axe-core par écran × état × thème | Tests de composants (`src/test/accessibilite.ts`) et E2E (`e2e/tests/ecrans.spec.ts`) |
| Éléments natifs (`button`, `table`, `dialog`, `label`) plutôt que des `div` interactives | ESLint `jsx-a11y` strict |
| Ajout, modification, confirmation en modale native `<dialog>` + `showModal()` | Revue ; composant `ModaleDialogue` |
| 4 largeurs (390, 768, 1280, 1680 px) sans défilement horizontal ni superposition ; aucun élément `position: fixed/sticky` recouvrant | E2E (projets Playwright par largeur) |
| Cibles interactives ≥ 44 px (population utilisatrice élargie, postes et tablettes) | E2E (`verifierConformite`) |
| Contraste ≥ 4,5:1 (texte) et 3:1 (limites de composants), **calculé**, thèmes clair et sombre | Table des jetons ci-dessous, calculs consignés |
| Aucun libellé en dur ; fr-CA et en-CA livrés ensemble | ESLint `i18next/no-literal-string`, parité des ressources |
| Messages d'erreur qui disent quoi corriger, annoncés (`role="alert"`) | Tests de pages |

## 2. Jetons de design (`frontend/src/app/demarrage/styles.css`)

Aucune couleur n'est utilisée hors de cette table. Palette **alignée sur les maquettes** (`07_maquettes_UI/svg` : bandeau
foncé, page gris-bleu, cartes blanches, bleu primaire) le 12 novembre 2026 ; ratios **calculés** (formule de luminance relative
WCAG 2.x) le même jour.

| Paire (thème clair) | Ratio | Exigence |
|---|---:|---|
| texte `#1F2D3D` / carte `#FFFFFF` | 13,99:1 | ≥ 4,5 |
| texte `#1F2D3D` / page et surface `#F4F6FA` | 12,93:1 | ≥ 4,5 |
| titre `#10243A` / page `#F4F6FA` | 14,53:1 | ≥ 4,5 |
| primaire (liens) `#1D5FA8` / carte `#FFFFFF` | 6,45:1 | ≥ 4,5 |
| primaire `#1D5FA8` / page `#F4F6FA` | 5,96:1 | ≥ 4,5 |
| texte `#FFFFFF` / bouton `#1D5FA8` | 6,45:1 | ≥ 4,5 |
| texte et focus `#FFFFFF` / bandeau `#10243A` | 15,72:1 | ≥ 4,5 (le focus bleu, 2,4:1 sur le bandeau, y est remplacé par le blanc) |
| erreur `#A4262C` / carte `#FFFFFF` | 7,26:1 | ≥ 4,5 |
| bordure de champ `#6B7C89` / carte `#FFFFFF` | 4,31:1 | ≥ 3 (1.4.11) |
| bordure de champ `#6B7C89` / page `#F4F6FA` | 3,99:1 | ≥ 3 (1.4.11) |

| Paire (thème sombre) | Ratio | Exigence |
|---|---:|---|
| texte `#E6EDF3` / page `#11181F` | 15,13:1 | ≥ 4,5 |
| texte `#E6EDF3` / carte et surface `#1B252E` | 13,16:1 | ≥ 4,5 |
| texte `#E6EDF3` / bandeau `#0B1A2A` | 14,87:1 | ≥ 4,5 |
| primaire `#8CC0F5` / page `#11181F` | 9,34:1 | ≥ 4,5 |
| primaire `#8CC0F5` / carte `#1B252E` | 8,12:1 | ≥ 4,5 |
| texte `#11181F` / bouton `#8CC0F5` | 9,34:1 | ≥ 4,5 |
| erreur `#FF9C9C` / carte `#1B252E` | 7,76:1 | ≥ 4,5 |
| bordure `#8A99A6` / carte `#1B252E` | 5,32:1 | ≥ 3 (1.4.11) |

Les bordures de carte (`#C9D3DF`, `#3A4A58`) sont décoratives : elles ne délimitent aucun composant interactif (1.4.11 non
applicable). **Listes** : dix éléments par page partout ; une liste paginée par l'API l'est côté serveur, une liste référentielle
(bornée à 200) est filtrée (champ « Filtrer la liste ») et paginée côté client dès qu'elle dépasse dix éléments.

Cibles : `--cible: 44px` (hauteur minimale de tout lien, bouton et champ, vérifiée en E2E par `verifierConformite`). En-tête dans
le flux (aucun élément fixe), tableaux à colonnes fixes avec retour à la ligne (aucun défilement horizontal), modale plein écran sous 768 px.
L'identité visuelle propre à un tenant devra respecter les mêmes ratios, recalculés à l'enregistrement.
