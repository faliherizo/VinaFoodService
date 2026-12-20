import { expect, test } from "../src/session";
import { EF012R } from "../src/donnees";
import { envoyerDemande, preparerCibles } from "../src/refus";

/**
 * EF-007, EF-016 — structure (installations, unités) et catalogues : validation par champ (400), droit refusé (403), installation
 * inexistante ou d'une autre organisation (404) ; scénarios : e2e/scenarios/refus-par-exigence.md. Les refus des connecteurs HL7
 * hérités du socle sont retirés (VF-54) : VinaFoodService n'a pas de connecteur HL7.
 */
test.describe("EF-007, EF-016 — structure et catalogues : refus et isolement", () => {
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
});
