import { describe, expect, it } from "vitest";
import { basculer, estCochee, sitesDuTenant, typesDeTousLesSites } from "./abonnements";
import { TYPES_ALERTE } from "./alertes";

const CIBLE = { siteId: "s", type: "SURPLUS" } as const;
const TOUS = { siteId: null, type: "SURPLUS" } as const;

describe("abonnements", () => {
  it("coche une cible une seule fois", () => {
    // Arrange
    const cochees = basculer([TOUS], CIBLE, true);

    // Act
    const recochees = basculer(cochees, CIBLE, true);

    // Assert
    expect(recochees).toEqual([TOUS, CIBLE]);
    expect(estCochee(recochees, CIBLE)).toBe(true);
    expect(estCochee(recochees, { siteId: "s", type: "ECART" })).toBe(false);
  });

  it("décoche une cible sans toucher aux autres", () => {
    // Act
    const decochees = basculer([TOUS, CIBLE], CIBLE, false);

    // Assert
    expect(decochees).toEqual([TOUS]);
  });

  it("propose pour tous les sites les types d'au moins un site, dans l'ordre du catalogue", () => {
    // Act
    const types = typesDeTousLesSites([{ id: "a", nom: "A", types: ["BUDGET", "SURPLUS"] }, { id: "b", nom: "B", types: ["SURPLUS", "DATE_LIMITE"] }]);

    // Assert
    expect(types).toEqual(["DATE_LIMITE", "SURPLUS", "BUDGET"]);
  });

  it("ouvre tous les types sur chaque site du tenant pour un rôle", () => {
    // Act
    const sites = sitesDuTenant([{ id: "a", nom: "A" }]);

    // Assert
    expect(sites).toEqual([{ id: "a", nom: "A", types: TYPES_ALERTE }]);
  });
});
