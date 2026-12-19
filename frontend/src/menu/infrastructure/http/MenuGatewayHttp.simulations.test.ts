import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import type { DemandeSimulation } from "../../domaine/modele/Simulation";
import { variationVierge } from "../../domaine/regle/simulation";
import { MenuGatewayHttp } from "./MenuGatewayHttp";

const CYCLE = "/api/v1/menu/cycles/c%2F1";
const RESUME = { id: "s1", nom: "Arrivée", du: "2026-12-14", jours: 7, variations: 1, creePar: "conseillere", creeLe: "2026-12-06T14:00:00Z" };
const SIMULATION = { cycleId: "c/1", version: 2, etat: "BROUILLON", modifiable: true, du: "2026-12-14", au: "2026-12-20", jours: 7,
  calculeLe: "2026-12-06T14:00:00Z", montantsVisibles: true,
  partiels: { coutReference: false, coutScenario: true, achatsReference: false, achatsScenario: false }, scenario: RESUME,
  indicateurs: [{ code: "COUVERTS", reference: 30, scenario: 70, ecart: 40, effets: [{ rang: 1, nature: "presences", effet: 40 }] },
    { code: "PORTIONS", reference: 30, scenario: 70, ecart: 40 }],
  mets: [{ recetteId: "m1", nom: "Sauté", reference: 30, scenario: 70 }, { recetteId: "m2", reference: 0, scenario: 0 }],
  denrees: [{ denreeId: "d1", nom: "Poulet", stock: 2, besoinReference: 6, besoinScenario: 14, achatReference: 4, achatScenario: 12 },
    { denreeId: "d2", stock: 0, besoinReference: 0, besoinScenario: 1, achatReference: 0, achatScenario: 1 }],
  variations: [{ rang: 1, nature: "presences", repasTouches: 14, mode: "ABSOLU", valeur: 40, contingentId: "k1" }],
  facteurs: [{ code: "horizonJours", valeur: "7" }], contingents: [{ id: "k1", nom: "Équipe A" }] };
const DEMANDE: DemandeSimulation = { cycleId: "c/1", date: "2026-12-14", horizonJours: " 7 ", variations: [
  { ...variationVierge("v1", "presences"), valeur: " 40 ", contingentId: " k1 " },
  { ...variationVierge("v2", "remplacement"), remplaceId: "m1", proposeId: " m3 " },
  { ...variationVierge("v3", "prix"), denreeId: "d1", valeur: "12,5" },
  { ...variationVierge("v4", "part"), metsId: "m1", valeur: "" }] };

function gateway() {
  const http = new ClientHttpFactice({
    [`${CYCLE}/simulations/calcul`]: () => ({ ...SIMULATION, scenario: null, indicateurs: null, mets: null, denrees: null, variations: null,
      facteurs: null, contingents: null }),
    [`${CYCLE}/simulations`]: () => ({ id: "s9" }),
    [`${CYCLE}/simulations?page=2&taille=10`]: () => ({ page: 2, taille: 10, total: 11, totalPages: 2, elements: [RESUME] }),
    [`${CYCLE}/simulations/s%2F1`]: () => SIMULATION,
    [`${CYCLE}/simulations/comparaison?ids=s1%2Cs2`]: () => ({ simulations: [SIMULATION, SIMULATION] }),
    [`${CYCLE}/simulations/comparaison?ids=s1%2Cs3`]: () => ({}),
    [`${CYCLE}/simulations/s1/application`]: () => ({ version: 3 }),
  });
  return { http, menu: new MenuGatewayHttp(http) };
}

describe("MenuGatewayHttp — simulation de scénarios (VF-20)", () => {
  it("envoie chaque variation avec les seuls champs de sa nature, nombres nettoyés", async () => {
    // Arrange
    const { http, menu } = gateway();

    // Act
    await menu.simuler(DEMANDE);

    // Assert
    const vide = { jour: null, typeRepasId: null, remplaceId: null, proposeId: null, mode: null, valeur: null, contingentId: null, denreeId: null,
      metsId: null };
    expect(http.appels).toEqual([{ chemin: `${CYCLE}/simulations/calcul`, corps: { date: "2026-12-14", horizonJours: 7, variations: [
      { ...vide, nature: "presences", mode: "ABSOLU", valeur: 40, contingentId: "k1" },
      { ...vide, nature: "remplacement", remplaceId: "m1", proposeId: "m3" },
      { ...vide, nature: "prix", denreeId: "d1", valeur: 12.5 },
      { ...vide, nature: "part", metsId: "m1" }] } }]);
  });

  it("lit une simulation libre aux listes absentes comme des listes vides", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const simulation = await menu.simuler({ cycleId: "c/1", date: "", horizonJours: "", variations: [] });

    // Assert
    expect(simulation).toMatchObject({ scenario: null, indicateurs: [], mets: [], denrees: [], variations: [], facteurs: [], contingents: [],
      partiels: { coutScenario: true } });
  });

  it("enregistre un scénario nommé et rend son identifiant", async () => {
    // Arrange
    const { http, menu } = gateway();

    // Act
    const id = await menu.enregistrerScenario({ nom: "Arrivée", demande: { ...DEMANDE, date: "", variations: [] } });

    // Assert
    expect(id).toBe("s9");
    expect(http.appels[0]?.corps).toEqual({ nom: "Arrivée", date: null, horizonJours: 7, variations: [] });
  });

  it("lit une page de scénarios", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const page = await menu.listerScenarios("c/1", 2);

    // Assert
    expect(page).toEqual({ elements: [RESUME], page: 2, totalPages: 2 });
  });

  it("relit un scénario recalculé, champs facultatifs absents compris", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const simulation = await menu.lireScenario("c/1", "s/1");

    // Assert
    expect(simulation.scenario).toEqual(RESUME);
    expect(simulation.indicateurs[1]).toEqual({ code: "PORTIONS", reference: 30, scenario: 70, ecart: 40, effets: [] });
    expect(simulation.mets[1]).toEqual({ recetteId: "m2", nom: null, reference: 0, scenario: 0 });
    expect(simulation.denrees[1]).toMatchObject({ denreeId: "d2", nom: null });
    expect(simulation.variations[0]).toEqual({ rang: 1, nature: "presences", repasTouches: 14, mode: "ABSOLU", valeur: 40, contingentId: "k1",
      remplaceId: null, proposeId: null, denreeId: null, metsId: null });
    expect(simulation.contingents).toEqual([{ id: "k1", nom: "Équipe A" }]);
  });

  it("compare des scénarios, liste absente comprise", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const comparaison = await menu.comparerScenarios("c/1", ["s1", "s2"]);

    // Assert
    expect(comparaison.simulations).toHaveLength(2);
    expect((await menu.comparerScenarios("c/1", ["s1", "s3"])).simulations).toEqual([]);
  });

  it("applique un scénario sur la version lue et rend la nouvelle version", async () => {
    // Arrange
    const { http, menu } = gateway();

    // Act
    const version = await menu.appliquerScenario("c/1", "s1", 2);

    // Assert
    expect(version).toBe(3);
    expect(http.appels).toEqual([{ chemin: `${CYCLE}/simulations/s1/application`, corps: undefined, version: 2 }]);
  });
});
