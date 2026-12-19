import { existsSync, readFileSync } from "node:fs";
import { expect, test } from "../src/session";
import { ECRANS, EXIGENCES, INDEX_EXIGENCES, type Etape } from "../src/donnees";

/**
 * VF-37 — porte de complétude des exigences fonctionnelles : chaque EF de la liste de référence a au moins un scénario, et chaque
 * scénario ne cite que des stories, des écrans et des routes d'API qui existent. Aucun serveur n'est sollicité : la porte se joue
 * aussi hors pile (`VINAFOOD_E2E_API` et `VINAFOOD_E2E_CLIENT` renseignés, voir la fiche VF-37).
 */
const RACINE = new URL("../../", import.meta.url);
const OPENAPI = JSON.parse(readFileSync(new URL("docs/api/openapi.json", RACINE), "utf-8")) as { paths: Record<string, Record<string, unknown>> };
const ROUTES = Object.entries(OPENAPI.paths).flatMap(([chemin, operations]) => Object.keys(operations).map((methode) => ({
  methode: methode.toUpperCase(), motif: new RegExp(`^${chemin.replace(/\{[^}]+\}/g, "[^/]+")}$`),
})));

const storyExiste = (story: string) => existsSync(new URL(`docs/stories/${story}.md`, RACINE));

/** Chemin d'un appel sans sa requête, chaque gabarit remplacé par un segment quelconque. */
const cheminGenerique = (chemin: string) => chemin.split("?")[0]?.replace(/\{[^}]+\}/g, "x") ?? "";

function routesInconnues(etapes: readonly Etape[]): readonly string[] {
  return etapes.flatMap((etape) => {
    if (etape.genre !== "api") return [];
    const chemin = cheminGenerique(etape.appel.chemin);
    const connue = ROUTES.some((route) => route.methode === etape.appel.methode && route.motif.test(chemin));
    return connue ? [] : [`${etape.appel.methode} ${etape.appel.chemin}`];
  });
}

const ecransInconnus = (etapes: readonly Etape[]) => etapes.flatMap((etape) =>
  etape.genre === "ecran" && !ECRANS.some((ecran) => ecran.nom === etape.ecran) ? [etape.ecran] : []);

test.describe("VF-37 — porte de complétude des exigences fonctionnelles", () => {
  test("chaque exigence de la liste de référence a au moins un scénario, et aucune autre n'en a", () => {
    // Act
    const couvertes = EXIGENCES.filter((exigence) => exigence.scenarios.length > 0).map((exigence) => exigence.id);

    // Assert
    expect(couvertes).toEqual(INDEX_EXIGENCES.exigences.map((exigence) => exigence.id));
  });

  test("chaque story citée (servante ou reprenant un écart) a sa fiche", () => {
    // Act
    const inconnues = EXIGENCES.flatMap((exigence) => [...exigence.stories, ...exigence.ecarts.map((ecart) => ecart.story)]
      .filter((story) => !storyExiste(story)).map((story) => `${exigence.id} : ${story}`));

    // Assert
    expect(inconnues).toEqual([]);
  });

  test("chaque écran cité figure dans ecrans.json", () => {
    // Act
    const inconnus = EXIGENCES.flatMap((exigence) => exigence.scenarios.flatMap((scenario) => ecransInconnus(scenario.etapes)
      .map((ecran) => `${exigence.id} « ${scenario.titre} » : ${ecran}`)));

    // Assert
    expect(inconnus).toEqual([]);
  });

  test("chaque route d'API citée figure dans docs/api/openapi.json avec sa méthode", () => {
    // Act
    const inconnues = EXIGENCES.flatMap((exigence) => exigence.scenarios.flatMap((scenario) => routesInconnues(scenario.etapes)
      .map((route) => `${exigence.id} « ${scenario.titre} » : ${route}`)));

    // Assert
    expect(inconnues).toEqual([]);
  });
});
