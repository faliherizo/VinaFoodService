import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import type { MenuDuJour, RepasDuJour } from "../../domaine/modele/MenuDuJour";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { MenuMemoire } from "../../../test/MenuMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/resident/menu-du-jour";
const CAMP = { id: "s-camp", nom: "Camp du lac" };
const CAFETERIA = { id: "s-cafe", nom: "Cafétéria centrale" };
const LAIT = { id: "a-lait", libelles: { "fr-CA": "Lait", "en-CA": "Milk" } };
const ARACHIDES = { id: "a-arachides", libelles: { "fr-CA": "Arachides", "en-CA": "Peanuts" } };
const OEUFS = { id: "a-oeufs", libelles: { "fr-CA": "Œufs", "en-CA": "Eggs" } };
const DINER: RepasDuJour = { typeRepasId: "t-diner", libelles: { "fr-CA": "Dîner", "en-CA": "Lunch" }, mets: [
  { recetteId: "m-saute", nom: "Sauté de légumes", typePlat: { id: "tp-plat", libelles: { "fr-CA": "Plat principal", "en-CA": "Main" } },
    allergenes: [{ ...OEUFS, presence: "CONTIENT" }, { ...LAIT, presence: "CONTIENT" }, { ...ARACHIDES, presence: "TRACES" }] },
  { recetteId: "m-salade", nom: "Salade verte", typePlat: null, allergenes: [] }] };
const SOUPER: RepasDuJour = { typeRepasId: "t-souper", libelles: { "fr-CA": "Souper", "en-CA": "Supper" }, mets: [
  { recetteId: "m-ragout", nom: "Ragoût", typePlat: null, allergenes: [{ ...LAIT, presence: "TRACES" }] }] };

/** Fenêtre de trois jours autour du 18 décembre 2026 ; seul le 18 est publié. */
function menuDe(siteId: string, jour: string): MenuDuJour {
  const site = siteId === CAFETERIA.id ? CAFETERIA : CAMP;
  const lu = jour === "" ? "2026-12-18" : jour;
  return { site, sites: [CAMP, CAFETERIA], jour: lu, aujourdhui: "2026-12-18",
    precedent: lu === "2026-12-17" ? null : "2026-12-17", suivant: lu === "2026-12-19" ? null : "2026-12-19",
    publie: lu === "2026-12-18", repas: lu === "2026-12-18" ? [DINER, SOUPER] : [] };
}

function avec(...permissions: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "menu.consulter-jour", ...permissions];
  return configuration;
}

function rendre(menu: MenuMemoire, chemin = CHEMIN, ...permissions: readonly string[]) {
  return rendreRoute(chemin, { menu, configuration: avec(...permissions) });
}

