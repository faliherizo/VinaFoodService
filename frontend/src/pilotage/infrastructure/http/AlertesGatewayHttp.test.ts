import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { PilotageGatewayHttp } from "./PilotageGatewayHttp";

const ALERTE = { cle: "DATE_LIMITE:LOT:l:2026-12-04", type: "DATE_LIMITE", gravite: "CRITIQUE", etat: "VUE",
  site: { id: "s", nom: "Camp" }, objet: { nature: "LOT", id: "l", nom: "Farine" }, echeance: "2026-12-04",
  facteurs: [{ code: "PEREMPTION", valeur: "2026-12-04" }], lien: { ecran: "LOTS", siteId: "s", objetId: "l" } };
const REGLAGE = { type: "ECART", actif: true, seuil: 10, unite: "POURCENTAGE", minimum: 1, maximum: 100, parDefaut: 10 };

function client() {
  return new ClientHttpFactice({
    "/api/v1/pilotage/alertes?page=1&taille=4": () => ({ alertes: { page: 1, totalPages: 1, total: 0 } }),
    "/api/v1/pilotage/alertes?siteId=s&type=DATE_LIMITE&gravite=CRITIQUE&etat=VUE&page=2&taille=20": () => ({
      alertes: { elements: [ALERTE, { ...ALERTE, type: "METEO" }, { ...ALERTE, cle: "x", gravite: "?", etat: "?", site: { id: "s", nom: null },
        objet: { nature: "LOT", id: "l", nom: null }, facteurs: undefined, lien: { ecran: "?", siteId: "s", objetId: "l" } }],
      page: 2, totalPages: 3, total: 41 }, sites: [{ id: "s", nom: null }], indisponibles: ["SURPLUS"] }),
    "/api/v1/pilotage/alertes/accuses": () => undefined,
    "/api/v1/pilotage/alertes/parametres": () => ({ version: 2, reglages: [REGLAGE, { ...REGLAGE, type: "METEO" },
      { ...REGLAGE, type: "SURPLUS", unite: "?" }], niveaux: [{ denreeId: "d", nomDenree: null, unitePrincipaleId: null, siteId: "s", quantite: 2 }] }),
    "PUT /api/v1/pilotage/alertes/parametres": () => undefined,
    "/api/v1/pilotage/alertes/denrees?texte=far": () => [{ id: "d", nom: "Farine", unitePrincipaleId: "kg" }, { id: "e", nom: null, unitePrincipaleId: null }],
  });
}

describe("PilotageGatewayHttp — alertes", () => {
  it("demande une page sans filtre et rend une page vide", async () => {
    // Act
    const page = await new PilotageGatewayHttp(client()).alertes({ siteId: "", type: "", gravite: "", etat: "" }, 1, 4);

    // Assert
    expect(page).toEqual({ alertes: [], page: 1, totalPages: 1, total: 0, sites: [], indisponibles: [] });
  });

  it("transmet les filtres, ignore un type inconnu et lit chaque alerte", async () => {
    // Act
    const page = await new PilotageGatewayHttp(client()).alertes({ siteId: "s", type: "DATE_LIMITE", gravite: "CRITIQUE", etat: "VUE" }, 2, 20);

    // Assert
    expect(page.alertes).toHaveLength(2);
    expect(page.alertes[0]).toEqual({ cle: ALERTE.cle, type: "DATE_LIMITE", gravite: "CRITIQUE", etat: "VUE", siteId: "s", nomSite: "Camp",
      objetId: "l", nomObjet: "Farine", echeance: "2026-12-04", facteurs: [{ code: "PEREMPTION", valeur: "2026-12-04" }], ecran: "LOTS" });
    expect(page.alertes[1]).toMatchObject({ gravite: "INFORMATION", etat: "NOUVELLE", nomSite: "", nomObjet: "", facteurs: [], ecran: "INVENTAIRE" });
    expect(page).toMatchObject({ page: 2, totalPages: 3, total: 41, sites: [{ id: "s", nom: "" }], indisponibles: ["SURPLUS"] });
  });

  it("accuse une alerte vue sans motif", async () => {
    // Arrange
    const http = client();

    // Act
    await new PilotageGatewayHttp(http).accuser({ cle: "c", siteId: "s", etat: "VUE", motif: " " });

    // Assert
    expect(http.appels[0]?.corps).toEqual({ cle: "c", siteId: "s", etat: "VUE" });
  });

  it("accuse une alerte traitée avec son motif", async () => {
    // Arrange
    const http = client();

    // Act
    await new PilotageGatewayHttp(http).accuser({ cle: "c", siteId: "s", etat: "TRAITEE", motif: "Jeté" });

    // Assert
    expect(http.appels[0]?.corps).toEqual({ cle: "c", siteId: "s", etat: "TRAITEE", motif: "Jeté" });
  });

  it("lit les paramètres en ne gardant que les types connus", async () => {
    // Act
    const parametres = await new PilotageGatewayHttp(client()).parametresAlertes();

    // Assert
    expect(parametres.version).toBe(2);
    expect(parametres.reglages.map((reglage) => [reglage.type, reglage.unite])).toEqual([["ECART", "POURCENTAGE"], ["SURPLUS", "JOURS"]]);
    expect(parametres.niveaux).toEqual([{ denreeId: "d", nomDenree: null, uniteId: null, siteId: "s", quantite: 2 }]);
  });

  it("remplace les paramètres sur la version lue, les nombres illisibles envoyés nuls", async () => {
    // Arrange
    const http = client();

    // Act
    await new PilotageGatewayHttp(http).remplacerParametresAlertes({ reglages: [{ type: "ECART", actif: false, seuil: "12" }],
      niveaux: [{ denreeId: "d", siteId: null, quantite: "2,5" }, { denreeId: "e", siteId: "s", quantite: "beaucoup" }] }, 2);

    // Assert
    expect(http.appels[0]).toEqual({ chemin: "PUT /api/v1/pilotage/alertes/parametres", version: 2, corps: {
      reglages: [{ type: "ECART", actif: false, seuil: 12 }],
      niveaux: [{ denreeId: "d", siteId: null, quantite: 2.5 }, { denreeId: "e", siteId: "s", quantite: null }] } });
  });

  it("propose les denrées d'un texte", async () => {
    // Act
    const denrees = await new PilotageGatewayHttp(client()).denreesAlertes("far");

    // Assert
    expect(denrees).toEqual([{ id: "d", nom: "Farine", uniteId: "kg" }, { id: "e", nom: "", uniteId: null }]);
  });
});
