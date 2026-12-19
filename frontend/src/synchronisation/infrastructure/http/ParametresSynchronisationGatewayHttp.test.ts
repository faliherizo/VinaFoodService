import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { ParametresSynchronisationGatewayHttp } from "./ParametresSynchronisationGatewayHttp";

const PARAMETRES = "/api/v1/synchronisation/parametres";

function gateway() {
  const http = new ClientHttpFactice({
    [PARAMETRES]: () => ({ dureeHorsLigneHeures: 72, dureeMinimumHeures: 1, dureeMaximumHeures: 720, version: 3, autre: "ignoré" }),
    [`PUT ${PARAMETRES}`]: () => undefined,
  });
  return { http, parametres: new ParametresSynchronisationGatewayHttp(http) };
}

describe("ParametresSynchronisationGatewayHttp", () => {
  it("lit la durée hors ligne, ses bornes et sa version", async () => {
    // Arrange
    const { parametres } = gateway();

    // Act
    const lus = await parametres.lireParametres();

    // Assert
    expect(lus).toEqual({ dureeHorsLigneHeures: 72, dureeMinimumHeures: 1, dureeMaximumHeures: 720, version: 3 });
  });

  it.each([["48", 48], [" 2,5 ", 2.5], ["", null]])("remplace la durée « %s » sur la version lue", async (saisie, envoyee) => {
    // Arrange
    const { http, parametres } = gateway();

    // Act
    await parametres.remplacerParametres(saisie, 3);

    // Assert
    expect(http.appels).toEqual([{ chemin: `PUT ${PARAMETRES}`, corps: { dureeHorsLigneHeures: envoyee }, version: 3 }]);
  });
});
