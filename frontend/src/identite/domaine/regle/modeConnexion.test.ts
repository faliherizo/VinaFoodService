import { describe, expect, it } from "vitest";
import { estChoixPropose, modeRetenu, MODES_PAR_DEFAUT } from "./modeConnexion";

const DEUX = { locale: true, annuaire: true };
const ANNUAIRE_SEUL = { locale: false, annuaire: true };

describe("modeRetenu", () => {
  it.each([
    [MODES_PAR_DEFAUT, "annuaire", "locale"],
    [ANNUAIRE_SEUL, "locale", "annuaire"],
    [DEUX, null, "locale"],
    [DEUX, "annuaire", "annuaire"],
  ] as const)("modes %o, choix %s : %s", (modes, choix, attendu) => {
    // Act
    const mode = modeRetenu(modes, choix);

    // Assert
    expect(mode).toBe(attendu);
  });
});

describe("estChoixPropose", () => {
  it("ne propose le choix que si l'organisation offre les deux modes", () => {
    // Act
    const choix = [estChoixPropose(DEUX), estChoixPropose(ANNUAIRE_SEUL), estChoixPropose(MODES_PAR_DEFAUT)];

    // Assert
    expect(choix).toEqual([true, false, false]);
  });
});
