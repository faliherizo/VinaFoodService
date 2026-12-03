import { describe, expect, it } from "vitest";
import { estConfirmationIdentique, jetonDuFragment } from "./motDePasse";

describe("motDePasse", () => {
  it.each([["Secret-123", "Secret-123", true], ["Secret-123", "secret-123", false], ["Secret-123", "", false]])(
    "« %s » confirmé par « %s » : %s", (motDePasse, confirmation, attendu) => {
      // Act
      const resultat = estConfirmationIdentique(motDePasse, confirmation);

      // Assert
      expect(resultat).toBe(attendu);
    });

  it.each([["#jeton=abc-123", "abc-123"], ["jeton=abc", "abc"], ["#autre=1&jeton=x_y", "x_y"], ["", null], ["#jeton=", null],
    ["#autre=1", null]])("lit le jeton du fragment « %s »", (fragment, attendu) => {
    // Act
    const jeton = jetonDuFragment(fragment);

    // Assert
    expect(jeton).toBe(attendu);
  });
});
