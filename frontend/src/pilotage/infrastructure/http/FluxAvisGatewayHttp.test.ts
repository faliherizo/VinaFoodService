import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { PilotageGatewayHttp } from "./PilotageGatewayHttp";

const FLUX = "/api/v1/pilotage/alertes/avis/non-lus/flux";

describe("PilotageGatewayHttp — flux du compteur de mes avis non lus (VF-77)", () => {
  it("suit le flux du compteur et rend chaque nombre poussé", async () => {
    // Arrange
    const nombres: number[] = [];
    const http = new ClientHttpFactice({}, { [FLUX]: [{ nom: "non-lus", donnees: "{\"nonLus\":3}" },
      { nom: "non-lus", donnees: "{\"nonLus\":0}" }] });

    // Act
    await new PilotageGatewayHttp(http).suivreAvisNonLus((nombre) => { nombres.push(nombre); }, new AbortController().signal);

    // Assert
    expect(nombres).toEqual([3, 0]);
    expect(http.appels).toEqual([{ chemin: `FLUX ${FLUX}` }]);
  });

  it("ignore un autre événement et un nombre invalide", async () => {
    // Arrange
    const nombres: number[] = [];
    const http = new ClientHttpFactice({}, { [FLUX]: [{ nom: "message", donnees: "{\"nonLus\":9}" },
      { nom: "non-lus", donnees: "{\"nonLus\":-1}" }, { nom: "non-lus", donnees: "{\"nonLus\":1.5}" },
      { nom: "non-lus", donnees: "{}" }, { nom: "non-lus", donnees: "null" }, { nom: "non-lus", donnees: "{\"nonLus\":2}" }] });

    // Act
    await new PilotageGatewayHttp(http).suivreAvisNonLus((nombre) => { nombres.push(nombre); }, new AbortController().signal);

    // Assert
    expect(nombres).toEqual([2]);
  });

  it("rend l'interruption du flux à l'appelant", async () => {
    // Arrange
    const controleur = new AbortController();
    controleur.abort();
    const http = new ClientHttpFactice({}, { [FLUX]: [] });

    // Act
    const erreur = await new PilotageGatewayHttp(http).suivreAvisNonLus(() => undefined, controleur.signal).catch((e: unknown) => e);

    // Assert
    expect(erreur).toBeInstanceOf(DOMException);
  });
});
