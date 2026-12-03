import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { ConnexionGatewayHttp } from "./ConnexionGatewayHttp";

const PROFIL = { code: "administratrice-demo", libelles: { "fr-CA": "Administratrice" }, portee: "locataire" };

describe("ConnexionGatewayHttp", () => {
  it("lit une organisation, le compte, accepte une invitation, et tait une organisation introuvable (MT-12 a)", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      "/api/v1/connexion/organisations/cisss": () => ({ code: "cisss", nom: "CISSS", emetteur: "https://e", clientId: "c", etendue: "s" }),
      "/api/v1/connexion/organisations/a%2Fb": () => { throw new ErreurApi(404, "locataire.organisation-introuvable", []); },
      "/api/v1/connexion/compte": () => ({ estRattache: false }),
      "/api/v1/connexion/organisations": () => [{ code: "cisss", nom: "CISSS" }],
      "/api/v1/connexion/session": () => ({ inactiviteMinutes: 15 }),
      "/api/v1/connexion/invitation": () => undefined,
    });
    const connexion = new ConnexionGatewayHttp(http);

    // Act
    const [organisation, inconnue, rattachee, , liste, delai] = await Promise.all([connexion.organisation("cisss"),
      connexion.organisation("a/b"), connexion.estRattachee(), connexion.accepterInvitation("code"), connexion.organisations(),
      connexion.delaiInactivite()]);

    // Assert
    expect(organisation).toEqual({ code: "cisss", nom: "CISSS", cible: { emetteur: "https://e", client: "c", etendue: "s" } });
    expect(inconnue).toBeNull();
    expect(liste).toEqual([{ code: "cisss", nom: "CISSS" }]);
    expect(delai).toBe(15);
    expect(rattachee).toBe(false);
    expect(http.appels.find((appel) => appel.corps !== undefined)?.corps).toEqual({ code: "code" });
  });

  it("laisse passer une autre erreur de lecture d'organisation", async () => {
    // Arrange
    const connexion = new ConnexionGatewayHttp(new ClientHttpFactice({
      "/api/v1/connexion/organisations/x": () => { throw new ErreurApi(500, "commun.erreur-interne", []); } }));

    // Act
    const lecture = connexion.organisation("x");

    // Assert
    await expect(lecture).rejects.toBeInstanceOf(ErreurApi);
  });

  it("lit les profils et ouvre la session du profil choisi", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      "/api/v1/developpement/profils": () => [PROFIL],
      "/api/v1/developpement/sessions": () => ({ jeton: "jeton-frais", expireLe: "2026-11-13T20:00:00Z" }),
    });
    const connexion = new ConnexionGatewayHttp(http);

    // Act
    const [profils, jeton] = await Promise.all([connexion.profils(), connexion.ouvrir("administratrice-demo")]);

    // Assert
    expect(profils).toEqual([PROFIL]);
    expect(jeton).toBe("jeton-frais");
    expect(http.appels.find((appel) => appel.corps !== undefined)?.corps).toEqual({ profil: "administratrice-demo" });
  });
});
