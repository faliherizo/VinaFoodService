import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { PortabiliteGatewayHttp } from "./PortabiliteGatewayHttp";

describe("PortabiliteGatewayHttp", () => {
  it("demande l'archive avec le motif et lit une page du registre", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      "/api/v1/portabilite/exports": () => "archive",
      "/api/v1/portabilite/exports?page=2&taille=20": () => ({ elements: [], page: 2, totalPages: 2, total: 21 }),
    });
    const portabilite = new PortabiliteGatewayHttp(http);

    // Act
    const [fichier, registre] = await Promise.all([portabilite.exporter("Fin de contrat"), portabilite.listerExports(2)]);

    // Assert
    expect(fichier.nom).toBe("exports");
    expect(registre.total).toBe(21);
    expect(http.appels.find((appel) => appel.corps !== undefined)?.corps).toEqual({ motif: "Fin de contrat" });
  });
});
