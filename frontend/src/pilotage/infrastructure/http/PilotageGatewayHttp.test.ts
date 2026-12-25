import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import type { ParametresRapport } from "../../domaine/modele/Rapport";
import { PilotageGatewayHttp } from "./PilotageGatewayHttp";

const RAPPORT = "/api/v1/pilotage/rapports/couts";
const PARAMETRES: ParametresRapport = { rapport: "SERVI", periodicite: "MENSUELLE", periodeA: "2026-10-01", periodeB: "2026-11-01",
  axe: "SITE", siteId: "" };
const LIGNE = { cle: "s", libelle: "Camp", montantA: 100, montantB: 110, ecart: 10, ecartPourcentage: 10, quantiteA: 10, quantiteB: 10,
  coutUnitaireA: 10, coutUnitaireB: 11, ecartMoyenne: 0, partielA: false, partielB: true,
  attribution: { prix: 6, ingredients: 1, recettes: 3 } };
const TOTAL = { ...LIGNE, cle: null, libelle: null, attribution: null };
const EXPLICATION = { methode: "SEQUENTIELLE", dateReferenceA: "2026-10-31", dateReferenceB: "2026-11-30", metsNonChiffres: 1,
  pertesNonValorisees: 0 };

function gateway() {
  const http = new ClientHttpFactice({
    "/api/v1/pilotage/references": () => ({ sites: [{ id: "s", nom: "Camp" }, { id: "t", nom: null }], organisationEntiere: false,
      rapports: ["SERVI", "AUTRE"], periodicites: ["MENSUELLE"], axes: ["SITE", "ORGANISATION"] }),
    [`${RAPPORT}?rapport=SERVI&periodicite=MENSUELLE&periodeA=2026-10-01&periodeB=2026-11-01&axe=SITE&page=2&taille=20`]: () => ({
      rapport: "SERVI", periodicite: "MENSUELLE", axe: "SITE", periodeA: { debut: "2026-10-01", fin: "2026-10-31" },
      periodeB: { debut: "2026-11-01", fin: "2026-11-30" }, total: TOTAL,
      lignes: { elements: [LIGNE], page: 2, taille: 20, total: 41 }, explication: EXPLICATION }),
    [`${RAPPORT}?rapport=PERTES&periodicite=ANNUELLE&periodeA=2021-01-01&axe=MENU&siteId=s&page=1&taille=20`]: () => ({
      rapport: "PERTES", periodicite: "ANNUELLE", axe: "MENU", periodeA: { debut: "2021-01-01", fin: "2021-12-31" }, periodeB: null,
      total: TOTAL, lignes: { page: 1, taille: 20, total: 0, totalPages: 0 }, explication: { ...EXPLICATION, dateReferenceB: null,
        joursPresencesPrevues: 4 } }),
    [`${RAPPORT}/evolution?rapport=SERVI&periodicite=MENSUELLE&jusquAu=2026-11-01&nombre=6`]: () => ({ rapport: "SERVI",
      periodicite: "MENSUELLE", points: [{ debut: "2026-11-01", fin: "2026-11-30", montant: 110, quantite: 10, coutUnitaire: 11,
        partiel: false }] }),
    [`${RAPPORT}/evolution?rapport=PERTES&periodicite=ANNUELLE&jusquAu=2021-01-01&nombre=2&siteId=s`]: () => ({ rapport: "INCONNU",
      periodicite: "INCONNUE" }),
    [`${RAPPORT}/export.csv?rapport=SERVI&periodicite=MENSUELLE&periodeA=2026-10-01&periodeB=2026-11-01&axe=SITE`]: () => "a,b",
  });
  return { http, pilotage: new PilotageGatewayHttp(http) };
}

