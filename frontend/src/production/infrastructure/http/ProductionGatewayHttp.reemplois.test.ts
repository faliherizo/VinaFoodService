import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { ProductionGatewayHttp } from "./ProductionGatewayHttp";

const REEMPLOIS = "/api/v1/menu/reemplois";

describe("ProductionGatewayHttp — réemplois proposés par le menu (VF-19, EF-48)", () => {
  it("traduit le contrat du menu : champs absents nuls, état inconnu écarté", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${REEMPLOIS}?siteId=s%2F1&jour=2026-12-06`]: () => ({ jour: "2026-12-06", cycleId: "c1",
      reemplois: [
        { surplusId: "su1", etat: "PROPOSE", date: "2026-12-08", jourCycle: 3, typeRepasId: "souper", remplaceId: "m-saute",
          congelerAvant: null },
        { surplusId: "su2", etat: "AUCUN", congelerAvant: "2026-12-09" },
        { surplusId: "su3", etat: "INCONNU" }] }) });
    const production = new ProductionGatewayHttp(http);

    // Act
    const reemplois = await production.reemplois("s/1", "2026-12-06");

    // Assert
    expect(reemplois).toEqual([
      { surplusId: "su1", etat: "PROPOSE", date: "2026-12-08", jourCycle: 3, typeRepasId: "souper", congelerAvant: null },
      { surplusId: "su2", etat: "AUCUN", date: null, jourCycle: null, typeRepasId: null, congelerAvant: "2026-12-09" },
    ]);
  });

  it("rend une liste vide quand le site n'a aucun cycle ni surplus", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${REEMPLOIS}?siteId=s&jour=2026-12-06`]: () => ({ jour: "2026-12-06", cycleId: null }) });

    // Act
    const reemplois = await new ProductionGatewayHttp(http).reemplois("s", "2026-12-06");

    // Assert
    expect(reemplois).toEqual([]);
  });
});
