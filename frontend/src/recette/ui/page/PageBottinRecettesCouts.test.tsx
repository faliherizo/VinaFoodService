import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { COUT_POUDING_SANS_CAUSE, COUT_POULET_SANS_BORNES, CoutRecetteMemoire } from "../../../test/CoutRecetteMemoire";
import { CREPES, POUDING, POULET_A_LA_CREME, RecetteMemoire, SAUTE } from "../../../test/RecetteMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/planification/recettes";
const AU_CAMP = `${CHEMIN}?site=s-nord`;
const RECETTES = [POULET_A_LA_CREME, POUDING, SAUTE, CREPES];

function permissions(...ajoutees: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "recette.lire", ...ajoutees];
  return configuration;
}

function rangee(nom: string): HTMLElement {
  return screen.getByRole("link", { name: nom }).closest("tr") as HTMLElement;
}

function cellule(nom: string, colonne: string): HTMLElement {
  const trouvee = within(rangee(nom)).getAllByRole("cell").find((candidate) => candidate.dataset["libelle"] === colonne);
  if (trouvee === undefined) throw new Error(`aucune colonne ${colonne}`);
  return trouvee;
}

function rendre(chemin: string, couts = new CoutRecetteMemoire(), ...ajoutees: readonly string[]) {
  return { couts, ...rendreRoute(chemin, { configuration: permissions("cout.lire", ...ajoutees), coutRecette: couts,
    recette: new RecetteMemoire({ recettes: RECETTES }) }) };
}

describe("PageBottinRecettes — coût au site (VF-88, EF-08)", () => {
  it("sans site, n'affiche ni ne demande aucun coût", async () => {
    // Act
    const { couts, container } = rendre(CHEMIN);

    // Assert
    expect(await screen.findByText("4 mets")).toBeInTheDocument();
    expect(screen.getByRole("combobox", { name: "Site des coûts" })).toHaveValue("");
    expect(screen.queryByRole("columnheader", { name: "Coût par portion" })).not.toBeInTheDocument();
    expect(couts.lecturesBottin).toEqual([]);
    expect(await violations(container)).toEqual([]);
  });

  it("chiffre la page au site choisi en une lecture groupée : coût par portion, intervalle, gabarit variable", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { couts, container, routeur } = rendre(CHEMIN);
    await screen.findByText("4 mets");

    // Act
    await utilisateur.selectOptions(await screen.findByRole("combobox", { name: "Site des coûts" }), "NORD — Camp Nord");

    // Assert
    await waitFor(() => { expect(cellule("Poulet à la crème", "Coût par portion")).toHaveTextContent("0,79 $"); });
    expect(cellule("Poulet à la crème", "Intervalle")).toHaveTextContent("Neutre");
    expect(cellule("Sauté de protéines", "Coût par portion")).toHaveTextContent("0,62 $");
    expect(cellule("Sauté de protéines", "Intervalle")).toHaveTextContent("Variable");
    expect(cellule("Pouding aux biscuits", "Coût par portion")).toHaveTextContent(
      "Non disponibleMinimum : ≥ au moins 0,00 $Sans coût : Biscuits à l'avoine");
    expect(cellule("Pouding aux biscuits", "Intervalle")).toHaveTextContent("Non disponible");
    expect(cellule("Crêpes", "Coût par portion")).toHaveTextContent("Non disponible");
    expect(couts.lecturesBottin).toEqual([{ siteId: "s-nord", recetteIds: ["r-crepes", "r-pouding", "r-poulet", "r-saute"] }]);
    expect(routeur.state.location.search).toBe("?site=s-nord");
    expect(screen.getByRole("link", { name: "Sauté de protéines" })).toHaveAttribute("href", "/planification/recettes/r-saute?site=s-nord");
    expect(await violations(container)).toEqual([]);
  });

  it("écrit « Aucun » intervalle sans bornes et nomme par son rang l'ingrédient inconnu sans coût", async () => {
    // Act
    rendre(AU_CAMP, new CoutRecetteMemoire({ couts: [COUT_POULET_SANS_BORNES, COUT_POUDING_SANS_CAUSE] }));

    // Assert
    await waitFor(() => { expect(cellule("Poulet à la crème", "Intervalle")).toHaveTextContent("Aucun"); });
    expect(cellule("Pouding aux biscuits", "Coût par portion")).toHaveTextContent("Sans coût : Ingrédient 1");
  });

  it("garde le site quand les filtres s'appliquent", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendre(AU_CAMP);
    await screen.findByText("4 mets");
    await utilisateur.type(screen.getByRole("searchbox", { name: "Rechercher un mets" }), "Sauté");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Rechercher" }));

    // Assert
    await waitFor(() => { expect(routeur.state.location.search).toBe("?recherche=Saut%C3%A9&site=s-nord"); });
    expect(await screen.findByRole("columnheader", { name: "Coût par portion" })).toBeInTheDocument();
  });

  it("revient sans coût quand aucun site n'est choisi", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendre(AU_CAMP);
    await screen.findByRole("columnheader", { name: "Coût par portion" });

    // Act
    await utilisateur.selectOptions(screen.getByRole("combobox", { name: "Site des coûts" }), "");

    // Assert
    await waitFor(() => { expect(screen.queryByRole("columnheader", { name: "Coût par portion" })).not.toBeInTheDocument(); });
    expect(routeur.state.location.search).toBe("");
  });

  it("sans cout.lire, n'offre aucun site et ne demande aucun coût, même avec un site dans l'adresse", async () => {
    // Arrange
    const couts = new CoutRecetteMemoire();

    // Act
    rendreRoute(AU_CAMP, { configuration: permissions(), coutRecette: couts, recette: new RecetteMemoire({ recettes: RECETTES }) });

    // Assert
    expect(await screen.findByText("4 mets")).toBeInTheDocument();
    expect(screen.queryByRole("combobox", { name: "Site des coûts" })).not.toBeInTheDocument();
    expect(screen.queryByRole("columnheader", { name: "Coût par portion" })).not.toBeInTheDocument();
    expect(couts.lecturesBottin).toEqual([]);
  });

  it("annonce un site hors de la portée sans compter aucun coût", async () => {
    // Act
    const { container } = rendre(`${CHEMIN}?site=s-sud`);

    // Assert
    expect(await screen.findByText("Ce site est introuvable ou hors de votre portée.")).toBeInTheDocument();
    expect(cellule("Poulet à la crème", "Coût par portion")).toHaveTextContent("Non disponible");
    expect(await violations(container)).toEqual([]);
  });

  it("annonce une panne de la lecture des sites", async () => {
    // Act
    rendre(CHEMIN, new CoutRecetteMemoire({ panne: new Error("réseau") }));

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });

  it("écrit les montants dans la devise de tenue et en anglais", async () => {
    // Act
    rendreRoute(AU_CAMP, { configuration: permissions("cout.lire"), coutRecette: new CoutRecetteMemoire({ devise: "EUR" }),
      recette: new RecetteMemoire({ recettes: RECETTES }), langue: "en-CA" });

    // Assert
    expect(await screen.findByRole("columnheader", { name: "Cost per serving" })).toBeInTheDocument();
    await waitFor(() => { expect(cellule("Poulet à la crème", "Cost per serving")).toHaveTextContent("€0.79"); });
    expect(cellule("Sauté de protéines", "Range")).toHaveTextContent("Variable");
    expect(cellule("Pouding aux biscuits", "Cost per serving")).toHaveTextContent("Not availableMinimum: ≥ at least €0.00No cost: Biscuits à l'avoine");
  });
});
