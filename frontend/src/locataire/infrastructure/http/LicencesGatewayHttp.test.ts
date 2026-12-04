import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { LicencesGatewayHttp } from "./LicencesGatewayHttp";
import { PlateformeGatewayHttp } from "./PlateformeGatewayHttp";

const PAGE_VIDE = { elements: [], page: 1, totalPages: 0, total: 0 };

describe("relevés des licences par HTTP (VF-32)", () => {
  it("omet les bornes vides et transmet celles qui sont saisies", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      "/api/v1/licences/releves?page=1&taille=20": () => PAGE_VIDE,
      "/api/v1/licences/releves?du=2026-03-01&au=2026-03-31&page=2&taille=20": () => PAGE_VIDE,
    });
    const licences = new LicencesGatewayHttp(http);

    // Act
    await Promise.all([licences.releves({ du: "", au: "" }, 1), licences.releves({ du: "2026-03-01", au: "2026-03-31" }, 2)]);

    // Assert
    expect(http.appels.map((appel) => appel.chemin)).toEqual(["/api/v1/licences/releves?page=1&taille=20",
      "/api/v1/licences/releves?du=2026-03-01&au=2026-03-31&page=2&taille=20"]);
  });

  it("lit les relevés d'un tenant désigné par la console", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/plateforme/locataires/t%2F1/licences/releves?au=2026-03-31&page=1&taille=20": () => PAGE_VIDE });

    // Act
    const page = await new PlateformeGatewayHttp(http).relevesLicences("t/1", { du: "", au: "2026-03-31" }, 1);

    // Assert
    expect(page.total).toBe(0);
  });
});
