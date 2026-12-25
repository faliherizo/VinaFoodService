import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import type { SaisieRegle } from "../../domaine/modele/Composition";
import { MenuGatewayHttp } from "./MenuGatewayHttp";

const CYCLE = "/api/v1/menu/cycles/c%2F1";
const VOLAILLE = { id: "volaille", code: "VOL", libelles: { "fr-CA": "Volaille" }, estEnVigueur: true };
const SAISIE_REGLE: SaisieRegle = { strategie: "repetition", familles: ["volaille"], accords: [{ premiere: "a", seconde: "b" }], seuil: " 3 ",
  typesRepas: ["diner"], typesPlat: [], severite: "BLOQUANTE", estActive: true, typeSiteId: "" };

function gateway() {
  const http = new ClientHttpFactice({
    [CYCLE]: () => ({ id: "c/1", siteId: "s", nom: "Cycle", dureeJours: 7, debut: "2027-01-04", etat: "EN_VALIDATION", version: 4,
      repas: [{ jour: 2, typeRepasId: "souper", choix: null },
        { jour: 1, typeRepasId: "souper", choix: [{ id: "m1", nom: "Ragoût", typePlatId: "plat", estActif: true }],
          variantes: [{ recetteId: "m1", substitutions: [{ rang: 3, denreeId: "riz" }, { rang: 1, denreeId: "soya" }] }], recommandes: ["m1"] },
        { jour: 1, typeRepasId: "diner", choix: [{ id: "m2", estActif: false }] }],
      validation: { soumisPar: "moi", soumisParNom: "Marie Tremblay", soumisLe: "2026-11-02T14:00:00Z",
        commentaires: [{ jour: 1, typeRepasId: "diner", commentaire: "Plus de légumes" }] } }),
    [`PUT ${CYCLE}/repas`]: () => undefined,
    [`${CYCLE}/soumission`]: () => undefined,
    [`${CYCLE}/approbation`]: () => undefined,
    [`${CYCLE}/retour`]: () => undefined,
    [`${CYCLE}/controles`]: () => ({ date: "2026-11-02", estBloquant: true, reglesFigeesLe: "2026-11-01T10:00:00Z", regles: [
      { regleId: "r", strategie: "repetition", severite: "BLOQUANTE", statut: "NON_CONFORME",
        violations: [{ jour: 1, typeRepasId: "diner", mets: null, facteurs: null }], facteurs: [{ code: "seuil", valeur: "2" }] },
      { regleId: "s", strategie: "harmonie", severite: "AVERTISSEMENT", statut: "STRATEGIE_INDISPONIBLE", violations: null,
        facteurs: null }] }),
    [`${CYCLE}/cout-previsionnel`]: () => ({ date: "2026-11-02", regle: "PARTS_EGALES", cout: 15, estPartiel: true, moyenneParJour: 7.5,
      jours: [{ jour: 1, cout: 8, estPartiel: false, repas: [{ typeRepasId: "diner", cout: 8, estPartiel: false }] },
        { jour: 2, cout: 7, estPartiel: true, repas: null }], metsIncomplets: ["m2"] }),
    "/api/v1/menu/cycles/c%2F2/cout-previsionnel": () => ({ date: "2026-11-02", regle: "PARTS_EGALES", cout: 0, estPartiel: false,
      moyenneParJour: 0 }),
    [`${CYCLE}/modifications?page=1&taille=10`]: () => ({ page: 1, totalPages: 1, elements: [
      { jour: 1, typeRepasId: "diner", avant: ["m1"], apres: null, motif: null, auteur: "moi", le: "2026-11-02T14:00:00Z",
        variantesAvant: [{ recetteId: "m1", substitutions: [{ rang: 1, denreeId: "soya" }] }], variantesApres: null, recommandesEcartes: ["m1"],
        auteurNom: "Marie Tremblay" },
      { jour: 2, typeRepasId: "diner", avant: null, apres: ["m2"], motif: "Livraison manquée", auteur: "moi", le: "2026-11-02T15:00:00Z" }] }),
    "/api/v1/menu/references": () => ({ typesRepas: null, familles: [VOLAILLE], typesSite: [VOLAILLE] }),
    "/api/v1/menu/mets?page=2&taille=10": () => ({ page: 2, totalPages: 3, elements: [{ id: "m1", nom: "Ragoût", version: 0 }] }),
    "/api/v1/menu/mets?typePlatId=plat&page=1&taille=10": () => ({ page: 1, totalPages: 1, elements: [
      { id: "m1", nom: "Ragoût", typePlatId: "plat", familles: ["volaille"], version: 2 }] }),
    "/api/v1/menu/strategies": () => [{ code: "repetition", parametres: ["SEUIL"], parametresExiges: ["SEUIL"], seuilMinimum: 1, seuilMaximum: 30 },
      { code: "harmonie", parametres: ["ACCORDS"], parametresExiges: ["ACCORDS"] }],
    "/api/v1/menu/regles": () => [{ id: "r", strategie: "repetition", severite: "AVERTISSEMENT", estActive: true, version: 1, parametres: {} },
      { id: "p", strategie: "repetition", severite: "BLOQUANTE", estActive: false, version: 0, parametres: {}, typeSiteId: "camp" }],
    "PUT /api/v1/menu/regles/r%2F1": () => undefined,
    "PUT /api/v1/menu/mets/m%2F1/familles": () => undefined,
  });
  return { http, menu: new MenuGatewayHttp(http) };
}