describe("PageMenuDuJour — menu du jour de l'espace résident (VF-42)", () => {
  it("affiche le menu d'aujourd'hui du premier site : onglets des repas, plats, types et allergènes écrits", async () => {
    // Arrange
    const menu = new MenuMemoire([], { menuDuJour: menuDe });

    // Act
    const { container } = rendre(menu);

    // Assert
    expect(await screen.findByRole("heading", { level: 2, name: "vendredi 18 décembre 2026 (aujourd'hui)" })).toBeInTheDocument();
    expect(screen.getByRole("tab", { name: "Dîner" })).toHaveAttribute("aria-selected", "true");
    const panneau = screen.getByRole("tabpanel");
    const saute = within(panneau).getByRole("article", { name: "Sauté de légumes" });
    expect(saute).toHaveTextContent("Type : Plat principal");
    expect(saute).toHaveTextContent("Allergènes : Lait, Œufs");
    expect(saute).toHaveTextContent("Traces possibles : Arachides");
    const salade = within(panneau).getByRole("article", { name: "Salade verte" });
    expect(salade).toHaveTextContent("Aucun allergène déclaré");
    expect(salade).not.toHaveTextContent("Type :");
    expect(screen.queryByRole("link", { name: "Demander un service de traiteur" })).not.toBeInTheDocument();
    expect(menu.demandesMenuDuJour).toEqual([{ siteId: "", jour: "" }]);
    expect(await violations(container)).toEqual([]);
  });

  it("passe d'un repas à l'autre au clavier, et garde le repas choisi dans l'adresse", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, routeur } = rendre(new MenuMemoire([], { menuDuJour: menuDe }));
    await utilisateur.click(await screen.findByRole("tab", { name: "Dîner" }));

    // Act
    await utilisateur.keyboard("{ArrowRight}");

    // Assert
    expect(screen.getByRole("tab", { name: "Souper" })).toHaveFocus();
    expect(screen.getByRole("tab", { name: "Souper" })).toHaveAttribute("aria-selected", "true");
    expect(within(screen.getByRole("tabpanel")).getByRole("article", { name: "Ragoût" })).toHaveTextContent(
      "Aucun allergène déclaréTraces possibles : Lait");
    expect(routeur.state.location.search).toBe("?repas=t-souper");
    await utilisateur.keyboard("{End}{Home}{Enter}");
    expect(screen.getByRole("tab", { name: "Dîner" })).toHaveFocus();
    expect(await violations(container)).toEqual([]);
  });

  it("change de jour sans perdre le focus ; au bord de la fenêtre la commande reste atteignable mais inactive", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const menu = new MenuMemoire([], { menuDuJour: menuDe });
    const { container, routeur } = rendre(menu);
    const suivant = await screen.findByRole("button", { name: "Jour suivant" });

    // Act
    await utilisateur.click(suivant);

    // Assert
    expect(await screen.findByRole("heading", { level: 2, name: "samedi 19 décembre 2026" })).toBeInTheDocument();
    expect(screen.getByText("Le menu de ce jour n'est pas encore publié.")).toBeInTheDocument();
    expect(screen.getByRole("status")).toHaveTextContent("Menu du samedi 19 décembre 2026 à Camp du lac");
    expect(screen.getByRole("button", { name: "Jour suivant" })).toHaveFocus();
    expect(screen.getByRole("button", { name: "Jour suivant" })).toHaveAttribute("aria-disabled", "true");
    await utilisateur.click(screen.getByRole("button", { name: "Jour suivant" }));
    expect(routeur.state.location.search).toBe("?site=s-camp&jour=2026-12-19");
    expect(await violations(container)).toEqual([]);
    await utilisateur.click(screen.getByRole("button", { name: "Aujourd'hui" }));
    expect(await screen.findByRole("heading", { level: 2, name: /aujourd'hui/ })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Aujourd'hui" })).toHaveAttribute("aria-disabled", "true");
    expect(menu.demandesMenuDuJour.at(-1)).toEqual({ siteId: "s-camp", jour: "2026-12-18" });
  });

  it("revient au jour précédent, puis change de site en revenant à aujourd'hui et au premier repas", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const menu = new MenuMemoire([], { menuDuJour: menuDe });
    const { routeur } = rendre(menu, `${CHEMIN}?repas=t-souper`);
    await utilisateur.click(await screen.findByRole("button", { name: "Jour précédent" }));
    expect(await screen.findByRole("heading", { level: 2, name: "jeudi 17 décembre 2026" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Jour précédent" })).toHaveAttribute("aria-disabled", "true");
    await utilisateur.selectOptions(screen.getByRole("combobox", { name: "Site" }), "s-cafe");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Afficher le menu" }));

    // Assert
    expect(await screen.findByRole("tab", { name: "Dîner" })).toHaveAttribute("aria-selected", "true");
    expect(routeur.state.location.search).toBe("?site=s-cafe");
    expect(menu.demandesMenuDuJour.at(-1)).toEqual({ siteId: "s-cafe", jour: "" });
  });

  it("nomme le site unique sans liste de choix, et dit qu'un jour publié sans repas n'en sert aucun", async () => {
    // Arrange
    const menu = new MenuMemoire([], { menuDuJour: () => ({ ...menuDe("", ""), sites: [CAMP], repas: [] }) });

    // Act
    const { container } = rendre(menu, CHEMIN, "traiteur.demander");

    // Assert
    expect(await screen.findByText("Site : Camp du lac")).toBeInTheDocument();
    expect(screen.queryByRole("combobox", { name: "Site" })).not.toBeInTheDocument();
    expect(screen.getByText("Aucun repas n'est servi ce jour.")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Demander un service de traiteur" })).toHaveAttribute("href", "/resident/traiteur/nouvelle");
    expect(await violations(container)).toEqual([]);
  });

  it("dit qu'aucun site n'est consultable", async () => {
    // Act
    const { container } = rendre(new MenuMemoire());

    // Assert
    expect(await screen.findByText("Aucun site ne vous donne accès à son menu du jour.")).toBeInTheDocument();
    expect(screen.queryByRole("navigation", { name: "Changer de jour" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("annonce l'échec de la lecture (site hors de la portée)", async () => {
    // Arrange
    const menu = new MenuMemoire([], { menuDuJour: () => { throw new ErreurApi(404, "menu.site.introuvable"); } });

    // Act
    const { container } = rendre(menu, `${CHEMIN}?site=s-autre`);

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("écrit le menu en anglais", async () => {
    // Arrange
    const configuration = avec();
    const menu = new MenuMemoire([], { menuDuJour: menuDe });

    // Act
    rendreRoute(CHEMIN, { menu, configuration, langue: "en-CA" });

    // Assert
    expect(await screen.findByRole("heading", { level: 2, name: "Friday, December 18, 2026 (today)" })).toBeInTheDocument();
    expect(screen.getByRole("tab", { name: "Lunch" })).toBeInTheDocument();
    expect(screen.getByRole("article", { name: "Sauté de légumes" })).toHaveTextContent("Allergens: Eggs, Milk");
  });
});
