import { describe, expect, it } from "vitest";
import { cheminAvecOrganisation, CHEMIN_MOT_DE_PASSE_OUBLIE } from "./cheminConnexionLocale";

describe("cheminAvecOrganisation", () => {
  it.each([[null, "/connexion/mot-de-passe-oublie"], ["", "/connexion/mot-de-passe-oublie"],
    ["camp", "/connexion/mot-de-passe-oublie?organisation=camp"], ["a&b c", "/connexion/mot-de-passe-oublie?organisation=a%26b+c"]])(
    "organisation %s : %s", (organisation, attendu) => {
      // Act
      const chemin = cheminAvecOrganisation(CHEMIN_MOT_DE_PASSE_OUBLIE, organisation);

      // Assert
      expect(chemin).toBe(attendu);
    });
});
