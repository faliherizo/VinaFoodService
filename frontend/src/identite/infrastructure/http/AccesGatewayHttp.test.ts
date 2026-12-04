import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { AccesGatewayHttp } from "./AccesGatewayHttp";

const ACCES = "/api/v1/acces";

function gateway() {
  const http = new ClientHttpFactice({
    [`${ACCES}/permissions`]: () => ["patient.lire"],
    [`${ACCES}/roles`]: (corps?: unknown) => (corps === undefined ? [{ id: "r", code: "c", nom: "N", permissions: [] }] : { id: "r-2" }),
    [`${ACCES}/utilisateurs?page=2&taille=10`]: () => ({ elements: [], page: 2, taille: 20, total: 0, totalPages: 0 }),
    [`${ACCES}/utilisateurs`]: () => ({ id: "u-2" }),
    [`${ACCES}/utilisateurs/u%2F1/desactivation`]: () => undefined,
    [`${ACCES}/utilisateurs/u%2F1/reactivation`]: () => undefined,
    [`${ACCES}/utilisateurs/u%2F1/attributions`]: (corps?: unknown) => (corps === undefined
      ? [{ id: "a", roleId: "r", codeRole: "c" }] : { id: "a-2" }),
    [`${ACCES}/utilisateurs/u%2F1/attributions/a%2F1/retrait`]: () => undefined,
    [`${ACCES}/utilisateurs/u%2F1/identites`]: (corps?: unknown) => (corps === undefined
      ? [{ id: "x", emetteur: "https://e", sujetExterne: "oid" }] : { id: "x-2" }),
    [`${ACCES}/utilisateurs/u%2F1/identites/x%2F1/retrait`]: () => undefined,
    [`${ACCES}/session`]: (corps?: unknown) => (corps === undefined ? { inactiviteMinutes: 45 } : undefined),
    [`${ACCES}/utilisateurs/u%2F1/invitation`]: () => ({ code: "c", expireLe: "2026-11-28T00:00:00Z" }),
    "/api/v1/installations": () => [{ id: "i", code: "HULL", nom: "Hull" }],
  });
  return { http, acces: new AccesGatewayHttp(http) };
}

