import { describe, expect, it } from "vitest";
import { PlateformeMemoire } from "./PlateformeMemoire";

/** Refus de la doublure que l'interface ne permet pas d'atteindre (boutons masqués) : même contrat que l'API. */
describe("PlateformeMemoire", () => {
  it("refuse la réactivation d'un tenant détruit, comme l'API", async () => {
    // Arrange
    const plateforme = new PlateformeMemoire();
    plateforme.destructions.set("t-1", { demandeur: "a", motif: "m", demandeeLe: "d", attestation: { approbateur: "b", executeeLe: "e",
      decompte: {}, total: 0, sauvegardesExpirentLe: "s", empreinte: "f" } });

    // Act & Assert
    await expect(plateforme.reactiver("t-1")).rejects.toMatchObject({ code: "locataire.detruit" });
  });

  it("refuse l'approbation sans demande, comme l'API", async () => {
    // Arrange
    const plateforme = new PlateformeMemoire();

    // Act & Assert
    await expect(plateforme.approuverDestruction("t-1")).rejects.toMatchObject({ code: "locataire.destruction-introuvable" });
  });
});
