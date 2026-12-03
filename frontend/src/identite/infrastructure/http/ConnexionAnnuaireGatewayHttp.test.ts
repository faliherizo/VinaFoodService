import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { ConnexionAnnuaireGatewayHttp } from "./ConnexionAnnuaireGatewayHttp";

const CONNEXION = "/api/v1/connexion";
const IDENTIFIANTS = { organisation: "cisss", identifiant: "mtremblay", motDePasse: "Secret-AD-1" };

describe("ConnexionAnnuaireGatewayHttp", () => {
  it("lit les modes de l'organisation, code encodé dans la requête (CA-1)", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${CONNEXION}/modes?organisation=a%26b`]: () => ({ locale: false, annuaire: true, autre: 1 }) });

    // Act
    const modes = await new ConnexionAnnuaireGatewayHttp(http).modes("a&b");

    // Assert
    expect(modes).toEqual({ locale: false, annuaire: true });
  });

  it("ouvre une session par l'annuaire, mot de passe dans le corps seulement (CA-2)", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${CONNEXION}/annuaire/sessions`]: () => ({ jeton: "jeton-ad", expireLe: "2026-11-27T20:00:00Z" }) });

    // Act
    const issue = await new ConnexionAnnuaireGatewayHttp(http).ouvrirSession(IDENTIFIANTS);

    // Assert
    expect(issue).toEqual({ nature: "session", jeton: "jeton-ad" });
    expect(http.appels).toEqual([{ chemin: `${CONNEXION}/annuaire/sessions`, corps: IDENTIFIANTS }]);
  });

  it("rend le défi quand le second facteur est exigé (202, CA-7)", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${CONNEXION}/annuaire/sessions`]: () => ({ defi: "d-ad", expireLe: "2026-11-27T20:05:00Z" }) });

    // Act
    const issue = await new ConnexionAnnuaireGatewayHttp(http).ouvrirSession(IDENTIFIANTS);

    // Assert
    expect(issue).toEqual({ nature: "defi", defi: { defi: "d-ad", expireLe: "2026-11-27T20:05:00Z" } });
  });
});
