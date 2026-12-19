# ADR 0165 — Scénarios e2e par exigence fonctionnelle, pilotés par des données JSON

- **Statut :** Accepté · **Date :** 2026-12-19 · **Story :** [VF-37](../stories/VF-37.md) · **Exigences :** EF-01 à EF-64
- **Complète :** [ADR 0166](0166-suites-de-tests-lancees-separement.md) (suite e2e `exigences`)

## Contexte

Chaque story livre sa spec e2e (`vfxx-*.spec.ts`), écrite pour ses écrans. Rien ne garantissait jusqu'ici que **chaque exigence
fonctionnelle du client** (EF-01 à EF-64) soit prouvée de bout en bout. Une exigence servie par plusieurs stories n'avait pas de
preuve unique. Une exigence partiellement servie ne disait nulle part ce qui manquait, ni quelle story le reprenait.

Le client et l'équipe de recette doivent pouvoir lire la preuve sans lire de TypeScript.

## Options

1. **Un fichier JSON par exigence et un exécuteur générique** : étapes déclaratives (appel d'API, écran, saisie, vérification),
   validées au chargement ; porte de complétude ; rapport par exigence.
2. Une spec TypeScript par exigence : souple, mais illisible pour la recette, et sans porte de complétude naturelle.
3. Gherkin côté e2e (Cucumber + Playwright) : double le BDD du serveur (`src/bdd`), et ajoute un second moteur et une seconde
   grammaire d'étapes.

## Décision

**Option 1.**

- **Données** : `e2e/donnees/exigences/EF-xx.json` (64 fichiers) et `index.json`.
  - `index.json` contient la liste de référence des exigences, leurs libellés et les constantes de démonstration (sites,
    prestataire, fournisseur, cycle, denrées, recettes, commandes).
  - Chaque fichier déclare ses stories, ses **écarts** (ce qui n'est pas livré, et la story qui le reprend) et ses scénarios.
- **Étapes** (une action par objet) :
  - `api`, avec `statut`, `verifier`, `memoriser` et `repeter` pour les traitements asynchrones ;
  - `ecran` et `aller` : titre de l'écran et contrôle axe-core de chaque état visité ;
  - `voir`, `absent`, `ligne`, `saisir`, `choisir`, `cocher`, `cliquer`.

  Les gabarits remplissent variables, constantes, valeurs mémorisées et dates calculées dans le fuseau du tenant. Un compteur
  unique par tir rend chaque scénario rejouable à l'infini sur la même base.
- **Validation au chargement** (`e2e/src/donnees.ts`) : un champ inconnu, une étape mal formée ou une variable absente arrêtent le
  tir, en nommant le fichier et le champ.
- **Populations** (`e2e/src/populations.ts`) : un utilisateur par rôle par défaut, avec les permissions de
  `pentest/donnees/populations.json`. Chacun est rattaché à son organisation : donneur d'ordre, prestataire du camp ou
  fournisseur. L'installation est idempotente, ce qui rend les tirs parallèles sûrs.
- **Porte de complétude** (`exigences-completude.spec.ts`, jouée hors pile) :
  - chaque exigence de la liste de référence a au moins un scénario, et aucune autre n'en a ;
  - chaque story citée a sa fiche ;
  - chaque écran cité figure dans `ecrans.json` ;
  - chaque route citée figure dans `docs/api/openapi.json` avec sa méthode.
- **Largeur** : les scénarios se jouent à 1 280 px seulement. La mise en page aux quatre largeurs relève de `ecrans.spec.ts` et
  des specs de story ; rejouer les écritures métier quatre fois multiplierait les données sans rien prouver de plus.
- **Rapport** : `rapport/exigences.md` (hors dépôt) donne, par exigence, les scénarios, leur résultat et les écarts déclarés.
- **Suite** : `npm run test:exigences` (`VINAFOOD_E2E_SUITE=exigences`), et un job de la matrice e2e de la CI.

## Conséquences

- Une exigence sans preuve, ou une preuve qui cite une route disparue, fait échouer la construction.
- Un scénario d'exigence prouve un **comportement métier** : valeur calculée, refus d'une autre population, état qui change,
  ligne qui réapparaît à la lecture. L'affichage d'un écran seul ne suffit pas.
- Les scénarios ne modifient pas les objets de démonstration dont dépendent les autres specs : ils créent leurs propres
  données.
- Coût : 167 tests de plus dans la CI e2e, joués en parallèle des deux autres suites e2e.
