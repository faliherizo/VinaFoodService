import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { InventaireGatewayHttp } from "./InventaireGatewayHttp";

const LOT = { id: "l", denreeId: "d", code: "FAR", nom: "Farine", uniteId: "kg", numero: "L-1", quantiteRestante: 4, peremption: "2026-12-05",
  congeleLe: null, lieu: { id: "c", nom: "Congélateur" }, echeance: "PROCHE" };
const CONGELATION = { id: "g", produit: { type: "SURPLUS", nom: "Pâté", surplusId: "s" }, quantite: 8, restante: 5, congeleLe: "2026-12-03",
  duree: { id: "d3", code: "P3M" }, emplacement: { lieuId: "c", nomLieu: "Congélateur" }, utiliserAuPlusTard: "2027-03-03",
  enregistreLe: "2026-12-03T14:00:00Z" };
const SAISIE_CONGELATION = { produit: "surplus" as const, surplusId: "s", denreeId: "d", lotId: "l", quantite: "4,5", uniteId: "kg",
  congeleLe: "2026-12-03", dureeId: "d3", lieuId: "c", precision: "  tablette 3 " };

function gateway() {
  const http = new ClientHttpFactice({
    "/api/v1/inventaire/parametres": () => ({ seuilEcart: 10, comptageAveugle: true, delaiEcheanceJours: 7, version: 2 }),
    "PUT /api/v1/inventaire/parametres": () => undefined,
    "/api/v1/inventaire/sites/s/lots?aEcheance=true&page=1&taille=20": () => ({ elements: [LOT], page: 1, totalPages: 1 }),
    "/api/v1/inventaire/sites/s/lots?numero=l-26&page=2&taille=20": () => ({ elements: [{ id: "m", denreeId: "d", uniteId: "kg", quantiteRestante: 1,
      echeance: "INCONNUE" }], page: 2, totalPages: 2 }),
    "/api/v1/inventaire/sites/s/lots": () => ({ id: "l-nouveau" }),
    "/api/v1/inventaire/sites/s/references-congelation": () => ({ lieux: [{ id: "c", code: "C-1", nom: "Congélateur" }],
      durees: [{ id: "d3", code: "P3M" }], surplus: null }),
    "/api/v1/inventaire/sites/s/congelations?tout=true&page=1&taille=20": () => ({ elements: [CONGELATION,
      { ...CONGELATION, id: "h", produit: { type: "DENREE", nom: "Bœuf", denreeId: "b", lotId: "l", numeroLot: "L-1" }, uniteId: "kg",
        emplacement: { lieuId: "c", nomLieu: "Congélateur", precision: "bac" }, echeance: "DEPASSEE", auteur: "Marc" }], page: 1, totalPages: 1 }),
    "/api/v1/inventaire/sites/s/congelations?page=1&taille=20": () => ({ elements: [], page: 1, totalPages: 1 }),
    "/api/v1/inventaire/sites/s/congelations": () => ({ id: "g-nouveau" }),
    "/api/v1/inventaire/congelations/g%2F1/retraits": () => undefined,
  });
  return { http, inventaire: new InventaireGatewayHttp(http) };
}

