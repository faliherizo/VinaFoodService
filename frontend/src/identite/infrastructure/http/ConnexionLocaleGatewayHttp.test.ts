import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { ConnexionLocaleGatewayHttp } from "./ConnexionLocaleGatewayHttp";

const RACINE = "/api/v1/connexion/locale";

describe("ConnexionLocaleGatewayHttp", () => {
  it("ouvre une session locale et rend le jeton", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${RACINE}/sessions`]: () => ({ jeton: "jeton-local", expireLe: "2026-11-27T20:00:00Z" }) });
    const identifiants = { organisation: "cisss", identifiant: "mtremblay", motDePasse: "Secret-123" };

    // Act
    const issue = await new ConnexionLocaleGatewayHttp(http).ouvrirSession(identifiants);

    // Assert
    expect(issue).toEqual({ nature: "session", jeton: "jeton-local" });
    expect(http.appels).toEqual([{ chemin: `${RACINE}/sessions`, corps: identifiants }]);
  });

  it("rend le défi quand le second facteur est exigé hors réseau (202, VM-06 CA-7)", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${RACINE}/sessions`]: () => ({ defi: "d-1", expireLe: "2026-11-27T20:05:00Z" }) });

    // Act
    const issue = await new ConnexionLocaleGatewayHttp(http).ouvrirSession({ organisation: "cisss", identifiant: "m", motDePasse: "s" });

    // Assert
    expect(issue).toEqual({ nature: "defi", defi: { defi: "d-1", expireLe: "2026-11-27T20:05:00Z" } });
  });

  it("demande un lien et définit le mot de passe, secrets dans le corps seulement", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${RACINE}/reinitialisations`]: () => undefined, [`${RACINE}/mot-de-passe`]: () => undefined });
    const connexion = new ConnexionLocaleGatewayHttp(http);

    // Act
    await Promise.all([connexion.demanderReinitialisation({ organisation: "cisss", identifiant: "mtremblay" }),
      connexion.definirMotDePasse({ organisation: "cisss", jeton: "j-1", motDePasse: "Secret-123" })]);

    // Assert
    expect(http.appels).toEqual([
      { chemin: `${RACINE}/reinitialisations`, corps: { organisation: "cisss", identifiant: "mtremblay" } },
      { chemin: `${RACINE}/mot-de-passe`, corps: { organisation: "cisss", jeton: "j-1", motDePasse: "Secret-123" } },
    ]);
  });

  it("lit la politique de l'organisation, code encodé dans la requête", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${RACINE}/politique?organisation=a%26b`]: () => ({ longueurMinimale: 12 }) });

    // Act
    const politique = await new ConnexionLocaleGatewayHttp(http).politique("a&b");

    // Assert
    expect(politique).toEqual({ longueurMinimale: 12 });
  });

  it("laisse passer le refus de connexion", async () => {
    // Arrange
    const connexion = new ConnexionLocaleGatewayHttp(new ClientHttpFactice({
      [`${RACINE}/sessions`]: () => { throw new ErreurApi(401, "identite.connexion.refusee", []); } }));

    // Act
    const ouverture = connexion.ouvrirSession({ organisation: "x", identifiant: "y", motDePasse: "z" });

    // Assert
    await expect(ouverture).rejects.toMatchObject({ statut: 401, code: "identite.connexion.refusee" });
  });

  it("ferme les sessions locales du compte puis renouvelle par la session ouverte, corps vide", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${RACINE}/deconnexion`]: () => undefined,
      [`${RACINE}/renouvellement`]: () => ({ jeton: "jeton-renouvele", expireLe: "2026-11-27T20:30:00Z" }) });
    const connexion = new ConnexionLocaleGatewayHttp(http);

    // Act
    const [, jeton] = await Promise.all([connexion.fermerSessions(), connexion.renouvelerSession()]);

    // Assert
    expect(jeton).toBe("jeton-renouvele");
    expect(http.appels).toEqual([{ chemin: `${RACINE}/deconnexion`, corps: {} }, { chemin: `${RACINE}/renouvellement`, corps: {} }]);
  });
});
