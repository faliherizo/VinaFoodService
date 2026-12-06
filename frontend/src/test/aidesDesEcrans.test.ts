import { describe, expect, it } from "vitest";
import enCA from "../commun/i18n/ressources/en-CA.json";
import frCA from "../commun/i18n/ressources/fr-CA.json";
import { cleAide } from "../configuration/domaine/regle/aide";
import type { RouteObject } from "react-router";
import { routes } from "../app/routes/routes";

/** Toutes les routes, imbriquées comprises (onglets des journaux, VF-31). */
function aplatir(liste: readonly RouteObject[]): readonly RouteObject[] {
  return liste.flatMap((route) => [route, ...aplatir(route.children ?? [])]);
}

interface ContenuAide { readonly titre?: unknown; readonly objet?: unknown; readonly etapes?: unknown; readonly notions?: unknown }

/** Clés d'aide de toutes les routes repérées (MT-11, règle 3 : un écran livré sans son aide est incomplet). */
const CLES = [...new Set(aplatir(routes).map((route) => route.handle as { vue: string; aide?: string } | undefined)
  .filter((handle) => handle !== undefined).map(cleAide))];

/** Rubriques manquantes d'une langue : titre et objet en texte, étapes non vides et notions en liste. */
function manquantes(aides: Readonly<Record<string, ContenuAide | undefined>>): readonly string[] {
  return CLES.filter((cle) => {
    const aide = aides[cle];
    return typeof aide?.titre !== "string" || typeof aide.objet !== "string" || !Array.isArray(aide.etapes) || aide.etapes.length === 0
      || !Array.isArray(aide.notions);
  });
}

describe("aide de chaque écran (MT-11, règle 3)", () => {
  it.each([["fr-CA", frCA.aide], ["en-CA", enCA.aide]])("est rédigée en %s pour toutes les routes", (_langue, aides) => {
    // Arrange (ressources et routes chargées)

    // Act
    const absentes = manquantes(aides);

    // Assert
    expect(CLES.length).toBeGreaterThan(20);
    expect(absentes).toEqual([]);
  });
});
