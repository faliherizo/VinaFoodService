import { describe, expect, it } from "vitest";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import { PresencesMemoire } from "./PresencesMemoire";

const PERIODE = { siteId: "s", du: "2026-11-01", au: "2026-11-30" };

async function refus(promesse: Promise<unknown>): Promise<ErreurApi> {
  const erreur: unknown = await promesse.then(() => null, (raison: unknown) => raison);
  if (!(erreur instanceof ErreurApi)) throw new Error("ErreurApi attendue");
  return erreur;
}

describe("PresencesMemoire", () => {
  it("rend, sans données, une prévision vide aux paramètres par défaut et aucun type", async () => {
    // Arrange
    const memoire = new PresencesMemoire();

    // Act
    const [prevision, types] = await Promise.all([memoire.prevoir(PERIODE), memoire.listerTypes()]);

    // Assert
    expect(prevision).toEqual({ strategie: "correction-ecarts", version: 0, typesRepasDesignes: false, lignes: [] });
    expect(types).toEqual({ repas: [], travaux: [], evenements: [] });
  });

  it("refuse une saisie sans jour, comme l'API", async () => {
    // Act
    const erreur = await refus(new PresencesMemoire().saisirPresence({ siteId: "s", jour: "", typeRepasId: "r", nombre: "10" }));

    // Assert
    expect(erreur.erreurs).toEqual([{ champ: "jour", code: "prevision.presence.jour-requis" }]);
  });

  it("refuse un facteur sans dates, et ne liste que ceux du site qui chevauchent la période", async () => {
    // Arrange
    const memoire = new PresencesMemoire();
    await memoire.declarerFacteur({ siteId: "autre", nature: "TRAVAUX", typeId: "t", du: "2026-11-02", au: "2026-11-03",
      effetPourcentage: "5", description: "Ailleurs" });
    await memoire.declarerFacteur({ siteId: "s", nature: "TRAVAUX", typeId: "t", du: "2026-12-02", au: "2026-12-03",
      effetPourcentage: "5", description: "Plus tard" });

    // Act
    const erreur = await refus(memoire.declarerFacteur({ siteId: "s", nature: "TRAVAUX", typeId: "t", du: "", au: "",
      effetPourcentage: "5", description: "Sans dates" }));

    // Assert
    expect(erreur.erreurs.map((champ) => champ.champ)).toEqual(["du", "au"]);
    expect(await memoire.listerFacteurs(PERIODE)).toEqual([]);
  });

  it("refuse de retirer un facteur inconnu", async () => {
    // Act
    const erreur = await refus(new PresencesMemoire().retirerFacteur("inconnu"));

    // Assert
    expect(erreur.code).toBe("prevision.facteur.introuvable");
  });

  it("refuse une stratégie inconnue et une fenêtre hors bornes", async () => {
    // Act
    const erreur = await refus(new PresencesMemoire().remplacerParametres({ strategie: "meteo", fenetreJours: "5",
      minimumObservations: "3" }, 0));

    // Assert
    expect(erreur.erreurs.map((champ) => champ.champ)).toEqual(["strategie", "fenetreJours"]);
  });

  it("rend, sans données, une popularité sans configuration observée et les paramètres par défaut", async () => {
    // Arrange
    const memoire = new PresencesMemoire();

    // Act
    const [popularite, parametres] = await Promise.all([
      memoire.lirePopularite({ siteId: "s", typeRepasId: "r", jour: "2026-12-05", typesPlat: [] }), memoire.lireParametresPopularite()]);

    // Assert
    expect(popularite).toEqual({ strategie: "parts-observees", version: 0, typesPlatDesignes: true, typesPlat: [], configurations: [],
      popularite: null });
    expect(parametres).toEqual({ strategie: "parts-observees", fenetreJours: 365, ecartSaisonJours: 45, minimumObservations: 5, version: 0 });
  });

  it("refuse des paramètres de popularité hors bornes, champ par champ, comme l'API", async () => {
    // Act
    const erreur = await refus(new PresencesMemoire().remplacerParametresPopularite(
      { strategie: "autre", fenetreJours: "27", ecartSaisonJours: "92", minimumObservations: "0" }, 0));

    // Assert
    expect(erreur.erreurs.map((champ) => champ.code)).toEqual(["prevision.popularite.parametres.strategie-inconnue",
      "prevision.popularite.parametres.fenetre-invalide", "prevision.popularite.parametres.ecart-saison-invalide",
      "prevision.popularite.parametres.minimum-invalide"]);
  });
});
