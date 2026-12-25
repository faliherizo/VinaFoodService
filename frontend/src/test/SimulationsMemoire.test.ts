import { describe, expect, it } from "vitest";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { DemandeSimulation } from "../menu/domaine/modele/Simulation";
import { VALIDATION_VIERGE } from "../menu/domaine/modele/Composition";
import { LIGNEE_PREMIERE, type Cycle } from "../menu/domaine/modele/Cycle";
import { SimulationsMemoire } from "./SimulationsMemoire";

const CYCLE: Cycle = { id: "c", lignee: LIGNEE_PREMIERE, siteId: "s", nom: "Hiver", dureeJours: 7, debut: "2026-12-07", etat: "BROUILLON", exceptions: [], version: 2,
  validation: VALIDATION_VIERGE, repas: [] };
const DEMANDE: DemandeSimulation = { cycleId: "c", date: "", horizonJours: "7", variations: [] };

async function refus(promesse: Promise<unknown>): Promise<ErreurApi> {
  const erreur: unknown = await promesse.then(() => null, (raison: unknown) => raison);
  if (!(erreur instanceof ErreurApi)) throw new Error("ErreurApi attendue");
  return erreur;
}

function memoire(depart: Cycle = CYCLE): SimulationsMemoire {
  let cycle = depart;
  return new SimulationsMemoire({ trouver: () => cycle, remplacer: (remplace) => { cycle = remplace; } });
}

describe("SimulationsMemoire — mêmes refus que l'API (VF-20)", () => {
  it("refuse de comparer un seul scénario", async () => {
    // Arrange
    const simulations = memoire();
    const id = await simulations.enregistrerScenario({ nom: "Seul", demande: DEMANDE });

    // Act
    const erreur = await refus(simulations.comparerScenarios("c", [id]));

    // Assert
    expect(erreur.erreurDuChamp("ids")).toBe("menu.simulation.comparaison-invalide");
  });

  it("refuse d'appliquer sur une version périmée du cycle", async () => {
    // Arrange
    const simulations = memoire();
    const id = await simulations.enregistrerScenario({ nom: "Périmé", demande: DEMANDE });

    // Act
    const erreur = await refus(simulations.appliquerScenario("c", id, 1));

    // Assert
    expect([erreur.statut, erreur.code]).toEqual([409, "commun.conflit.modification-concurrente"]);
  });

  it("prend 14 jours sans horizon et refuse un horizon hors de 1 à 28", async () => {
    // Arrange
    const simulations = memoire();

    // Act
    const [simulation, erreur] = await Promise.all([simulations.simuler({ ...DEMANDE, horizonJours: " " }),
      refus(simulations.simuler({ ...DEMANDE, horizonJours: "29" }))]);

    // Assert
    expect(simulation.jours).toBe(14);
    expect(erreur.erreurDuChamp("horizonJours")).toBe("menu.recommandation.horizon-invalide");
  });

  it("ne trouve pas un scénario inconnu du cycle", async () => {
    // Act
    const erreur = await refus(memoire().lireScenario("c", "inconnu"));

    // Assert
    expect([erreur.statut, erreur.code]).toEqual([404, "menu.simulation.introuvable"]);
  });

  it("refuse d'appliquer à un cycle approuvé, puis un scénario sans remplacement", async () => {
    // Arrange
    const approuve = memoire({ ...CYCLE, etat: "APPROUVE" });
    const brouillon = memoire();
    const [premier, second] = await Promise.all([approuve.enregistrerScenario({ nom: "A", demande: DEMANDE }),
      brouillon.enregistrerScenario({ nom: "B", demande: DEMANDE })]);

    // Act
    const erreurs = await Promise.all([refus(approuve.appliquerScenario("c", premier, 2)), refus(brouillon.appliquerScenario("c", second, 2))]);

    // Assert
    expect(erreurs.map((erreur) => erreur.code)).toEqual(["menu.cycle.non-modifiable", "menu.simulation.sans-changement"]);
  });

  it("applique les remplacements aux seuls mets remplacés et augmente la version", async () => {
    // Arrange
    const simulations = memoire({ ...CYCLE, repas: [{ variantes: [], recommandes: [], jour: 1, typeRepasId: "t", choix: [
      { id: "m-a", nom: "A", typePlatId: null, estActif: true }, { id: "m-b", nom: "B", typePlatId: null, estActif: true }] }] });
    const id = await simulations.enregistrerScenario({ nom: "Remplacer A", demande: { ...DEMANDE, variations: [{ cle: "v", nature: "remplacement",
      mode: "ABSOLU", valeur: "", contingentId: "", remplaceId: "m-a", proposeId: "m-c", denreeId: "", metsId: "" }] } });

    // Act
    const version = await simulations.appliquerScenario("c", id, 2);

    // Assert
    expect(version).toBe(3);
    expect((await simulations.simuler(DEMANDE)).mets.map((mets) => mets.recetteId)).toEqual(["m-c"]);
  });
});