describe("MenuGatewayHttp — composition", () => {
  it("lit les repas d'un cycle triés par jour puis par type, et sa validation", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const cycle = await menu.lireCycle("c/1");

    // Assert
    expect(cycle.version).toBe(4);
    expect(cycle.repas).toEqual([
      { jour: 1, typeRepasId: "diner", choix: [{ id: "m2", nom: null, typePlatId: null, estActif: false }], variantes: [], recommandes: [] },
      { jour: 1, typeRepasId: "souper", choix: [{ id: "m1", nom: "Ragoût", typePlatId: "plat", estActif: true }],
        variantes: [{ recetteId: "m1", substitutions: [{ rang: 1, denreeId: "soya" }, { rang: 3, denreeId: "riz" }] }], recommandes: ["m1"] },
      { jour: 2, typeRepasId: "souper", choix: [], variantes: [], recommandes: [] }]);
    expect(cycle.validation).toEqual({ soumisPar: "moi", soumisParNom: "Marie Tremblay", soumisLe: "2026-11-02T14:00:00Z", decidePar: null,
      decideParNom: null, decideLe: null, commentaire: null, commentaires: [{ jour: 1, typeRepasId: "diner", commentaire: "Plus de légumes" }],
      reglesFigeesLe: null });
  });

  it("compose un repas sur la version lue ; un motif blanc n'est pas envoyé", async () => {
    // Arrange
    const { http, menu } = gateway();

    // Act
    await menu.composerRepas("c/1", { variantes: [], jour: 3, typeRepasId: "diner", choix: ["m1", "m2"], motif: "  " }, 4);

    // Assert
    expect(http.appels).toEqual([{ chemin: `PUT ${CYCLE}/repas`, corps: { jour: 3, typeRepasId: "diner", choix: ["m1", "m2"], variantes: [], motif: null },
      version: 4 }]);
  });

  it("envoie le motif saisi", async () => {
    // Arrange
    const { http, menu } = gateway();

    // Act
    await menu.composerRepas("c/1", { variantes: [], jour: 3, typeRepasId: "diner", choix: [], motif: "Livraison manquée" }, 4);

    // Assert
    expect(http.appels[0]?.corps).toEqual({ jour: 3, typeRepasId: "diner", choix: [], variantes: [], motif: "Livraison manquée" });
  });

  it("soumet, approuve et retourne un cycle sur la version lue", async () => {
    // Arrange
    const { http, menu } = gateway();

    // Act
    await Promise.all([menu.soumettreCycle("c/1", 4), menu.approuverCycle("c/1", 5), menu.retournerCycle("c/1", { commentaire: "Trop de porc", cellules: [] }, 6)]);

    // Assert
    expect(http.appels).toEqual([
      { chemin: `${CYCLE}/soumission`, corps: undefined, version: 4 },
      { chemin: `${CYCLE}/approbation`, corps: undefined, version: 5 },
      { chemin: `${CYCLE}/retour`, corps: { commentaire: "Trop de porc", commentaires: [] }, version: 6 }]);
  });

  it("retourne un cycle commenté par cellule ; sans commentaire général, il est envoyé nul", async () => {
    // Arrange
    const { http, menu } = gateway();
    const cellules = [{ jour: 1, typeRepasId: "diner", commentaire: "Plus de légumes" }];

    // Act
    await menu.retournerCycle("c/1", { commentaire: "  ", cellules }, 6);

    // Assert
    expect(http.appels).toEqual([{ chemin: `${CYCLE}/retour`, corps: { commentaire: null, commentaires: cellules }, version: 6 }]);
  });

  it("lit les contrôles ; des listes absentes deviennent vides", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const controles = await menu.lireControles("c/1");

    // Assert
    expect(controles).toEqual({ date: "2026-11-02", estBloquant: true, reglesFigeesLe: "2026-11-01T10:00:00Z", regles: [
      { regleId: "r", strategie: "repetition", severite: "BLOQUANTE", statut: "NON_CONFORME",
        violations: [{ jour: 1, typeRepasId: "diner", mets: [], facteurs: [] }], facteurs: [{ code: "seuil", valeur: "2" }] },
      { regleId: "s", strategie: "harmonie", severite: "AVERTISSEMENT", statut: "STRATEGIE_INDISPONIBLE", violations: [], facteurs: [] }] });
  });

  it("lit le coût prévisionnel jour par jour", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const cout = await menu.lireCoutPrevisionnel("c/1");

    // Assert
    expect(cout).toEqual({ date: "2026-11-02", regle: "PARTS_EGALES", cout: 15, estPartiel: true, moyenneParJour: 7.5,
      facteurs: { strategie: "PARTS_EGALES", repasParPopularite: 0, repasPartsEgales: 0 },
      jours: [{ jour: 1, cout: 8, estPartiel: false, repas: [{ typeRepasId: "diner", cout: 8, estPartiel: false, ponderation: "PARTS_EGALES",
        choix: [] }] },
        { jour: 2, cout: 7, estPartiel: true, repas: [] }], metsIncomplets: ["m2"] });
  });

  it("lit le coût d'un cycle sans repas", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const cout = await menu.lireCoutPrevisionnel("c/2");

    // Assert
    expect(cout).toEqual({ date: "2026-11-02", regle: "PARTS_EGALES", cout: 0, estPartiel: false, moyenneParJour: 0, jours: [],
      facteurs: { strategie: "PARTS_EGALES", repasParPopularite: 0, repasPartsEgales: 0 }, metsIncomplets: [] });
  });

  it("lit une page de l'historique des remplacements", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const page = await menu.listerModifications("c/1", 1);

    // Assert
    expect(page).toEqual({ page: 1, totalPages: 1, elements: [
      { jour: 1, typeRepasId: "diner", avant: ["m1"], apres: [], variantesAvant: [{ recetteId: "m1", substitutions: [{ rang: 1, denreeId: "soya" }] }],
        variantesApres: [], recommandesEcartes: ["m1"], motif: null, auteur: "moi", auteurNom: "Marie Tremblay", le: "2026-11-02T14:00:00Z" },
      { jour: 2, typeRepasId: "diner", avant: [], apres: ["m2"], variantesAvant: [], variantesApres: [], recommandesEcartes: [],
        motif: "Livraison manquée", auteur: "moi", auteurNom: null, le: "2026-11-02T15:00:00Z" }] });
  });

  it("lit les référentiels ; une liste absente devient vide", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const references = await menu.lireReferences();

    // Assert
    expect(references).toEqual({ typesSite: [VOLAILLE], typesRepas: [], familles: [VOLAILLE], typesPlat: [] });
  });

  it("lit les mets de tous les types de plat, non classés", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const page = await menu.listerMets("", 2);

    // Assert
    expect(page).toEqual({ page: 2, totalPages: 3, elements: [{ id: "m1", nom: "Ragoût", typePlatId: null, familles: [], version: 0 }] });
  });

  it("filtre les mets par type de plat", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const page = await menu.listerMets("plat", 1);

    // Assert
    expect(page.elements).toEqual([{ id: "m1", nom: "Ragoût", typePlatId: "plat", familles: ["volaille"], version: 2 }]);
  });

  it("lit les stratégies offertes ; des bornes absentes deviennent nulles", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const strategies = await menu.listerStrategies();

    // Assert
    expect(strategies).toEqual([
      { code: "repetition", parametres: ["SEUIL"], parametresExiges: ["SEUIL"], seuilMinimum: 1, seuilMaximum: 30 },
      { code: "harmonie", parametres: ["ACCORDS"], parametresExiges: ["ACCORDS"], seuilMinimum: null, seuilMaximum: null }]);
  });

  it("lit les règles ; des paramètres absents deviennent vides", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const regles = await menu.listerRegles();

    // Assert
    expect(regles).toEqual([{ id: "r", strategie: "repetition", severite: "AVERTISSEMENT", estActive: true, typeSiteId: null, version: 1,
      parametres: { familles: [], accords: [], seuil: null, typesRepas: [], typesPlat: [] } },
    { id: "p", strategie: "repetition", severite: "BLOQUANTE", estActive: false, typeSiteId: "camp", version: 0,
      parametres: { familles: [], accords: [], seuil: null, typesRepas: [], typesPlat: [] } }]);
  });

  it("crée une règle ; le seuil saisi est envoyé en nombre", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/menu/regles": () => ({ id: "nouvelle" }) });
    const menu = new MenuGatewayHttp(http);

    // Act
    const id = await menu.creerRegle(SAISIE_REGLE);

    // Assert
    expect(id).toBe("nouvelle");
    expect(http.appels[0]?.corps).toEqual({ strategie: "repetition", severite: "BLOQUANTE", estActive: true, typeSiteId: null, parametres: {
      familles: ["volaille"], accords: [{ premiere: "a", seconde: "b" }], seuil: 3, typesRepas: ["diner"], typesPlat: [] } });
  });

  it("modifie une règle sur la version lue ; un seuil vide est envoyé nul", async () => {
    // Arrange
    const { http, menu } = gateway();

    // Act
    await menu.modifierRegle("r/1", { ...SAISIE_REGLE, seuil: "" }, 2);

    // Assert
    expect(http.appels[0]).toEqual({ chemin: "PUT /api/v1/menu/regles/r%2F1", version: 2, corps: { strategie: "repetition",
      severite: "BLOQUANTE", estActive: true, typeSiteId: null, parametres: { familles: ["volaille"], accords: [{ premiere: "a", seconde: "b" }], seuil: null,
        typesRepas: ["diner"], typesPlat: [] } } });
  });

  it("classe un mets dans ses familles sur la version lue", async () => {
    // Arrange
    const { http, menu } = gateway();

    // Act
    await menu.classerMets("m/1", ["volaille"], 0);

    // Assert
    expect(http.appels[0]).toEqual({ chemin: "PUT /api/v1/menu/mets/m%2F1/familles", corps: { familles: ["volaille"] }, version: 0 });
  });
});
