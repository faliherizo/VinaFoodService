import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { PilotageGatewayHttp } from "./PilotageGatewayHttp";

const ANOMALIE = { cle: "ECART_HORS_NORME|s|2026-12-03|d", type: "ECART_HORS_NORME", gravite: "AVERTISSEMENT", etat: "PRISE_EN_CHARGE",
  site: { id: "s", nom: "Camp" }, objet: { nature: "PRESENCE", cle: "s|2026-12-03|d", nom: "Dîner" }, jour: "2026-12-03",
  facteurs: [{ code: "VALEUR", valeur: "310" }], faussees: ["PREVISION_PRESENCES"], lien: { ecran: "PRODUCTION", siteId: "s", jour: "2026-12-03" } };

function client() {
  return new ClientHttpFactice({
    "/api/v1/pilotage/anomalies?page=1&taille=20": () => ({ anomalies: { page: 1, totalPages: 1, total: 0 }, depuis: "2026-11-21", aExaminer: 0 }),
    "/api/v1/pilotage/anomalies?siteId=s&type=ECART_HORS_NORME&etat=PRISE_EN_CHARGE&depuis=2026-11-30&page=2&taille=20": () => ({
      anomalies: { elements: [ANOMALIE, { ...ANOMALIE, type: "METEO" }, { ...ANOMALIE, cle: "x", gravite: "?", etat: "?",
        site: { id: "s", nom: null }, objet: { nature: "PRESENCE", cle: "k", nom: null }, facteurs: undefined, faussees: undefined,
        lien: { ecran: "?", siteId: "s", jour: "2026-12-03" } }], page: 2, totalPages: 3, total: 41 },
      depuis: "2026-11-30", aExaminer: 7, sites: [{ id: "s", nom: null }], indisponibles: ["presences-hors-norme"] }),
    "/api/v1/pilotage/anomalies/traitements": () => undefined,
    "/api/v1/pilotage/anomalies/export.csv": () => "Gravité;Type",
    "/api/v1/pilotage/anomalies/export.csv?siteId=s&type=ECART_HORS_NORME&depuis=2026-11-30": () => "Gravité;Type;État",
    "/api/v1/pilotage/anomalies/parametres": () => ({ version: 4, reglages: [
      { type: "CORRECTIONS_REPETEES", actif: true, seuil: { valeur: 3, unite: "CORRECTIONS", minimum: 2, maximum: 20, parDefaut: 3 },
        fenetre: { valeur: 24, unite: "HEURES", minimum: 1, maximum: 168, parDefaut: 24 } },
      { type: "METEO", actif: true, seuil: { valeur: 1, unite: "JOURS", minimum: 0, maximum: 9, parDefaut: 1 },
        fenetre: { valeur: 0, unite: "SANS_OBJET", minimum: 0, maximum: 0, parDefaut: 0 } },
      { type: "PRIX_RECU_HORS_INTERVALLE", actif: false, seuil: { valeur: 10, unite: "LUNES", minimum: 1, maximum: 100, parDefaut: 10 },
        fenetre: { valeur: 0, unite: "SANS_OBJET", minimum: 0, maximum: 0, parDefaut: 0 } }] }),
    "PUT /api/v1/pilotage/anomalies/parametres": () => undefined,
  });
}

