import { describe, expect, it } from "vitest";
import type { Cycle } from "../modele/Cycle";
import type { Proposition, Recommandations } from "../modele/Recommandation";
import {
  demandeDepuis, estAcceptable, natureDecision, natureProposition, nomsConnus, parametresDe, STRATEGIE_PAR_DEFAUT, texteFacteur,
} from "./recommandation";

const PROPOSITION: Proposition = { cle: "k1", strategie: "ingredients-communs", jour: 3, typeRepasId: "souper", date: "2026-12-08",
  remplace: { recetteId: "m-saute", nom: "Sauté" }, propose: { recetteId: "m-poulet", nom: "Poulet à la crème" }, surplusId: null,
  datee: false, gain: 2, facteurs: [] };
const REEMPLOI: Proposition = { ...PROPOSITION, cle: "k2", strategie: "reemploi-surplus", surplusId: "su1", datee: true,
  propose: { recetteId: "m-riz", nom: "Riz pilaf" } };
const RECOMMANDATIONS: Recommandations = { cycleId: "c", version: 3, etat: "BROUILLON", modifiable: true, strategie: "ingredients-communs",
  strategies: [], du: "2026-12-06", au: "2026-12-19", propositions: [PROPOSITION, REEMPLOI],
  introuvables: [{ surplusId: "su2", recetteId: "m-puree", nom: "Purée", portions: 4, congelerAvant: null, facteurs: [] }], facteurs: [] };
const CYCLE: Pick<Cycle, "repas"> = { repas: [{ variantes: [], recommandes: [], jour: 1, typeRepasId: "diner", choix: [
  { id: "m-soupe", nom: "Soupe", typePlatId: null, estActif: true }, { id: "m-sans-nom", nom: null, typePlatId: null, estActif: false }] }] };

describe("règles des recommandations (VF-19)", () => {
  it("écrit chaque facteur selon sa nature : date, coût, nombre, ou valeur publiée", () => {
    // Act
    const textes = [{ code: "utiliserAuPlusTard", valeur: "2026-12-09" }, { code: "coutPropose", valeur: "4.25" },
      { code: "denreesPartagees", valeur: "1234" }, { code: "memeMets", valeur: "non" }, { code: "horizonJours", valeur: "" }]
      .map((facteur) => texteFacteur(facteur, "fr-CA"))
      .map((texte) => ({ ...texte, valeurs: { valeur: texte.valeurs.valeur.replace(/\s/gu, " ") } }));

    // Assert
    expect(textes).toEqual([
      { cle: "menu.recommandation.facteurs.utiliserAuPlusTard", valeurs: { valeur: "9 décembre 2026" } },
      { cle: "menu.recommandation.facteurs.coutPropose", valeurs: { valeur: "4,25 $" } },
      { cle: "menu.recommandation.facteurs.denreesPartagees", valeurs: { valeur: "1 234" } },
      { cle: "menu.recommandation.facteurs.memeMets", valeurs: { valeur: "non" } },
      { cle: "menu.recommandation.facteurs.horizonJours", valeurs: { valeur: "" } },
    ]);
  });

  it("accepte un réemploi daté même si le cycle ne se modifie plus, un changement non daté seulement s'il se modifie", () => {
    // Act
    const verdicts = [estAcceptable(PROPOSITION, { modifiable: true }), estAcceptable(PROPOSITION, { modifiable: false }),
      estAcceptable(REEMPLOI, { modifiable: false })];

    // Assert
    expect(verdicts).toEqual([true, false, true]);
  });

  it("nomme la nature d'une proposition et d'une décision", () => {
    // Act
    const natures = [natureProposition(PROPOSITION), natureProposition({ ...PROPOSITION, remplace: null }), natureProposition(REEMPLOI),
      natureProposition({ ...REEMPLOI, remplace: null }), natureDecision({ remplaceId: "a", surplusId: null }),
      natureDecision({ remplaceId: null, surplusId: null }), natureDecision({ remplaceId: "a", surplusId: "s" })];

    // Assert
    expect(natures).toEqual(["remplacement", "ajout", "reemploi", "reemploiAjout", "remplacement", "ajout", "reemploi"]);
  });

  it("connaît les noms des mets du cycle, des propositions et des surplus sans réemploi", () => {
    // Act
    const noms = nomsConnus(CYCLE, { ...RECOMMANDATIONS, propositions: [PROPOSITION, { ...REEMPLOI, remplace: null }] });

    // Assert
    expect([...noms.entries()]).toEqual([["m-soupe", "Soupe"], ["m-poulet", "Poulet à la crème"], ["m-saute", "Sauté"],
      ["m-riz", "Riz pilaf"], ["m-puree", "Purée"]]);
    expect(nomsConnus(undefined, undefined).size).toBe(0);
  });

  it("lit la demande de l'adresse, stratégie par défaut comprise, et n'y écrit que les valeurs renseignées", () => {
    // Arrange
    const adresse = new URLSearchParams("cycle=c1&date=2026-12-08&horizon=7");

    // Act
    const demande = demandeDepuis(adresse);

    // Assert
    expect(demande).toEqual({ cycleId: "c1", strategie: STRATEGIE_PAR_DEFAUT, date: "2026-12-08", horizonJours: "7" });
    expect(parametresDe({ ...demande, date: "", horizonJours: "" })).toEqual({ cycle: "c1", strategie: STRATEGIE_PAR_DEFAUT });
    expect(demandeDepuis(new URLSearchParams())).toEqual({ cycleId: "", strategie: STRATEGIE_PAR_DEFAUT, date: "", horizonJours: "" });
  });
});
