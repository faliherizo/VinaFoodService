import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { ProductionMemoire, type DonneesProduction } from "../../../test/ProductionMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { JourneeProduction, LigneProduction, ReferencesProduction, Site, Surplus } from "../../domaine/modele/Production";

const JOUR = "2026-12-03";
const CAMP: Site = { id: "s-camp", code: "CAMP-NORD", nom: "Camp Nord", estActif: true };
const FERME: Site = { id: "s-ferme", code: "CAF-SUD", nom: "Cafétéria Sud", estActif: false };
const CHEMIN = `/site/journee?siteId=s-camp&jour=${JOUR}`;
const REFERENCES: ReferencesProduction = {
  typesRepas: [{ id: "r-diner", code: "DINER", libelles: { "fr-CA": "dîner", "en-CA": "lunch" }, estEnVigueur: true },
    { id: "r-souper", code: "SOUPER", libelles: { "fr-CA": "souper" }, estEnVigueur: true },
    { id: "r-retire", code: "COLLATION", libelles: { "fr-CA": "collation" }, estEnVigueur: false }],
  categoriesPerte: [], causesPerte: [], unites: [], lieux: [], cataloguesManquants: [],
};
const PREVUE: LigneProduction = { id: "p2", typeRepasId: "r-souper", recetteId: "chili", nomMets: "Chili végé", planifiee: 30,
  produite: null, servie: null, ecartPourcentage: null, motifEcart: null, etat: "PREVU", saisiePar: "chef",
  saisieLe: "2026-12-03T10:00:00Z" };
const JOURNEE: JourneeProduction = { siteId: "s-camp", jour: JOUR, seuilEcartPourcentage: 10, productions: [
  { id: "p1", typeRepasId: "r-diner", recetteId: "pate", nomMets: "Pâté chinois", planifiee: 62, produite: 50, servie: 48,
    ecartPourcentage: -19, motifEcart: "Bris du four", etat: "SERVI", saisiePar: "chef", saisieLe: "2026-12-03T17:00:00Z" },
  PREVUE] };
const SURPLUS: Surplus = { id: "su", jour: "2026-12-02", typeRepasId: "r-diner", recetteId: "riz", nomMets: "Riz pilaf", portions: 12,
  utiliserAuPlusTard: "2026-12-05", lieuId: "l", nomLieu: "Chambre froide", reemploi: "AUCUN_PROPOSE" };
const DONNEES: DonneesProduction = { sites: [CAMP, FERME], references: REFERENCES, journee: JOURNEE, surplus: [SURPLUS],
  mets: [{ id: "pate", nom: "Pâté chinois" }, { id: "saumon", nom: "Saumon à l'aneth" }] };
const TOUS_LES_DROITS = ["production.enregistrer", "production.parametrer", "recette.lire"];

function configuration(permissions: readonly string[]): ConfigurationMemoire {
  const memoire = new ConfigurationMemoire();
  memoire.permissions = [...TOUTES_PERMISSIONS, "production.lire", ...permissions];
  return memoire;
}

function rendre(donnees: DonneesProduction = DONNEES, permissions: readonly string[] = TOUS_LES_DROITS, chemin = CHEMIN, langue?: string) {
  const production = new ProductionMemoire(donnees);
  const rendu = rendreRoute(chemin, { production, configuration: configuration(permissions), ...(langue === undefined ? {} : { langue }) });
  return { ...rendu, production };
}

async function tableau(): Promise<HTMLElement> {
  return screen.findByRole("table", { name: /Quantités en portions/ });
}

