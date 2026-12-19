import { test } from "../src/session";
import { EXIGENCES } from "../src/donnees";
import { jouerScenario } from "../src/exigences";

/**
 * VF-37 — validation de chaque exigence fonctionnelle du client (EF-01 à EF-64) par les scénarios de `donnees/exigences/EF-xx.json`.
 * Un test par scénario, annoté de son exigence (rapport `rapport/exigences.md`). Les scénarios prouvent un comportement métier
 * (valeur calculée, refus d'une autre population, ligne enregistrée) et contrôlent chaque état d'écran visité (axe-core).
 *
 * Joué à la seule largeur de 1280 px (playwright.config.ts) : la mise en page aux quatre largeurs de chaque écran est la porte de
 * `ecrans.spec.ts` et des specs de story ; rejouer ici les mêmes écritures métier quatre fois quadruplerait les données créées sans
 * rien prouver de plus.
 */

/**
 * Un scénario d'exigence enchaîne jusqu'à une vingtaine d'appels et plusieurs contrôles axe-core : le délai par défaut (30 s),
 * calibré pour un écran, ne suffit plus quand trois scénarios tournent en parallèle sur un poste chargé.
 */
const DELAI_SCENARIO = 90_000;

for (const exigence of EXIGENCES) {
  test.describe(`${exigence.id} — ${exigence.libelle}`, () => {
    for (const scenario of exigence.scenarios) {
      test(scenario.titre, { annotation: { type: "exigence", description: exigence.id } }, async ({ page, request }) => {
        test.setTimeout(DELAI_SCENARIO);
        // Arrange, Act & Assert : les étapes du scénario préparent (API), agissent (écran ou API) et vérifient chacune leur attendu.
        await jouerScenario(page, request, scenario);
      });
    }
  });
}