describe("PilotageGatewayHttp", () => {
  it("lit les références et ne propose que les choix connus, sans l'organisation à qui ne lit pas tout le tenant", async () => {
    // Arrange
    const { pilotage } = gateway();

    // Act
    const references = await pilotage.references();

    // Assert
    expect(references).toEqual({ sites: [{ id: "s", nom: "Camp" }, { id: "t", nom: "" }], organisationEntiere: false,
      rapports: ["SERVI"], periodicites: ["MENSUELLE"], axes: ["SITE"], axesParRapport: { SERVI: ["SITE"], PERTES: ["SITE"],
        ACHATS: ["SITE"], VALEUR_INVENTAIRE: ["SITE"], COUT_CONVIVE: ["SITE"] } });
  });

  it("lit une page du rapport comparé, ses facteurs et le nombre de pages déduit du total", async () => {
    // Arrange
    const { pilotage } = gateway();

    // Act
    const rapport = await pilotage.rapport(PARAMETRES, 2);

    // Assert
    expect(rapport.periodeB).toEqual({ debut: "2026-11-01", fin: "2026-11-30" });
    expect(rapport.lignes).toEqual({ elements: [LIGNE], page: 2, totalPages: 3 });
    expect(rapport.total.attribution).toBeNull();
    expect(rapport.explication).toEqual({ ...EXPLICATION, repasExclus: 0, joursPresencesPrevues: 0, tranches: 0 });
  });

  it("lit un rapport sans comparaison ni ligne, filtré sur un site", async () => {
    // Arrange
    const { pilotage } = gateway();

    // Act
    const rapport = await pilotage.rapport({ ...PARAMETRES, rapport: "PERTES", periodicite: "ANNUELLE", periodeA: "2021-01-01",
      periodeB: "", axe: "MENU", siteId: "s" }, 1);

    // Assert
    expect(rapport.rapport).toBe("PERTES");
    expect(rapport.periodeB).toBeNull();
    expect(rapport.lignes).toEqual({ elements: [], page: 1, totalPages: 0 });
    expect(rapport.explication.joursPresencesPrevues).toBe(4);
  });

  it("lit l'évolution de tous les sites", async () => {
    // Arrange
    const { pilotage } = gateway();

    // Act
    const evolution = await pilotage.evolution(PARAMETRES, "2026-11-01", 6);

    // Assert
    expect(evolution.points).toEqual([{ debut: "2026-11-01", fin: "2026-11-30", montant: 110, quantite: 10, coutUnitaire: 11,
      partiel: false }]);
  });

  it("lit l'évolution d'un site et tolère des valeurs inconnues", async () => {
    // Arrange
    const { pilotage } = gateway();

    // Act
    const evolution = await pilotage.evolution({ ...PARAMETRES, rapport: "PERTES", periodicite: "ANNUELLE", siteId: "s" }, "2021-01-01", 2);

    // Assert
    expect(evolution).toEqual({ rapport: "SERVI", periodicite: "MENSUELLE", points: [] });
  });

  it("télécharge l'export dans le format demandé, avec les paramètres du rapport", async () => {
    // Arrange
    const { pilotage } = gateway();

    // Act
    const fichier = await pilotage.exporter(PARAMETRES, "csv");

    // Assert
    expect(await fichier.contenu.text()).toBe("a,b");
  });

  it("lit une organisation entière avec son axe", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/pilotage/references": () => ({ organisationEntiere: true, axes: ["ORGANISATION"] }) });

    // Act
    const references = await new PilotageGatewayHttp(http).references();

    // Assert
    expect(references).toMatchObject({ sites: [], organisationEntiere: true, rapports: [], periodicites: [], axes: ["ORGANISATION"] });
  });

  it("retient les axes publiés pour chaque rapport, connus et offerts seulement (VF-51)", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/pilotage/references": () => ({ organisationEntiere: false,
      rapports: ["ACHATS", "COUT_CONVIVE"], axes: ["SITE", "FOURNISSEUR", "FAMILLE", "ORGANISATION"],
      axesParRapport: { ACHATS: ["FOURNISSEUR", "AUTRE", "ORGANISATION", "SITE"], COUT_CONVIVE: ["SITE"] } }) });

    // Act
    const references = await new PilotageGatewayHttp(http).references();

    // Assert
    expect(references.rapports).toEqual(["ACHATS", "COUT_CONVIVE"]);
    expect(references.axesParRapport.ACHATS).toEqual(["SITE", "FOURNISSEUR"]);
    expect(references.axesParRapport.COUT_CONVIVE).toEqual(["SITE"]);
    expect(references.axesParRapport.SERVI).toEqual([]);
  });
});
