import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { onlineManager } from "@tanstack/react-query";
import { afterEach, describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { JOURNEE_REGISTRES, PAQUET_REGISTRES, registreLocal } from "../../../test/donneesSynchronisation";
import { permissionsInventaire } from "../../../test/donneesInventaire";
import { fileDeTest } from "../../../test/fileSynchronisation";
import { rendreRoute, sessionLocataire } from "../../../test/rendu";
import type { OperationLocale, PaquetSite } from "../../domaine/modele/Synchronisation";

async function preparer(paquet: PaquetSite = PAQUET_REGISTRES, operations: readonly OperationLocale[] = []) {
  const session = sessionLocataire();
  const contexte = fileDeTest({ session, enLigne: false });
  await contexte.stockage().ecrire("operations", operations);
  await contexte.stockage().ecrire("paquet", paquet);
  const rendu = rendreRoute("/site/synchronisation", { session, configuration: permissionsInventaire("synchronisation.synchroniser"),
    synchronisation: contexte.file });
  return { ...contexte, ...rendu };
}

function formulaire(nom: string): HTMLElement {
  return screen.getByRole("form", { name: nom });
}

describe("PageSynchronisation — registres hors ligne (VF-40)", () => {
  afterEach(() => { onlineManager.setOnline(true); });

  it("met la production en file même quand le navigateur se sait hors ligne", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { stockage } = await preparer();
    const production = await screen.findByRole("form", { name: "Production du repas" });
    onlineManager.setOnline(false);
    await utilisateur.selectOptions(within(production).getByLabelText("Mets"), "soupe");
    await utilisateur.type(within(production).getByLabelText("Portions produites"), "38");

    // Act
    await utilisateur.click(within(production).getByRole("button", { name: "Enregistrer la production" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "Soupe aux pois" })).toBeInTheDocument();
    expect(await stockage().lire("operations")).toMatchObject([{ charge: { type: "PRODUCTION_REPAS", production: { produite: 38 } } }]);
  });

  it("présente les registres du site sans violation d'accessibilité", async () => {
    // Act
    const { container } = await preparer();

    // Assert
    expect(await screen.findByRole("form", { name: "Production du repas" })).toBeInTheDocument();
    expect(formulaire("Surplus du repas")).toBeInTheDocument();
    expect(formulaire("Mise au congélateur")).toBeInTheDocument();
    expect(formulaire("Sortie du congélateur")).toBeInTheDocument();
    expect(formulaire("Lot reçu")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("met en file les portions produites et servies du mets choisi", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { stockage } = await preparer();
    const production = await screen.findByRole("form", { name: "Production du repas" });
    await utilisateur.selectOptions(within(production).getByLabelText("Mets"), "soupe");
    await utilisateur.type(within(production).getByLabelText("Portions produites"), "38");
    await utilisateur.type(within(production).getByLabelText("Portions servies"), "35");
    await utilisateur.type(within(production).getByLabelText("Motif de l'écart"), "  ");

    // Act
    await utilisateur.click(within(production).getByRole("button", { name: "Enregistrer la production" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "Soupe aux pois" })).toBeInTheDocument();
    expect(await stockage().lire("operations")).toMatchObject([{ charge: { type: "PRODUCTION_REPAS", production: { recetteId: "soupe",
      planifiee: 40, produite: 38, servie: 35, motifEcart: null, luLe: "2026-12-05T09:00:00Z" } } }]);
    expect(within(production).getByLabelText("Portions produites")).toHaveValue(null);
  });

  it("exige des portions produites ou servies", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    await preparer();
    const production = await screen.findByRole("form", { name: "Production du repas" });

    // Act
    await utilisateur.click(within(production).getByRole("button", { name: "Enregistrer la production" }));

    // Assert
    expect(within(production).getByRole("alert")).toHaveTextContent("Indiquez les portions produites ou servies");
  });

  it("change de mets en changeant de repas, et met en file un surplus à un lieu", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const paquet = { ...PAQUET_REGISTRES, production: { ...JOURNEE_REGISTRES, productions: [
      ...JOURNEE_REGISTRES.productions, { typeRepasId: "souper", recetteId: "ragout", nomMets: "Ragoût", planifiee: 30, produite: null,
        servie: null, saisieLe: "2026-12-05T09:00:00Z" }] } };
    const { stockage } = await preparer(paquet);
    const surplus = await screen.findByRole("form", { name: "Surplus du repas" });
    await utilisateur.selectOptions(within(surplus).getByLabelText("Repas"), "souper");
    await utilisateur.type(within(surplus).getByLabelText("Portions"), "6");
    await utilisateur.selectOptions(within(surplus).getByLabelText("Lieu de conservation"), "lieu-froid");
    await utilisateur.type(within(surplus).getByLabelText("À utiliser au plus tard"), "2026-12-07");

    // Act
    await utilisateur.click(within(surplus).getByRole("button", { name: "Enregistrer le surplus" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "Surplus — Ragoût" })).toBeInTheDocument();
    expect(await stockage().lire("operations")).toMatchObject([{ charge: { surplus: { typeRepasId: "souper", recetteId: "ragout",
      portions: 6, lieuId: "lieu-froid", utiliserAuPlusTard: "2026-12-07" } } }]);
  });

  it("exige les portions d'un surplus", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    await preparer();
    const surplus = await screen.findByRole("form", { name: "Surplus du repas" });

    // Act
    await utilisateur.click(within(surplus).getByRole("button", { name: "Enregistrer le surplus" }));

    // Assert
    expect(within(surplus).getByRole("alert")).toHaveTextContent("Indiquez une quantité positive ou nulle.");
  });

  it("met un surplus au congélateur puis en sort des portions", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { stockage } = await preparer();
    const mise = await screen.findByRole("form", { name: "Mise au congélateur" });
    await utilisateur.selectOptions(within(mise).getByLabelText("Surplus"), "surplus-1");
    await utilisateur.type(within(mise).getByLabelText("Portions"), "10");
    await utilisateur.selectOptions(within(mise).getByLabelText("Durée de conservation"), "p14d");
    await utilisateur.selectOptions(within(mise).getByLabelText("Lieu de conservation"), "lieu-cong");
    await utilisateur.click(within(mise).getByRole("button", { name: "Mettre au congélateur" }));
    const sortie = formulaire("Sortie du congélateur");
    await utilisateur.selectOptions(within(sortie).getByLabelText("Surplus congelé"), "cong-1");
    await utilisateur.type(within(sortie).getByLabelText("Portions sorties"), "4");

    // Act
    await utilisateur.click(within(sortie).getByRole("button", { name: "Enregistrer la sortie" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "Sortie — Ragoût de boulettes" })).toBeInTheDocument();
    expect(await stockage().lire("operations")).toMatchObject([
      { designation: "Congélation — Pâté chinois", charge: { congelation: { surplusId: "surplus-1", portions: 10, dureeId: "p14d",
        lieuId: "lieu-cong" } } },
      { charge: { sortie: { congelationId: "cong-1", portions: 4 } } }]);
  });

  it.each([["Mise au congélateur", "Mettre au congélateur"], ["Sortie du congélateur", "Enregistrer la sortie"],
    ["Lot reçu", "Inscrire le lot"]])("exige une quantité au formulaire « %s »", async (nom, bouton) => {
    // Arrange
    const utilisateur = userEvent.setup();
    await preparer();
    const cible = await screen.findByRole("form", { name: nom });

    // Act
    await utilisateur.click(within(cible).getByRole("button", { name: bouton }));

    // Assert
    expect(within(cible).getByRole("alert")).toHaveTextContent("Indiquez une quantité positive ou nulle.");
  });

  it("inscrit un lot reçu avec sa péremption, son numéro et son lieu", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { stockage } = await preparer();
    const lot = await screen.findByRole("form", { name: "Lot reçu" });
    await utilisateur.selectOptions(within(lot).getByLabelText("Denrée"), "lait");
    await utilisateur.type(within(lot).getByLabelText("Quantité reçue"), "12");
    await utilisateur.type(within(lot).getByLabelText("Date de péremption"), "2026-12-20");
    await utilisateur.type(within(lot).getByLabelText("Numéro de lot du fournisseur"), "L-77");
    await utilisateur.selectOptions(within(lot).getByLabelText("Lieu de conservation"), "lieu-froid");

    // Act
    await utilisateur.click(within(lot).getByRole("button", { name: "Inscrire le lot" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "Lot — Lait 2 %" })).toBeInTheDocument();
    expect(await stockage().lire("operations")).toMatchObject([{ charge: { lot: { denreeId: "lait", quantite: 12, uniteId: "l",
      peremption: "2026-12-20", numero: "L-77", lieuId: "lieu-froid" } } }]);
  });

  it("annonce les registres vides et tait ceux que la personne ne peut pas tenir", async () => {
    // Arrange
    const paquet: PaquetSite = { ...PAQUET_REGISTRES, production: { ...JOURNEE_REGISTRES, productions: [] },
      congelation: { durees: [], congelables: [], auCongelateur: [] }, denreesLot: [] };

    // Act
    await preparer(paquet);

    // Assert
    expect(await screen.findByText("Aucun mets planifié aujourd'hui dans les données du site.")).toBeInTheDocument();
    expect(screen.getByText("Aucun surplus à congeler dans les données du site.")).toBeInTheDocument();
    expect(screen.getByText("Aucun surplus au congélateur dans les données du site.")).toBeInTheDocument();
    expect(screen.getByText("Aucune denrée en stock au site dans les données téléchargées.")).toBeInTheDocument();
  });

  it("met au congélateur sans durée ni lieu proposés, et nomme un surplus congelé sans lieu", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const congelation = PAQUET_REGISTRES.congelation;
    const paquet: PaquetSite = { ...PAQUET_REGISTRES, lieux: [], congelation: congelation === null ? null : { ...congelation, durees: [],
      auCongelateur: congelation.auCongelateur.map((congele) => ({ ...congele, nomLieu: null })) } };
    const { stockage } = await preparer(paquet);
    const mise = await screen.findByRole("form", { name: "Mise au congélateur" });
    await utilisateur.type(within(mise).getByLabelText("Portions"), "3");

    // Act
    await utilisateur.click(within(mise).getByRole("button", { name: "Mettre au congélateur" }));

    // Assert
    expect(await stockage().lire("operations")).toMatchObject([{ charge: { congelation: { portions: 3, dureeId: null, lieuId: null } } }]);
    expect(within(formulaire("Sortie du congélateur")).getByRole("option", { name: "Ragoût de boulettes — 10 portions (—)" }))
      .toBeInTheDocument();
  });

  it("tait les registres absents des données du site", async () => {
    // Act
    await preparer({ ...PAQUET_REGISTRES, production: null, congelation: null, denreesLot: null });

    // Assert
    expect(await screen.findByRole("form", { name: "Compte d'inventaire" })).toBeInTheDocument();
    expect(screen.queryByRole("form", { name: "Production du repas" })).not.toBeInTheDocument();
    expect(screen.queryByRole("form", { name: "Mise au congélateur" })).not.toBeInTheDocument();
    expect(screen.queryByRole("form", { name: "Lot reçu" })).not.toBeInTheDocument();
  });

  it("présente le conflit d'une production avec ma valeur et celle du serveur", async () => {
    // Arrange
    const conflit = registreLocal("op-a", { type: "PRODUCTION_REPAS", production: { siteId: "site-nord", jour: "2026-12-05",
      typeRepasId: "diner", recetteId: "pate", planifiee: 60, produite: null, servie: null, motifEcart: null, luLe: null } }, "CONFLIT");

    // Act
    await preparer(PAQUET_REGISTRES, [conflit]);

    // Assert
    const carte = await screen.findByRole("article", { name: "Pâté chinois" });
    expect(carte).toHaveTextContent(/Ma valeuraucune valeur enregistrée/);
    expect(carte).toHaveTextContent(/Valeur du serveur58/);
  });
});
