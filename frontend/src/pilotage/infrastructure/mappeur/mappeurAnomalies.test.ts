import { describe, expect, it } from "vitest";
import { versParametresAnomalies } from "./mappeurAnomalies";

const TOLERANCE = { valeur: 2, unite: "POURCENTAGE", minimum: 0, maximum: 100, parDefaut: 2 };

describe("mappeur des réglages d'anomalies", () => {
  it("garde la tolérance en montant du prix facturé, second réglage de ce type (VF-60)", () => {
    // Act
    const parametres = versParametresAnomalies({ version: 3, reglages: [{ type: "PRIX_FACTURE_HORS_CONVENU", actif: true, seuil: TOLERANCE,
      fenetre: { valeur: 25, unite: "MONTANT", minimum: 0, maximum: 10000, parDefaut: 0 } }] });

    // Assert
    expect(parametres.reglages[0]?.fenetre).toEqual({ valeur: 25, unite: "MONTANT", minimum: 0, maximum: 10000, parDefaut: 0 });
  });

  it("tient une unité inconnue du client pour non réglable", () => {
    // Act
    const parametres = versParametresAnomalies({ version: 3, reglages: [{ type: "PRIX_FACTURE_HORS_CONVENU", actif: true, seuil: TOLERANCE,
      fenetre: { valeur: 25, unite: "LITRES", minimum: 0, maximum: 10, parDefaut: 0 } }] });

    // Assert
    expect(parametres.reglages[0]?.fenetre.unite).toBe("SANS_OBJET");
  });
});
