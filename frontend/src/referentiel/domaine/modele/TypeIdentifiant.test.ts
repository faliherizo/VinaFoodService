import { describe, expect, it } from "vitest";
import { libelleDe, type TypeIdentifiant } from "./TypeIdentifiant";

const base: TypeIdentifiant = { id: "t", code: "NAS", libelles: {}, sensibilite: "ELEVEE", estActif: false };

describe("libelleDe", () => {
  it.each([
    [{ "fr-CA": "NAS", "en-CA": "SIN" }, "en-CA", "SIN"],
    [{ "fr-CA": "NAS" }, "en-CA", "NAS"],
    [{}, "fr-CA", "NAS"],
  ])("libellés %o en %s → %s", (libelles, langue, attendu) => {
    // Act
    const libelle = libelleDe({ ...base, libelles }, langue);

    // Assert
    expect(libelle).toBe(attendu);
  });
});
