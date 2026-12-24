import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { TypesIdentifiantGatewayHttp } from "./TypesIdentifiantGatewayHttp";

describe("TypesIdentifiantGatewayHttp", () => {
  it("lit le référentiel borné des types du tenant", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      "/api/v1/referentiels/types-identifiant": () => [{ id: "t", code: "MATRICULE", libelles: { "fr-CA": "MATRICULE" }, sensibilite: "MODEREE", estActif: true }],
    });

    // Act
    const types = await new TypesIdentifiantGatewayHttp(http).lister();

    // Assert
    expect(types).toEqual([{ id: "t", code: "MATRICULE", libelles: { "fr-CA": "MATRICULE" }, sensibilite: "MODEREE", estActif: true }]);
  });
});
