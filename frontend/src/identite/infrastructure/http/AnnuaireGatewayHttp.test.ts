import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { AnnuaireGatewayHttp } from "./AnnuaireGatewayHttp";

const ANNUAIRE = "/api/v1/acces/annuaire";
const RESEAUX = "/api/v1/acces/reseaux-internes";
const SAISIE = { estActif: true, url: "ldaps://ad.exemple.test", baseRecherche: "OU=Personnel,DC=exemple,DC=test",
  attributIdentifiant: "sAMAccountName", baseGroupes: "OU=Groupes,DC=exemple,DC=test", compteService: "CN=svc,DC=exemple,DC=test",
  certificatAutorite: "-----BEGIN CERTIFICATE-----" };

describe("AnnuaireGatewayHttp", () => {
  it("lit les paramètres, champs nuls rendus vides, et ne renvoie que les sept champs sur la version lue (ADR 0040)", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      [ANNUAIRE]: () => ({ estActif: false, url: null, secretServiceConfigure: false, version: 3 }),
      [`PUT ${ANNUAIRE}`]: () => undefined,
    });
    const passerelle = new AnnuaireGatewayHttp(http);
    const lus = await passerelle.lireParametres();
    const saisieAvecExtras = { ...SAISIE, secretServiceConfigure: true, version: 9 };

    // Act
    await passerelle.definirParametres(saisieAvecExtras, lus.version);

    // Assert
    expect(lus).toEqual({ estActif: false, url: "", baseRecherche: "", attributIdentifiant: "", baseGroupes: "", compteService: "",
      certificatAutorite: "", secretServiceConfigure: false, version: 3 });
    expect(http.appels.at(-1)).toEqual({ chemin: `PUT ${ANNUAIRE}`, corps: SAISIE, version: 3 });
  });

  it("garde les valeurs configurées à la lecture", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [ANNUAIRE]: () => ({ ...SAISIE, secretServiceConfigure: true, version: 1 }) });

    // Act
    const lus = await new AnnuaireGatewayHttp(http).lireParametres();

    // Assert
    expect(lus).toEqual({ ...SAISIE, secretServiceConfigure: true, version: 1 });
  });

  it("pagine les correspondances, en ajoute et en retire une, identifiant encodé", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      [`${ANNUAIRE}/groupes?page=2&taille=10`]: () => ({ elements: [{ id: "g-1", groupe: "CN=A", roleId: "r-1" }], page: 2, taille: 10,
        total: 11, totalPages: 2 }),
      [`${ANNUAIRE}/groupes`]: () => ({ id: "g-2" }),
      [`DELETE ${ANNUAIRE}/groupes/g%2F1`]: () => undefined,
    });
    const passerelle = new AnnuaireGatewayHttp(http);
    const page = await passerelle.listerCorrespondances(2);
    const id = await passerelle.ajouterCorrespondance({ groupe: "CN=B", roleId: "r-2" });

    // Act
    await passerelle.retirerCorrespondance("g/1");

    // Assert
    expect(page).toEqual({ elements: [{ id: "g-1", groupe: "CN=A", roleId: "r-1" }], page: 2, totalPages: 2 });
    expect(id).toBe("g-2");
    expect(http.appels.map((appel) => appel.chemin)).toContain(`DELETE ${ANNUAIRE}/groupes/g%2F1`);
    expect(http.appels[1]?.corps).toEqual({ groupe: "CN=B", roleId: "r-2" });
  });

  it("pagine les plages internes, en ajoute et en retire une", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      [`${RESEAUX}?page=1&taille=10`]: () => ({ elements: [], page: 1, taille: 10, total: 0, totalPages: 0 }),
      [RESEAUX]: () => ({ id: "p-1" }),
      [`DELETE ${RESEAUX}/p-1`]: () => undefined,
    });
    const passerelle = new AnnuaireGatewayHttp(http);
    const page = await passerelle.listerPlages(1);
    const id = await passerelle.ajouterPlage({ plage: "10.0.0.0/8", libelle: "Réseau interne" });

    // Act
    await passerelle.retirerPlage(id);

    // Assert
    expect(page).toEqual({ elements: [], page: 1, totalPages: 0 });
    expect(http.appels.map((appel) => [appel.chemin, appel.corps])).toEqual([[`${RESEAUX}?page=1&taille=10`, undefined],
      [RESEAUX, { plage: "10.0.0.0/8", libelle: "Réseau interne" }], [`DELETE ${RESEAUX}/p-1`, undefined]]);
  });

  it("réinitialise le second facteur d'un utilisateur", async () => {
    // Arrange
    const http = new ClientHttpFactice({ ["DELETE /api/v1/acces/utilisateurs/u-1/second-facteur"]: () => undefined });

    // Act
    await new AnnuaireGatewayHttp(http).reinitialiserSecondFacteur("u-1");

    // Assert
    expect(http.appels).toEqual([{ chemin: "DELETE /api/v1/acces/utilisateurs/u-1/second-facteur", corps: undefined }]);
  });
});
