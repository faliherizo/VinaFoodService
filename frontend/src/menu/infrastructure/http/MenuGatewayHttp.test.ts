import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { VALIDATION_VIERGE } from "../../domaine/modele/Composition";
import { LIGNEE_PREMIERE } from "../../domaine/modele/Cycle";
import { MenuGatewayHttp } from "./MenuGatewayHttp";

const RESUME = { id: "c/1", siteId: "s", nom: "Cycle hiver", dureeJours: 14, debut: "2027-01-04", etat: "BROUILLON" };
const JOURNEE = { id: "j", code: "BAR_A_PATES", libelles: { "fr-CA": "Bar à pâtes" }, estEnVigueur: true };

function gateway() {
  const http = new ClientHttpFactice({
    "/api/v1/installations": () => [{ id: "s", code: "CAMP", nom: "Camp", estActive: false }],
    "/api/v1/menu/journees-thematiques": () => [JOURNEE],
    "/api/v1/menu/calage?siteId=s&debut=2027-01-04": () => ({ sejourLePlusLong: 10, dureeProposee: 14,
      rotations: [{ contingentId: "a", nom: "Équipe A", joursPresents: 10, joursAbsents: 4 }] }),
    "/api/v1/menu/calage?siteId=s&debut=2027-02-01": () => ({}),
    "/api/v1/menu/cycles?page=2&taille=10": () => ({ elements: [RESUME], page: 2, taille: 10, total: 11, totalPages: 2 }),
    "/api/v1/menu/cycles?siteId=s&page=1&taille=10": () => ({ elements: [], page: 1, taille: 10, total: 0, totalPages: 0 }),
    "/api/v1/menu/cycles": () => ({ id: "nouveau" }),
    "/api/v1/menu/cycles/c%2F1": () => ({ ...RESUME, exceptions: [{ jour: 5, journeeThematiqueId: "j" }, { jour: 2, journeeThematiqueId: "j" }] }),
    "/api/v1/menu/cycles/c%2F2": () => ({ ...RESUME, id: "c/2" }),
    "/api/v1/menu/cycles/c%2F3": () => ({ ...RESUME, id: "c/3", etat: "APPROUVE", numeroVersion: 2, reglesFigeesLe: "2027-01-02T09:00:00Z",
      lignee: { numero: 2, precedenteId: "c/1", creeePar: "sujet", creeeParNom: "Marie Tremblay", creeeLe: "2027-01-01T09:00:00Z" } }),
    "/api/v1/menu/cycles/c%2F3/nouvelle-version": () => ({ id: "c/4" }),
    "/api/v1/menu/cycles/c%2F5": () => ({ ...RESUME, id: "c/5", lignee: { numero: 1 } }),
    "PUT /api/v1/menu/cycles/c%2F1/exceptions/3": () => undefined,
    "DELETE /api/v1/menu/cycles/c%2F1/exceptions/3": () => undefined,
    "/api/v1/menu/cycles/c%2F1/calendrier?du=2027-01-04&au=2027-01-31": () => ({ jours: [
      { date: "2027-01-04", jourCycle: 1, journeeThematiqueId: "j", contingents: [{ id: "a", nom: "Équipe A", effectif: 120 }], effectifPrevu: 120 },
      { date: "2027-01-03", effectifPrevu: 0 }] }),
  });
  return { http, menu: new MenuGatewayHttp(http) };
}