describe("PilotageGatewayHttp — anomalies", () => {
  it("demande une page sans filtre et rend une page vide", async () => {
    // Act
    const page = await new PilotageGatewayHttp(client()).anomalies({ siteId: "", type: "", etat: "", depuis: "" }, 1, 20);

    // Assert
    expect(page).toEqual({ anomalies: [], page: 1, totalPages: 1, total: 0, depuis: "2026-11-21", aExaminer: 0, sites: [], indisponibles: [] });
  });

  it("transmet les filtres, écarte un type inconnu et lit chaque anomalie", async () => {
    // Act
    const page = await new PilotageGatewayHttp(client()).anomalies({ siteId: "s", type: "ECART_HORS_NORME", etat: "PRISE_EN_CHARGE",
      depuis: "2026-11-30" }, 2, 20);

    // Assert
    expect(page.anomalies).toEqual([
      { cle: ANOMALIE.cle, type: "ECART_HORS_NORME", gravite: "AVERTISSEMENT", etat: "PRISE_EN_CHARGE", siteId: "s", nomSite: "Camp",
        cleObjet: "s|2026-12-03|d", nomObjet: "Dîner", jour: "2026-12-03", facteurs: [{ code: "VALEUR", valeur: "310" }],
        faussees: ["PREVISION_PRESENCES"], ecran: "PRODUCTION" },
      { cle: "x", type: "ECART_HORS_NORME", gravite: "INFORMATION", etat: "A_EXAMINER", siteId: "s", nomSite: "", cleObjet: "k", nomObjet: "k",
        jour: "2026-12-03", facteurs: [], faussees: [], ecran: "PRESENCES" },
    ]);
    expect(page).toMatchObject({ page: 2, totalPages: 3, total: 41, depuis: "2026-11-30", aExaminer: 7, sites: [{ id: "s", nom: "" }],
      indisponibles: ["presences-hors-norme"] });
  });

  it("exporte les anomalies avec les filtres non vides, sans page ni taille", async () => {
    // Arrange
    const http = client();
    const gateway = new PilotageGatewayHttp(http);

    // Act
    const fichier = await gateway.exporterAnomalies({ siteId: "s", type: "ECART_HORS_NORME", etat: "", depuis: "2026-11-30" });

    // Assert
    expect(await fichier.contenu.text()).toBe("Gravité;Type;État");
  });

  it("exporte toutes les anomalies ouvertes sans paramètre quand aucun filtre n'est choisi", async () => {
    // Arrange
    const gateway = new PilotageGatewayHttp(client());

    // Act
    const fichier = await gateway.exporterAnomalies({ siteId: "", type: "", etat: "", depuis: "" });

    // Assert
    expect(await fichier.contenu.text()).toBe("Gravité;Type");
  });

  it("envoie une décision et omet un motif vide", async () => {
    // Arrange
    const http = client();
    const gateway = new PilotageGatewayHttp(http);

    // Act
    await gateway.traiterAnomalie({ cle: "c", siteId: "s", decision: "PRISE_EN_CHARGE", motif: "  " });

    // Assert
    expect(http.appels).toEqual([{ chemin: "/api/v1/pilotage/anomalies/traitements", corps: { cle: "c", siteId: "s", decision: "PRISE_EN_CHARGE" } }]);
  });

  it("envoie le motif d'une exclusion", async () => {
    // Arrange
    const http = client();

    // Act
    await new PilotageGatewayHttp(http).traiterAnomalie({ cle: "c", siteId: "s", decision: "EXCLUE", motif: "Forage" });

    // Assert
    expect(http.appels[0]?.corps).toEqual({ cle: "c", siteId: "s", decision: "EXCLUE", motif: "Forage" });
  });

  it("lit les paramètres, écarte un type inconnu et ramène une unité inconnue à « sans objet »", async () => {
    // Act
    const parametres = await new PilotageGatewayHttp(client()).parametresAnomalies();

    // Assert
    expect(parametres).toEqual({ version: 4, reglages: [
      { type: "CORRECTIONS_REPETEES", actif: true, seuil: { valeur: 3, unite: "CORRECTIONS", minimum: 2, maximum: 20, parDefaut: 3 },
        fenetre: { valeur: 24, unite: "HEURES", minimum: 1, maximum: 168, parDefaut: 24 } },
      { type: "PRIX_RECU_HORS_INTERVALLE", actif: false, seuil: { valeur: 10, unite: "SANS_OBJET", minimum: 1, maximum: 100, parDefaut: 10 },
        fenetre: { valeur: 0, unite: "SANS_OBJET", minimum: 0, maximum: 0, parDefaut: 0 } }] });
  });

  it("lit des paramètres sans réglage", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/pilotage/anomalies/parametres": () => ({ version: 0 }) });

    // Act
    const parametres = await new PilotageGatewayHttp(http).parametresAnomalies();

    // Assert
    expect(parametres).toEqual({ version: 0, reglages: [] });
  });

  it("remplace les paramètres sur la version lue : nombres convertis, fenêtre vide à 0, illisible nulle", async () => {
    // Arrange
    const http = client();

    // Act
    await new PilotageGatewayHttp(http).remplacerParametresAnomalies({ reglages: [
      { type: "CORRECTIONS_REPETEES", actif: true, seuil: "4", fenetre: "beaucoup" },
      { type: "PRIX_RECU_HORS_INTERVALLE", actif: false, seuil: "12", fenetre: " " }] }, 4);

    // Assert
    expect(http.appels[0]).toEqual({ chemin: "PUT /api/v1/pilotage/anomalies/parametres", version: 4, corps: { reglages: [
      { type: "CORRECTIONS_REPETEES", actif: true, seuil: 4, fenetre: null },
      { type: "PRIX_RECU_HORS_INTERVALLE", actif: false, seuil: 12, fenetre: 0 }] } });
  });
});
