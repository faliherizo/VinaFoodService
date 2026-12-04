import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { FederationGatewayHttp } from "./FederationGatewayHttp";

const SCIM = "/api/v1/acces/scim";
const GROUPES = "/api/v1/acces/groupes-provisionnes";
const PROTECTION = "/api/v1/acces/protection-administration";

describe("FederationGatewayHttp", () => {
  it("lit l'état du jeton, absent sans date d'émission", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [SCIM]: () => ({ actif: false }) });

    // Act
    const etat = await new FederationGatewayHttp(http).lireJetonScim();

    // Assert
    expect(etat).toEqual({ actif: false, emisLe: null });
  });

  it("émet puis révoque le jeton SCIM", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      [`${SCIM}/jeton`]: () => ({ jeton: "t.s", emisLe: "2026-12-04T12:00:00Z" }),
      [`DELETE ${SCIM}/jeton`]: () => undefined,
      [SCIM]: () => ({ actif: true, emisLe: "2026-12-04T12:00:00Z" }),
    });
    const passerelle = new FederationGatewayHttp(http);
    const emis = await passerelle.emettreJetonScim();
    const etat = await passerelle.lireJetonScim();

    // Act
    await passerelle.revoquerJetonScim();

    // Assert
    expect(emis).toEqual({ jeton: "t.s", emisLe: "2026-12-04T12:00:00Z" });
    expect(etat).toEqual({ actif: true, emisLe: "2026-12-04T12:00:00Z" });
    expect(http.appels.map((appel) => appel.chemin)).toEqual([`${SCIM}/jeton`, SCIM, `DELETE ${SCIM}/jeton`]);
  });

  it("pagine les groupes et remplace leurs rôles, identifiant encodé", async () => {
    // Arrange
    const groupe = { id: "g-1", nom: "Cuisiniers", nombreMembres: 3, roleIds: ["r-1"] };
    const http = new ClientHttpFactice({
      [`${GROUPES}?page=2&taille=10`]: () => ({ elements: [groupe], page: 2, taille: 10, total: 11, totalPages: 2 }),
      [`PUT ${GROUPES}/g%2F1/roles`]: () => undefined,
    });
    const passerelle = new FederationGatewayHttp(http);
    const page = await passerelle.listerGroupes(2);

    // Act
    await passerelle.lierRoles("g/1", ["r-1", "r-2"]);

    // Assert
    expect(page).toEqual({ elements: [groupe], page: 2, totalPages: 2 });
    expect(http.appels.at(-1)).toEqual({ chemin: `PUT ${GROUPES}/g%2F1/roles`, corps: { roleIds: ["r-1", "r-2"] } });
  });

  it("lit et remplace la protection de l'administration, champ par champ", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      [PROTECTION]: () => ({ secondFacteurExige: false, preuve: "mfa" }),
      [`PUT ${PROTECTION}`]: () => undefined,
    });
    const passerelle = new FederationGatewayHttp(http);
    const lue = await passerelle.lireProtection();

    // Act
    await passerelle.definirProtection({ ...{ secondFacteurExige: true, preuve: "c1" }, ...{ extra: 1 } });

    // Assert
    expect(lue).toEqual({ secondFacteurExige: false, preuve: "mfa" });
    expect(http.appels.at(-1)).toEqual({ chemin: `PUT ${PROTECTION}`, corps: { secondFacteurExige: true, preuve: "c1" } });
  });
});
