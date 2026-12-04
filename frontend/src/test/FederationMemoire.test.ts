import { describe, expect, it } from "vitest";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import { FederationMemoire, JETON_EMIS } from "./FederationMemoire";

async function refus(promesse: Promise<unknown>): Promise<ErreurApi> {
  const erreur: unknown = await promesse.then(() => null, (raison: unknown) => raison);
  if (!(erreur instanceof ErreurApi)) throw new Error("ErreurApi attendue");
  return erreur;
}

const GROUPE = { id: "g-1", nom: "Cuisiniers", nombreMembres: 2, roleIds: [] };

describe("FederationMemoire", () => {
  it("émet un jeton actif, puis le révoque", async () => {
    // Arrange
    const memoire = new FederationMemoire();
    const emis = await memoire.emettreJetonScim();

    // Act
    await memoire.revoquerJetonScim();

    // Assert
    expect(emis).toEqual({ jeton: JETON_EMIS, emisLe: "2026-12-04T12:00:00Z" });
    expect(await memoire.lireJetonScim()).toEqual({ actif: false, emisLe: null });
  });

  it("refuse plus de 50 rôles pour un groupe, comme l'API (422)", async () => {
    // Arrange
    const memoire = new FederationMemoire();
    memoire.groupes = [GROUPE];

    // Act
    const erreur = await refus(memoire.lierRoles("g-1", Array.from({ length: 51 }, (_, i) => `r-${String(i)}`)));

    // Assert
    expect([erreur.statut, erreur.code]).toEqual([422, "identite.scim.trop-de-roles"]);
  });

  it("refuse un groupe inconnu (404)", async () => {
    // Act
    const erreur = await refus(new FederationMemoire().lierRoles("inconnu", []));

    // Assert
    expect([erreur.statut, erreur.code]).toEqual([404, "identite.scim.groupe-introuvable"]);
  });

  it("lie les rôles d'un groupe connu", async () => {
    // Arrange
    const memoire = new FederationMemoire();
    memoire.groupes = [GROUPE];

    // Act
    await memoire.lierRoles("g-1", ["r-1"]);

    // Assert
    expect((await memoire.listerGroupes(1)).elements).toEqual([{ ...GROUPE, roleIds: ["r-1"] }]);
  });

  it("accepte la preuve de second facteur nommée par le tenant", async () => {
    // Arrange
    const memoire = new FederationMemoire();
    memoire.preuvesSession = ["c1"];

    // Act
    await memoire.definirProtection({ secondFacteurExige: true, preuve: "c1" });

    // Assert
    expect(await memoire.lireProtection()).toEqual({ secondFacteurExige: true, preuve: "c1" });
  });
});