describe("AccesGatewayHttp", () => {
  it("lit puis définit les paramètres de session du tenant, durée absolue toujours envoyée (ST-25, VM-02b)", async () => {
    // Arrange
    const { acces, http } = gateway();

    // Act
    const [lus] = await Promise.all([acces.lireParametresSession(),
      acces.definirParametresSession({ inactiviteMinutes: 60, dureeAbsolueMinutes: null })]);

    // Assert
    expect(lus).toEqual({ inactiviteMinutes: 45, dureeAbsolueMinutes: null });
    expect(http.appels.find((appel) => appel.corps !== undefined)?.corps).toEqual({ inactiviteMinutes: 60, dureeAbsolueMinutes: null });
  });

  it("lit la durée absolue définie par le tenant", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${ACCES}/session`]: () => ({ inactiviteMinutes: 30, dureeAbsolueMinutes: 120 }) });

    // Act
    const lus = await new AccesGatewayHttp(http).lireParametresSession();

    // Assert
    expect(lus).toEqual({ inactiviteMinutes: 30, dureeAbsolueMinutes: 120 });
  });

  it("lit, rattache et détache des identités, et émet une invitation (MT-12 a)", async () => {
    // Arrange
    const { acces, http } = gateway();

    // Act
    const [identites, id, , invitation] = await Promise.all([acces.listerIdentites("u/1"), acces.rattacherIdentite("u/1", "oid-2"),
      acces.detacherIdentite("u/1", "x/1"), acces.inviter("u/1")]);

    // Assert
    expect(identites).toEqual([{ id: "x", emetteur: "https://e", sujetExterne: "oid" }]);
    expect(id).toBe("x-2");
    expect(invitation.code).toBe("c");
    expect(http.appels.map((appel) => appel.chemin)).toContain(`${ACCES}/utilisateurs/u%2F1/identites/x%2F1/retrait`);
  });

  it("lit les permissions, les rôles et les installations", async () => {
    // Arrange
    const { acces } = gateway();

    // Act
    const [permissions, roles, installations] = await Promise.all([acces.listerPermissions(), acces.listerRoles(),
      acces.listerInstallations()]);

    // Assert
    expect(permissions).toEqual(["patient.lire"]);
    expect(roles).toHaveLength(1);
    expect(installations).toEqual([{ id: "i", code: "HULL", nom: "Hull" }]);
  });

  it("crée un rôle et inscrit un utilisateur", async () => {
    // Arrange
    const { acces } = gateway();

    // Act
    const ids = await Promise.all([acces.creerRole({ code: "c", nom: "N", permissions: ["patient.lire"] }),
      acces.inscrireUtilisateur({ sujet: "j", nomAffiche: "Jeanne" })]);

    // Assert
    expect(ids).toEqual(["r-2", "u-2"]);
  });

  it("lit une page d'utilisateurs", async () => {
    // Arrange
    const { acces } = gateway();

    // Act
    const page = await acces.listerUtilisateurs(2);

    // Assert
    expect(page).toEqual({ elements: [], page: 2, totalPages: 0 });
  });

  it("désactive puis réactive un utilisateur en encodant son identifiant", async () => {
    // Arrange
    const { http, acces } = gateway();
    await acces.changerEtat("u/1", false);

    // Act
    await acces.changerEtat("u/1", true);

    // Assert
    expect(http.appels.map((appel) => appel.chemin)).toEqual([`${ACCES}/utilisateurs/u%2F1/desactivation`,
      `${ACCES}/utilisateurs/u%2F1/reactivation`]);
  });

  it("lit, attribue et retire des attributions", async () => {
    // Arrange
    const { http, acces } = gateway();
    const attributions = await acces.listerAttributions("u/1");
    const id = await acces.attribuer("u/1", { roleId: "r", installationId: "" });

    // Act
    await acces.retirerAttribution("u/1", "a/1");

    // Assert
    expect(attributions).toEqual([{ id: "a", roleId: "r", codeRole: "c", installationId: null }]);
    expect(id).toBe("a-2");
    expect(http.appels[1]).toEqual({ chemin: `${ACCES}/utilisateurs/u%2F1/attributions`, corps: { roleId: "r" } });
  });
});

describe("AccesGatewayHttp — organisation d'un utilisateur (VF-01c)", () => {
  function gatewayOrganisation(partenaireId: string | null | undefined) {
    const http = new ClientHttpFactice({
      "/api/v1/organisations-partenaires": () => [{ id: "p", code: "BOREALE", nom: "Cuisine boréale", nature: "PRESTATAIRE", numeroExterne: null }],
      [`${ACCES}/utilisateurs/u%2F1/organisation`]: () => (partenaireId === undefined ? {} : { partenaireId }),
      [`PUT ${ACCES}/utilisateurs/u%2F1/organisation`]: () => undefined,
      [`DELETE ${ACCES}/utilisateurs/u%2F1/organisation`]: () => undefined,
    });
    return { http, acces: new AccesGatewayHttp(http) };
  }

  it("liste les organisations proposées sans leur numéro externe", async () => {
    // Arrange
    const { acces } = gatewayOrganisation(null);

    // Act
    const organisations = await acces.listerOrganisations();

    // Assert
    expect(organisations).toEqual([{ id: "p", code: "BOREALE", nom: "Cuisine boréale", nature: "PRESTATAIRE" }]);
  });

  it.each([["p", "p"], [null, null], [undefined, null]])("lit l'organisation %s de l'utilisateur", async (lue, attendue) => {
    // Arrange
    const { acces } = gatewayOrganisation(lue);

    // Act
    const organisation = await acces.lireOrganisation("u/1");

    // Assert
    expect(organisation).toBe(attendue);
  });

  it("rattache par un remplacement, détache par une suppression", async () => {
    // Arrange
    const { acces, http } = gatewayOrganisation(null);

    // Act
    await Promise.all([acces.definirOrganisation("u/1", "p"), acces.retirerOrganisation("u/1")]);

    // Assert
    expect(http.appels).toEqual([{ chemin: `PUT ${ACCES}/utilisateurs/u%2F1/organisation`, corps: { partenaireId: "p" } },
      { chemin: `DELETE ${ACCES}/utilisateurs/u%2F1/organisation` }]);
  });
});
