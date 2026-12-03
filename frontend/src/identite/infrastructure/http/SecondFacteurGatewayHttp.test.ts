import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { SecondFacteurGatewayHttp } from "./SecondFacteurGatewayHttp";

const RACINE = "/api/v1/connexion/second-facteur";

describe("SecondFacteurGatewayHttp", () => {
  it("vérifie le code avec le défi et rend le jeton de la session (CA-8)", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [RACINE]: () => ({ jeton: "jeton-otp", expireLe: "2026-11-27T20:00:00Z" }) });
    const verification = { organisation: "cisss", defi: "d-1", code: "123456" };

    // Act
    const jeton = await new SecondFacteurGatewayHttp(http).verifier(verification);

    // Assert
    expect(jeton).toBe("jeton-otp");
    expect(http.appels).toEqual([{ chemin: RACINE, corps: verification }]);
  });

  it("lit l'état du second facteur de la session ouverte", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [RACINE]: () => ({ estActif: true, codesSecoursRestants: 7, autre: "x" }) });

    // Act
    const etat = await new SecondFacteurGatewayHttp(http).etat();

    // Assert
    expect(etat).toEqual({ estActif: true, codesSecoursRestants: 7 });
  });

  it("démarre l'enrôlement puis le confirme par un premier code (CA-10)", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      [`${RACINE}/enrolement`]: () => ({ cle: "ABCD EFGH", uri: "otpauth://totp/x", qr: ["10", "01"] }),
      [`${RACINE}/enrolement/confirmation`]: () => ({ codesSecours: ["c-1", "c-2"] }),
    });
    const passerelle = new SecondFacteurGatewayHttp(http);

    // Act
    const [enrolement, codes] = [await passerelle.demarrerEnrolement("Secret-2026"),
      await passerelle.confirmerEnrolement({ code: "654321", motDePasse: "Secret-2026" })];

    // Assert
    expect(enrolement).toEqual({ cle: "ABCD EFGH", uri: "otpauth://totp/x", qr: ["10", "01"] });
    expect(codes).toEqual(["c-1", "c-2"]);
    expect(http.appels.map((appel) => appel.corps)).toEqual([{ motDePasse: "Secret-2026" }, { code: "654321", motDePasse: "Secret-2026" }]);
  });

  it("laisse passer le refus d'un code invalide", async () => {
    // Arrange
    const passerelle = new SecondFacteurGatewayHttp(new ClientHttpFactice({
      [RACINE]: () => { throw new ErreurApi(401, "identite.second-facteur.code-invalide", []); } }));

    // Act
    const verification = passerelle.verifier({ organisation: "cisss", defi: "d-1", code: "000000" });

    // Assert
    await expect(verification).rejects.toMatchObject({ statut: 401, code: "identite.second-facteur.code-invalide" });
  });
});
