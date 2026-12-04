import AxeBuilder from "@axe-core/playwright";
import { expect, type Page } from "./session";

const CIBLE_MINIMALE = 44;

/**
 * Exigences permanentes d'interface (CLAUDE.md, normes §7) sur l'état courant de la page : WCAG 2.2 AA (axe-core), aucun
 * défilement horizontal, cibles interactives visibles d'au moins 44 px de haut.
 */
export async function verifierConformite(page: Page): Promise<void> {
  const analyse = await new AxeBuilder({ page }).withTags(["wcag2a", "wcag2aa", "wcag21aa", "wcag22aa"]).analyze();
  expect(analyse.violations.map((violation) => `${violation.id} : ${violation.help}`)).toEqual([]);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBe(true);
  const petites = await page.locator("button:visible, a:visible, input:visible, textarea:visible, select:visible")
    .evaluateAll((elements, minimum) => elements.filter((element) => element.getBoundingClientRect().height < minimum)
      .map((element) => element.outerHTML.slice(0, 80)), CIBLE_MINIMALE);
  expect(petites).toEqual([]);
}

/** Recouvrement toléré entre deux éléments voisins (arrondis de mise en page, bordures partagées). */
const TOLERANCE_RECOUVREMENT = 1;

/**
 * Aucun élément visible n'en recouvre un autre de même niveau (frères dans le DOM) : ni texte par-dessus texte, ni champ masqué par
 * un message ; une imbrication n'est pas une collision. `racine` restreint le contrôle à une zone : une modale ouverte (`dialog[open]`)
 * recouvre la page par construction, seul son contenu est alors comparé.
 */
export async function verifierSansSuperposition(page: Page, racine = "body"): Promise<void> {
  const collisions = await page.evaluate(([tolerance, zone]) => {
    const estVisible = (element: Element) => {
      const cadre = element.getBoundingClientRect();
      return cadre.width > 0 && cadre.height > 0 && getComputedStyle(element).visibility !== "hidden";
    };
    const recouvre = (a: DOMRect, b: DOMRect) => Math.min(a.right, b.right) - Math.max(a.left, b.left) > tolerance
      && Math.min(a.bottom, b.bottom) - Math.max(a.top, b.top) > tolerance;
    // Les primitives d'un dessin SVG (fond, tracé d'un code QR…) s'empilent par construction : seul le <svg> entier est un élément
    // de la page, comparé à ses voisins ; ses descendants ne le sont pas entre eux.
    return [...document.querySelectorAll(`${zone}, ${zone} *`)].filter((parent) => parent.closest("svg") === null).flatMap((parent) => {
      const enfants = [...parent.children].filter(estVisible);
      return enfants.flatMap((a, rang) => enfants.slice(rang + 1)
        .filter((b) => recouvre(a.getBoundingClientRect(), b.getBoundingClientRect()))
        .map((b) => `${a.outerHTML.slice(0, 60)} ⟷ ${b.outerHTML.slice(0, 60)}`));
    });
  }, [TOLERANCE_RECOUVREMENT, racine] as const);
  expect(collisions).toEqual([]);
}