describe("MenuGatewayHttp", () => {
  it("lit les sites et les journées thématiques", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const [sites, journees] = await Promise.all([menu.listerSites(), menu.listerJourneesThematiques()]);

    // Assert
    expect(sites).toEqual([{ id: "s", code: "CAMP", nom: "Camp", estActif: false }]);
    expect(journees).toEqual([JOURNEE]);
  });

  it("lit la durée proposée et ses facteurs", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const calage = await menu.lireCalage("s", "2027-01-04");

    // Assert
    expect(calage).toEqual({ sejourLePlusLong: 10, dureeProposee: 14,
      rotations: [{ contingentId: "a", nom: "Équipe A", joursPresents: 10, joursAbsents: 4 }] });
  });

  it("rend un calage vide quand aucune cédule n'est en vigueur", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const calage = await menu.lireCalage("s", "2027-02-01");

    // Assert
    expect(calage).toEqual({ sejourLePlusLong: null, dureeProposee: null, rotations: [] });
  });

  it("lit une page de cycles de tous les sites, sans filtre de site", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const page = await menu.listerCycles("", 2);

    // Assert
    expect(page).toEqual({ elements: [RESUME], page: 2, totalPages: 2 });
  });

  it("filtre les cycles par site", async () => {
    // Arrange
    const { http, menu } = gateway();

    // Act
    await menu.listerCycles("s", 1);

    // Assert
    expect(http.appels[0]?.chemin).toBe("/api/v1/menu/cycles?siteId=s&page=1&taille=10");
  });

  it("crée un cycle ; les champs vides sont envoyés nuls", async () => {
    // Arrange
    const { http, menu } = gateway();

    // Act
    const id = await menu.creerCycle({ siteId: "", nom: "Cycle", debut: "", dureeJours: "" });

    // Assert
    expect(id).toBe("nouveau");
    expect(http.appels[0]?.corps).toEqual({ siteId: null, nom: "Cycle", dureeJours: null, debut: null });
  });

  it("crée un cycle avec sa durée", async () => {
    // Arrange
    const { http, menu } = gateway();

    // Act
    await menu.creerCycle({ siteId: "s", nom: "Cycle", debut: "2027-01-04", dureeJours: "14" });

    // Assert
    expect(http.appels[0]?.corps).toEqual({ siteId: "s", nom: "Cycle", dureeJours: 14, debut: "2027-01-04" });
  });

  it("lit un cycle et ses exceptions, triées par jour", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const cycle = await menu.lireCycle("c/1");

    // Assert
    expect(cycle.exceptions).toEqual([{ jour: 2, journeeThematiqueId: "j" }, { jour: 5, journeeThematiqueId: "j" }]);
  });

  it("lit un cycle sans exception", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const cycle = await menu.lireCycle("c/2");

    // Assert
    expect(cycle).toEqual({ ...RESUME, id: "c/2", exceptions: [], version: 0, repas: [], validation: VALIDATION_VIERGE, lignee: LIGNEE_PREMIERE });
  });

  it("lit la lignée d'une nouvelle version et l'instant où ses règles ont été figées", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const cycle = await menu.lireCycle("c/3");

    // Assert
    expect([cycle.lignee, cycle.validation.reglesFigeesLe]).toEqual([{ numero: 2, precedenteId: "c/1", creeePar: "sujet",
      creeeParNom: "Marie Tremblay", creeeLe: "2027-01-01T09:00:00Z", suivanteId: null }, "2027-01-02T09:00:00Z"]);
  });

  it("lit une lignée sans précédente ni auteur comme des absences", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const cycle = await menu.lireCycle("c/5");

    // Assert
    expect(cycle.lignee).toEqual(LIGNEE_PREMIERE);
  });

  it("crée une nouvelle version d'un cycle approuvé et rend son identifiant", async () => {
    // Arrange
    const { http, menu } = gateway();

    // Act
    const id = await menu.creerNouvelleVersion("c/3");

    // Assert
    expect([id, http.appels]).toEqual(["c/4", [{ chemin: "/api/v1/menu/cycles/c%2F3/nouvelle-version", corps: undefined }]]);
  });

  it("prévoit une journée d'exception par remplacement du jour", async () => {
    // Arrange
    const { http, menu } = gateway();

    // Act
    await menu.prevoirException("c/1", { jour: "3", journeeThematiqueId: "j" });

    // Assert
    expect(http.appels).toEqual([{ chemin: "PUT /api/v1/menu/cycles/c%2F1/exceptions/3", corps: { journeeThematiqueId: "j" } }]);
  });

  it("envoie nulle une journée non choisie", async () => {
    // Arrange
    const { http, menu } = gateway();

    // Act
    await menu.prevoirException("c/1", { jour: "3", journeeThematiqueId: "" });

    // Assert
    expect(http.appels[0]?.corps).toEqual({ journeeThematiqueId: null });
  });

  it("retire une journée d'exception", async () => {
    // Arrange
    const { http, menu } = gateway();

    // Act
    await menu.retirerException("c/1", 3);

    // Assert
    expect(http.appels[0]?.chemin).toBe("DELETE /api/v1/menu/cycles/c%2F1/exceptions/3");
  });

  it("lit le calendrier ; les champs absents deviennent nuls ou vides", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const jours = await menu.lireCalendrier("c/1", "2027-01-04", "2027-01-31");

    // Assert
    expect(jours).toEqual([
      { date: "2027-01-04", jourCycle: 1, journeeThematiqueId: "j", contingents: [{ id: "a", nom: "Équipe A", effectif: 120 }], effectifPrevu: 120 },
      { date: "2027-01-03", jourCycle: null, journeeThematiqueId: null, contingents: [], effectifPrevu: 0 }]);
  });
});
