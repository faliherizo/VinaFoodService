import { expect, test } from "../src/session";
import { envoyerHl7 } from "../src/api";
import { EF012R } from "../src/donnees";
import { envoyerDemande, preparerCibles } from "../src/refus";

/**
 * EF-007, EF-012, EF-016 — structure (installations, unités), connecteurs et catalogues : validation par champ (400), droit refusé (403),
 * installation inexistante ou d'une autre organisation (404) ; scénarios : e2e/scenarios/refus-par-exigence.md.
 */
test.describe("EF-007, EF-012, EF-016 — structure, connecteurs et catalogues : refus et isolement", () => {
  for (const refus of EF012R.refus) {
    test(`${refus.exigence} — ${refus.action} → ${String(refus.statut)}`, async ({ request }) => {
      // Arrange
      const cibles = await preparerCibles(refus, {});

      // Act
      const reponse = await envoyerDemande(request, EF012R.organisations, { refus, cibles });

      // Assert
      expect(reponse.status()).toBe(refus.statut);
      expect(await reponse.json()).toMatchObject(refus.attendu);
    });
  }

  test("EF-012 — un message HL7 adressé à un connecteur inconnu est refusé : connecteur introuvable", async ({ request }) => {
    // Arrange
    const inconnu = EF012R.connecteurInconnu;

    // Act
    const reponse = await envoyerHl7(request, EF012R.organisations.proprietaire, inconnu.code, inconnu.message);

    // Assert
    expect(reponse.status()).toBe(inconnu.attendu.statut);
    expect(await reponse.json()).toMatchObject({ code: inconnu.attendu.code });
  });
});