describe("PageJournee", () => {
  it("invite à choisir un site, sans proposer les sites fermés", async () => {
    // Act
    const { container } = rendre(DONNEES, TOUS_LES_DROITS, "/site/journee");

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Ma journée" })).toBeInTheDocument();
    expect(screen.getByText("Choisissez un site pour afficher sa journée.")).toBeInTheDocument();
    expect(await screen.findByRole("option", { name: "CAMP-NORD — Camp Nord" })).toBeInTheDocument();
    expect(screen.queryByRole("option", { name: "CAF-SUD — Cafétéria Sud" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("affiche la production du premier repas, ses états écrits, et les surplus à utiliser en priorité", async () => {
    // Act
    const { container } = rendre();

    // Assert
    const lignes = within(await tableau()).getAllByRole("row");
    expect(screen.getByRole("tab", { name: "dîner" })).toHaveAttribute("aria-selected", "true");
    expect(screen.queryByRole("tab", { name: "collation" })).not.toBeInTheDocument();
    expect(lignes[1]).toHaveTextContent("Servi, ajusté");
    expect(screen.getByRole("textbox", { name: "Planifiée, Pâté chinois, en portions" })).toHaveValue("62");
    expect(screen.getByRole("textbox", { name: "Motif de l'écart, Pâté chinois" })).toHaveValue("Bris du four");
    expect(screen.getByRole("link", { name: "Ouvrir la recette : Pâté chinois" })).toHaveAttribute("href", "/planification/recettes/pate");
    expect(screen.getByRole("link", { name: "Saisir les présences réelles" })).toHaveAttribute("href", "/planification/previsions");
    expect(screen.getByText(/Riz pilaf — 12 portions — à utiliser d'ici le 5 décembre 2026/)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("change de repas par les onglets et le clavier", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await tableau();
    screen.getByRole("tab", { name: "dîner" }).focus();

    // Act
    await utilisateur.keyboard("{ArrowRight}");

    // Assert
    expect(await screen.findByRole("heading", { name: "Production du souper" })).toBeInTheDocument();
    expect(screen.getByRole("tab", { name: "souper" })).toHaveFocus();
    expect(screen.getByRole("textbox", { name: "Planifiée, Chili végé, en portions" })).toHaveValue("30");
  });

  it("demande un motif dès que l'écart dépasse le seuil, puis enregistre le repas d'un seul envoi et l'annonce", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { production, container } = rendre();
    await utilisateur.click(await screen.findByRole("tab", { name: "souper" }));
    const produite = await screen.findByRole("textbox", { name: "Produite, Chili végé, en portions" });
    await utilisateur.type(produite, "25");
    await utilisateur.type(screen.getByRole("textbox", { name: "Motif de l'écart, Chili végé" }), "Refus des usagers");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer la production du souper" }));

    // Assert
    expect(await screen.findByText("Production du souper enregistrée.")).toBeInTheDocument();
    expect(production.productions[0]).toEqual({ siteId: "s-camp", jour: JOUR, typeRepasId: "r-souper", lignes: [{ recetteId: "chili",
      nomMets: "Chili végé", planifiee: "30", produite: "25", servie: "", motifEcart: "Refus des usagers" }] });
    expect(await violations(container)).toEqual([]);
  });

  it("ajoute un mets du bottin, le retire tant qu'il n'est pas enregistré, et rend le focus", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre();
    await tableau();
    const ajouter = screen.getByRole("button", { name: "Ajouter un mets" });
    await utilisateur.click(ajouter);
    const modale = screen.getByRole("dialog", { name: "Ajouter un mets au dîner" });
    expect(within(modale).getByRole("button", { name: "Ajouter Pâté chinois" })).toBeDisabled();
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Ajouter Saumon à l'aneth" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(ajouter).toHaveFocus();
    expect(screen.getByRole("textbox", { name: "Planifiée, Saumon à l'aneth, en portions" })).toHaveValue("");
    expect(within(await tableau()).getAllByRole("row")[2]).toHaveTextContent("À enregistrer");
    await utilisateur.click(screen.getByRole("button", { name: "Retirer Saumon à l'aneth" }));
    expect(screen.queryByRole("textbox", { name: "Planifiée, Saumon à l'aneth, en portions" })).not.toBeInTheDocument();
  });

  it("nomme l'erreur du serveur sur le champ de la ligne fautive", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    const planifiee = await screen.findByRole("textbox", { name: "Planifiée, Pâté chinois, en portions" });
    await utilisateur.clear(planifiee);
    await utilisateur.type(planifiee, "x");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer la production du dîner" }));

    // Assert
    expect(await screen.findByText(/Saisissez une quantité planifiée de 0 à 100 000 portions/)).toBeInTheDocument();
    expect(planifiee).toHaveAttribute("aria-invalid", "true");
    expect(screen.getByRole("alert")).toBeInTheDocument();
  });

  it("annonce un refus hors des champs", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ ...DONNEES, refusProduction: new ErreurApi(400, "production.production.lignes-invalides") });
    await tableau();

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer la production du dîner" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Enregistrez de 1 à 30 mets par repas.");
  });

  it("présente la production en lecture seule sans permission d'enregistrer", async () => {
    // Act
    const { container } = rendre(DONNEES, []);

    // Assert
    const lignes = within(await tableau()).getAllByRole("row");
    expect(lignes[1]).toHaveTextContent("Pâté chinois625048Servi, ajustéBris du four");
    expect(screen.queryByRole("textbox", { name: /Planifiée/ })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Ajouter un mets" })).not.toBeInTheDocument();
    expect(screen.queryByRole("link", { name: "Enregistrer un surplus" })).not.toBeInTheDocument();
    expect(screen.queryByRole("link", { name: /Ouvrir la recette/ })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Paramètres" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("mène aux registres en gardant le site, le jour et le repas", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendre();
    await tableau();

    // Act
    await utilisateur.click(screen.getByRole("link", { name: "Enregistrer une perte" }));

    // Assert
    await waitFor(() => expect(routeur.state.location.pathname).toBe("/site/registres"));
    expect(routeur.state.location.search).toBe(`?registre=pertes&siteId=s-camp&jour=${JOUR}&repas=r-diner`);
  });

  it("affiche un autre jour choisi dans le formulaire", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendre();
    await tableau();
    const jour = screen.getByLabelText("Jour");
    await utilisateur.clear(jour);
    await utilisateur.type(jour, "2026-12-01");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Afficher" }));

    // Assert
    await waitFor(() => expect(routeur.state.location.search).toContain("jour=2026-12-01"));
  });

  it("signale l'absence de type de repas désigné et l'absence de mets ou de surplus", async () => {
    // Act
    rendre({ sites: [CAMP], references: { ...REFERENCES, typesRepas: [] } });

    // Assert
    expect(await screen.findByText(/Aucun type de repas n'est désigné pour la production/)).toBeInTheDocument();
  });

  it("dit qu'aucun mets n'est planifié et qu'aucun surplus n'est disponible", async () => {
    // Act
    rendre({ sites: [CAMP], references: REFERENCES });

    // Assert
    expect(await screen.findByText("Aucun mets n'est encore planifié pour ce repas.")).toBeInTheDocument();
    expect(await screen.findByText("Aucun surplus disponible.")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Enregistrer la production du dîner" })).toBeDisabled();
  });

  it("annonce l'échec de lecture des références", async () => {
    // Act
    rendre({ sites: [CAMP], panneReferences: new ErreurApi(404, "production.site.introuvable") });

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Ce site est introuvable.");
  });

  it("remplace les paramètres sur la version lue, et propose de recharger après un conflit", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { production, container } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres" }));
    const seuil = await screen.findByLabelText("Seuil d'écart planifié / produit (%)");
    production.remplacerAilleurs({ seuilEcartPourcentage: 20, dureeConservationSurplusJours: 3, version: 4 });
    await utilisateur.clear(seuil);
    await utilisateur.type(seuil, "15");
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer les paramètres" }));
    expect(await screen.findByText(/Autre personne/)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.click(screen.getByRole("button", { name: /Recharger/ }));
    await screen.findByText("Version courante : seuil de 20 %, conservation de 3 jours.");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(await production.lireParametres()).toEqual({ seuilEcartPourcentage: 15, dureeConservationSurplusJours: 2, version: 5 });
    expect(screen.getByRole("button", { name: "Paramètres" })).toHaveFocus();
  });

  it("annonce un refus des paramètres par champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres" }));
    const seuil = await screen.findByLabelText("Seuil d'écart planifié / produit (%)");
    await utilisateur.clear(seuil);
    await utilisateur.type(seuil, "150");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    expect(await screen.findByText("Saisissez un seuil entier de 0 à 100 %.")).toBeInTheDocument();
  });

  it("annonce l'échec de lecture de la journée et des surplus", async () => {
    // Act
    rendre({ ...DONNEES, pannes: { journee: new ErreurApi(404, "production.site.introuvable"),
      surplus: new ErreurApi(404, "production.site.introuvable") } });

    // Assert
    await waitFor(() => expect(screen.getAllByRole("alert")).toHaveLength(2));
  });

  it("présente en lecture seule une ligne prévue du repas demandé, quantités absentes en tirets", async () => {
    // Act
    rendre(DONNEES, [], `${CHEMIN}&repas=r-souper`);

    // Assert
    const lignes = within(await tableau()).getAllByRole("row");
    expect(screen.getByRole("tab", { name: "souper" })).toHaveAttribute("aria-selected", "true");
    expect(lignes[1]).toHaveTextContent("Chili végé30——Prévu—");
  });

  it("garde le jour affiché quand la date est effacée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendre();
    await tableau();
    await utilisateur.clear(screen.getByLabelText("Jour"));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Afficher" }));

    // Assert
    await waitFor(() => expect(routeur.state.location.search).toBe(`?siteId=s-camp&jour=${JOUR}&repas=`));
  });

  it("annonce le plafond de mets d'un repas, édite une ligne parmi d'autres et ferme la modale en rendant le focus", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const productions = Array.from({ length: 30 }, (_valeur, rang) => ({ ...PREVUE, id: `p${String(rang)}`,
      typeRepasId: "r-diner", recetteId: `m${String(rang)}`, nomMets: `Mets ${String(rang)}` }));
    rendre({ ...DONNEES, journee: { ...JOURNEE, productions } });
    await utilisateur.type(await screen.findByRole("textbox", { name: "Produite, Mets 1, en portions" }), "30");
    const ajouter = screen.getByRole("button", { name: "Ajouter un mets" });
    await utilisateur.click(ajouter);
    expect(screen.getByText("Un repas compte au plus 30 mets.")).toBeInTheDocument();

    // Act
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(ajouter).toHaveFocus();
    expect(screen.getByRole("textbox", { name: "Produite, Mets 1, en portions" })).toHaveValue("30");
    expect(screen.getByRole("textbox", { name: "Produite, Mets 2, en portions" })).toHaveValue("");
  });

  it.each([[[], "Aucun mets actif dans le bottin."], [undefined, "Une erreur inattendue"]])(
    "dit que le bottin est vide ou annonce l'échec de sa lecture", async (mets, attendu) => {
      // Arrange
      const utilisateur = userEvent.setup();
      rendre({ ...DONNEES, mets: mets ?? [], ...(mets === undefined ? { pannes: { mets: new ErreurApi(500, "inconnu") } } : {}) });
      await tableau();

      // Act
      await utilisateur.click(screen.getByRole("button", { name: "Ajouter un mets" }));

      // Assert
      expect(await within(screen.getByRole("dialog")).findByText(new RegExp(attendu))).toBeInTheDocument();
    });

  it("annonce l'échec de lecture des paramètres à l'ouverture", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ ...DONNEES, pannes: { parametres: new ErreurApi(500, "inconnu") } });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres" }));

    // Assert
    expect(await within(screen.getByRole("dialog")).findByRole("alert")).toBeInTheDocument();
  });

  it("annonce l'échec du rechargement des paramètres après un conflit", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { production } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres" }));
    production.remplacerAilleurs({ seuilEcartPourcentage: 20, dureeConservationSurplusJours: 3, version: 4 });
    await utilisateur.click(await screen.findByRole("button", { name: "Enregistrer les paramètres" }));
    await screen.findByText(/Autre personne/);
    production.pannes.set("parametres", new ErreurApi(500, "inconnu"));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: /Recharger/ }));

    // Assert
    await waitFor(() => expect(within(screen.getByRole("dialog")).getAllByRole("alert")).toHaveLength(2));
  });

  it("s'affiche en anglais", async () => {
    // Act
    rendre(DONNEES, TOUS_LES_DROITS, CHEMIN, "en-CA");

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "My day" })).toBeInTheDocument();
    expect(await screen.findByRole("heading", { name: "Production for lunch" })).toBeInTheDocument();
  });
});
