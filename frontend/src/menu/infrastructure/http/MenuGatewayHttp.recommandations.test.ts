import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import type { DemandeRecommandations } from "../../domaine/modele/Recommandation";
import { MenuGatewayHttp } from "./MenuGatewayHttp";

const CYCLE = "/api/v1/menu/cycles/c%2F1";
const DEMANDE: DemandeRecommandations = { cycleId: "c/1", strategie: "reemploi-surplus", date: "2026-12-08", horizonJours: " 7 " };
const PROPOSITION = { cle: "k1", strategie: "reemploi-surplus", jour: 3, typeRepasId: "souper", date: "2026-12-08",
  remplace: { recetteId: "m-saute", nom: "Sauté" }, propose: { recetteId: "m-riz", nom: "Riz pilaf" }, surplusId: "su1", datee: true,
  gain: 2, facteurs: [{ code: "surplusPortions", valeur: "12" }] };

function gateway() {
  const http = new ClientHttpFactice({
    [`${CYCLE}/recommandations?strategie=reemploi-surplus&date=2026-12-08&horizonJours=7`]: () => ({ cycleId: "c/1", version: 3,
      etat: "BROUILLON", modifiable: true, strategie: "reemploi-surplus", strategies: ["ingredients-communs", "reemploi-surplus"],
      du: "2026-12-08", au: "2026-12-14", propositions: [PROPOSITION, { ...PROPOSITION, cle: "k2", remplace: null, surplusId: null,
        datee: false, facteurs: null }],
      introuvables: [{ surplusId: "su2", recetteId: "m-puree", nom: "Purée", portions: 4, congelerAvant: "2026-12-09",
        facteurs: [{ code: "repasExamines", valeur: "4" }] }, { surplusId: "su3", recetteId: "m-x", nom: "X", portions: 1 }],
      facteurs: [{ code: "horizonJours", valeur: "7" }] }),
    [`${CYCLE}/recommandations?strategie=ingredients-communs`]: () => ({ cycleId: "c/1", version: 1, etat: "APPROUVE",
      modifiable: false, strategie: "ingredients-communs", du: "2026-12-06", au: "2026-12-19" }),
    [`${CYCLE}/recommandations/decisions`]: () => ({ id: "d1", version: 4 }),
    [`${CYCLE}/recommandations/decisions?page=2&taille=20`]: () => ({ page: 2, taille: 20, total: 21, totalPages: 2, elements: [
      { id: "d1", strategie: "mets-apprecies", decision: "REFUSEE", jour: 2, typeRepasId: "diner", date: "2026-12-07", remplaceId: "a",
        remplaceNom: "Sauté", proposeId: "b", proposeNom: "Poulet", surplusId: null, motif: "Trop épicé", facteurs: [{ code: "indicePropose", valeur: "0.8" }], versionCycle: 3,
        decidePar: "Julie", decideLe: "2026-12-06T14:00:00Z" },
      { id: "d2", strategie: "reemploi-surplus", decision: "ACCEPTEE", jour: 3, typeRepasId: "souper", date: "2026-12-08",
        proposeId: "m-riz", versionCycle: 3, decidePar: "Julie", decideLe: "2026-12-06T15:00:00Z" }] }),
  });
  return { http, menu: new MenuGatewayHttp(http) };
}

describe("MenuGatewayHttp — recommandations (VF-19)", () => {
  it("lit les recommandations, réemploi daté, ajout, surplus sans réemploi et listes absentes compris", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const recommandations = await menu.lireRecommandations(DEMANDE);

    // Assert
    expect(recommandations).toEqual({ cycleId: "c/1", version: 3, etat: "BROUILLON", modifiable: true, strategie: "reemploi-surplus",
      strategies: ["ingredients-communs", "reemploi-surplus"], du: "2026-12-08", au: "2026-12-14", propositions: [PROPOSITION,
        { ...PROPOSITION, cle: "k2", remplace: null, surplusId: null, datee: false, facteurs: [] }],
      introuvables: [{ surplusId: "su2", recetteId: "m-puree", nom: "Purée", portions: 4, congelerAvant: "2026-12-09",
        facteurs: [{ code: "repasExamines", valeur: "4" }] },
        { surplusId: "su3", recetteId: "m-x", nom: "X", portions: 1, congelerAvant: null, facteurs: [] }],
      facteurs: [{ code: "horizonJours", valeur: "7" }] });
  });

  it("omet la date et l'horizon non renseignés, et rend des listes vides quand la réponse n'en a pas", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const recommandations = await menu.lireRecommandations({ cycleId: "c/1", strategie: "ingredients-communs", date: "", horizonJours: "" });

    // Assert
    expect(recommandations).toMatchObject({ modifiable: false, strategies: [], propositions: [], introuvables: [], facteurs: [] });
  });

  it("envoie un refus motivé sur la version lue, avec la date et l'horizon de la lecture", async () => {
    // Arrange
    const { http, menu } = gateway();

    // Act
    const version = await menu.deciderRecommandation("c/1", { demande: DEMANDE, cle: "k1", decision: "REFUSEE", motif: "  Déjà servi  ",
      version: 3 });

    // Assert
    expect(version).toBe(4);
    expect(http.appels).toEqual([{ chemin: `${CYCLE}/recommandations/decisions`, version: 3, corps: { strategie: "reemploi-surplus",
      cle: "k1", decision: "REFUSEE", motif: "Déjà servi", date: "2026-12-08", horizonJours: 7 } }]);
  });

  it("envoie une acceptation sans motif, ni date ni horizon quand la lecture n'en avait pas", async () => {
    // Arrange
    const { http, menu } = gateway();
    const demande = { ...DEMANDE, date: "", horizonJours: "" };

    // Act
    await menu.deciderRecommandation("c/1", { demande, cle: "k1", decision: "ACCEPTEE", motif: "ignoré", version: 3 });

    // Assert
    expect(http.appels[0]?.corps).toEqual({ strategie: "reemploi-surplus", cle: "k1", decision: "ACCEPTEE", motif: null, date: null,
      horizonJours: null });
  });

  it("envoie un motif vide quand un refus n'en porte aucun (le serveur le refuse)", async () => {
    // Arrange
    const { http, menu } = gateway();

    // Act
    await menu.deciderRecommandation("c/1", { demande: DEMANDE, cle: "k1", decision: "REFUSEE", motif: null, version: 3 });

    // Assert
    expect(http.appels[0]?.corps).toMatchObject({ decision: "REFUSEE", motif: "" });
  });

  it("lit une page de décisions, champs facultatifs absents compris", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const page = await menu.listerDecisions("c/1", 2);

    // Assert
    expect(page.page).toBe(2);
    expect(page.totalPages).toBe(2);
    expect(page.elements[1]).toEqual({ id: "d2", strategie: "reemploi-surplus", decision: "ACCEPTEE", jour: 3, typeRepasId: "souper",
      date: "2026-12-08", remplaceId: null, remplaceNom: null, proposeId: "m-riz", proposeNom: null, surplusId: null, motif: null, facteurs: [], versionCycle: 3,
      decidePar: "Julie", decideLe: "2026-12-06T15:00:00Z" });
    expect(page.elements[0]).toMatchObject({ remplaceId: "a", remplaceNom: "Sauté", proposeNom: "Poulet", motif: "Trop épicé", facteurs: [{ code: "indicePropose", valeur: "0.8" }] });
  });
});
