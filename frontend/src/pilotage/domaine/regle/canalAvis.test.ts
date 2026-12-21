import { describe, expect, it } from "vitest";
import type { ChoixCanalAvis } from "../modele/Alerte";
import { CONSENTEMENT_REQUIS, erreurChoix, langueAvis, PLAFOND_HORS_BORNES, plafondSaisi } from "./canalAvis";

const BORNES = { plafondQuotidien: 4, minimum: 1, maximum: 24 };

describe("canalAvis — règles du canal courriel des avis (VF-59)", () => {
  it.each([["en-CA", "en-CA"], ["fr-CA", "fr-CA"], ["es-MX", "fr-CA"]])("garde la langue « %s » que la plateforme parle, sinon le français",
    (interfaceLangue, attendue) => {
      // Act
      const langue = langueAvis(interfaceLangue);

      // Assert
      expect(langue).toBe(attendue);
    });

  it.each<[ChoixCanalAvis, string | null]>([
    [{ courriel: true, consentement: false, langue: "fr-CA" }, CONSENTEMENT_REQUIS],
    [{ courriel: true, consentement: true, langue: "fr-CA" }, null],
    [{ courriel: false, consentement: false, langue: "fr-CA" }, null],
  ])("refuse le courriel sans consentement coché, jamais le retrait (%o)", (choix, attendue) => {
    // Act
    const erreur = erreurChoix(choix);

    // Assert
    expect(erreur).toBe(attendue);
  });

  it.each<[string, number | string]>([
    [" 6 ", 6], ["1", 1], ["24", 24], ["", PLAFOND_HORS_BORNES], ["0", PLAFOND_HORS_BORNES], ["25", PLAFOND_HORS_BORNES],
    ["2.5", PLAFOND_HORS_BORNES], ["deux", PLAFOND_HORS_BORNES],
  ])("n'admet qu'un plafond entier dans les bornes (« %s »)", (texte, attendu) => {
    // Act
    const plafond = plafondSaisi(texte, BORNES);

    // Assert
    expect(plafond).toBe(attendu);
  });
});
