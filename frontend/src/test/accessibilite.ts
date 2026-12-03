import axe from "axe-core";

/** Violations axe-core (WCAG 2.2 AA) du conteneur rendu ; le contraste se vérifie en E2E (jsdom ne calcule pas les styles). */
export async function violations(conteneur: Element): Promise<string[]> {
  const resultat = await axe.run(conteneur, {
    runOnly: { type: "tag", values: ["wcag2a", "wcag2aa", "wcag21aa", "wcag22aa"] },
    rules: { "color-contrast": { enabled: false } },
  });
  return resultat.violations.map((violation) => `${violation.id} : ${violation.help}`);
}