describe("InventaireGatewayHttp — lots et congélation (VF-12)", () => {
  it("lit le délai d'échéance avec les paramètres et ne l'envoie que s'il est saisi", async () => {
    // Arrange
    const { http, inventaire } = gateway();

    // Act
    const parametres = await inventaire.lireParametres();

    // Assert
    expect(parametres).toEqual({ seuilEcart: 10, comptageAveugle: true, delaiEcheanceJours: 7, version: 2 });
    await inventaire.remplacerParametres({ seuilEcart: "10", comptageAveugle: true, delaiEcheanceJours: " 14 " }, 2);
    expect(http.appels.at(-1)?.corps).toEqual({ seuilEcart: 10, comptageAveugle: true, delaiEcheanceJours: 14 });
  });

  it("liste les lots à échéance, puis une page d'un numéro de lot cherché sans détail facultatif ni échéance connue", async () => {
    // Arrange
    const { inventaire } = gateway();

    // Act
    const aEcheance = await inventaire.listerLots("s", { aEcheance: true, numero: "" }, 1);

    // Assert
    expect(aEcheance.elements).toEqual([{ ...LOT, lieu: { id: "c", nom: "Congélateur" } }]);
    expect((await inventaire.listerLots("s", { aEcheance: false, numero: "  l-26 " }, 2)).elements).toEqual([{ id: "m", denreeId: "d", code: "", nom: "", uniteId: "kg",
      numero: null, quantiteRestante: 1, peremption: null, congeleLe: null, lieu: null, echeance: null }]);
  });

  it("inscrit un lot, champs vides envoyés à null", async () => {
    // Arrange
    const { http, inventaire } = gateway();

    // Act
    const id = await inventaire.inscrireLot("s", { denreeId: "d", quantite: "2,5", uniteId: "kg", peremption: "2026-12-20", numero: " ",
      lieuId: "" });

    // Assert
    expect(id).toBe("l-nouveau");
    expect(http.appels.at(-1)?.corps).toEqual({ denreeId: "d", quantite: 2.5, uniteId: "kg", peremption: "2026-12-20", numero: null,
      lieuId: null });
  });

  it("lit les références de la congélation, listes absentes rendues vides", async () => {
    // Arrange
    const { inventaire } = gateway();

    // Act
    const references = await inventaire.lireReferencesCongelation("s");

    // Assert
    expect(references).toEqual({ lieux: [{ id: "c", code: "C-1", nom: "Congélateur" }],
      durees: [{ id: "d3", code: "P3M", libelles: {}, estEnVigueur: true }], surplus: [] });
  });

  it("liste tout le registre, puis seulement ce qui reste au congélateur", async () => {
    // Arrange
    const { inventaire } = gateway();

    // Act
    const tout = await inventaire.listerCongelations("s", true, 1);

    // Assert
    expect(tout.elements[0]).toEqual({ ...CONGELATION, produit: { type: "SURPLUS", nom: "Pâté", denreeId: null, lotId: null, numeroLot: null,
      surplusId: "s" }, uniteId: null, emplacement: { lieuId: "c", nomLieu: "Congélateur", precision: null }, echeance: null, auteur: null });
    expect(tout.elements[1]?.produit).toEqual({ type: "DENREE", nom: "Bœuf", denreeId: "b", lotId: "l", numeroLot: "L-1", surplusId: null });
    expect(tout.elements[1]?.echeance).toBe("DEPASSEE");
    expect(tout.elements[1]?.emplacement.precision).toBe("bac");
    expect((await inventaire.listerCongelations("s", false, 1)).elements).toEqual([]);
  });

  it("congèle un surplus en portions, sans denrée, lot ni unité", async () => {
    // Arrange
    const { http, inventaire } = gateway();

    // Act
    const id = await inventaire.congeler("s", SAISIE_CONGELATION);

    // Assert
    expect(id).toBe("g-nouveau");
    expect(http.appels.at(-1)?.corps).toEqual({ surplusId: "s", denreeId: null, lotId: null, quantite: 4.5, uniteId: null,
      congeleLe: "2026-12-03", dureeId: "d3", lieuId: "c", precision: "tablette 3" });
  });

  it("congèle une denrée d'un lot dans son unité, puis du stock hors lot", async () => {
    // Arrange
    const { http, inventaire } = gateway();

    // Act
    await inventaire.congeler("s", { ...SAISIE_CONGELATION, produit: "denree", precision: "" });

    // Assert
    expect(http.appels.at(-1)?.corps).toEqual({ surplusId: null, denreeId: "d", lotId: "l", quantite: 4.5, uniteId: "kg",
      congeleLe: "2026-12-03", dureeId: "d3", lieuId: "c", precision: null });
    await inventaire.congeler("s", { ...SAISIE_CONGELATION, produit: "denree", lotId: "", congeleLe: "" });
    expect(http.appels.at(-1)?.corps).toMatchObject({ lotId: null, congeleLe: null });
  });

  it("retire des portions d'une congélation, identifiant encodé", async () => {
    // Arrange
    const { http, inventaire } = gateway();

    // Act
    await inventaire.retirerCongelation("g/1", "2,5");

    // Assert
    expect(http.appels).toEqual([{ chemin: "/api/v1/inventaire/congelations/g%2F1/retraits", corps: { quantite: 2.5 } }]);
  });
});
