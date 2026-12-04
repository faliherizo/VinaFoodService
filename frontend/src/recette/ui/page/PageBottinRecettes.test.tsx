import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { CREPES, POULET_A_LA_CREME, RecetteMemoire, type RecetteStockee } from "../../../test/RecetteMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/planification/recettes";

function permissions(...ajoutees: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "recette.lire", ...ajoutees];
  return configuration;
}

function redacteur(): ConfigurationMemoire {
  return permissions("recette.ecrire");
}

async function saisirDoublon(utilisateur: ReturnType<typeof userEvent.setup>): Promise<void> {
  await utilisateur.type(screen.getByRole("textbox", { name: "Nom du mets (obligatoire)" }), POULET_A_LA_CREME.nom);
  await utilisateur.selectOptions(screen.getByRole("combobox", { name: "Type de plat (obligatoire)" }), "Casserole");
  await utilisateur.type(screen.getByRole("textbox", { name: "Portions de base (obligatoire)" }), "10");
}

function rangee(nom: string): HTMLElement {
  return screen.getByRole("link", { name: nom }).closest("tr") as HTMLElement;
}

describe("PageBottinRecettes — liste", () => {
  it("présente chaque mets : version active, type, portions, allergènes en toutes lettres et état écrit", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { configuration: redacteur() });

    // Assert
    expect(await screen.findByText("3 mets")).toBeInTheDocument();
    expect(screen.getByRole("heading", { level: 1, name: "Bottin de recettes" })).toBeInTheDocument();
    expect(rangee("Poulet à la crème")).toHaveTextContent(
      "Poulet à la crèmev2Casserole10Contient : Lait, Blé et triticale et Sources de glutenActive");
    expect(rangee("Pouding aux biscuits")).toHaveTextContent("v1Végétarien12Contient : Blé et triticale et Œufs · Traces : Noixv2 proposée");
    expect(rangee("Crêpes")).toHaveTextContent("Crêpes—Aucune version activeVégétarien12Aucun allergèneBrouillon");
    expect(screen.getByRole("link", { name: "Poulet à la crème" })).toHaveAttribute("href", "/planification/recettes/r-poulet");
    expect(screen.getByRole("button", { name: "Nouvelle recette" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("sans écriture, n'offre pas la création", async () => {
    // Act
    rendreRoute(CHEMIN, { configuration: permissions() });

    // Assert
    expect(await screen.findByText("3 mets")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Nouvelle recette" })).not.toBeInTheDocument();
  });

  it("annonce une panne de lecture", async () => {
    // Act
    rendreRoute(CHEMIN, { configuration: redacteur(), recette: new RecetteMemoire({ panne: new Error("réseau") }) });

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
  });

  it("pagine le bottin à 20 mets par page", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const recettes: RecetteStockee[] = Array.from({ length: 21 }, (_valeur, rang) => ({ ...CREPES, id: `r-${String(rang)}`,
      nom: `Mets ${String(rang + 10)}` }));
    rendreRoute(CHEMIN, { configuration: redacteur(), recette: new RecetteMemoire({ recettes }) });
    await screen.findByText("21 mets");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: /suivante/i }));

    // Assert
    expect(await screen.findByRole("link", { name: "Mets 30" })).toBeInTheDocument();
    expect(within(screen.getByRole("table")).getAllByRole("link")).toHaveLength(1);
  });
});

describe("PageBottinRecettes — filtres", () => {
  it("applique les filtres combinés, les écrit dans l'adresse et les compte", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new RecetteMemoire();
    const { container, routeur } = rendreRoute(CHEMIN, { configuration: redacteur(), recette: memoire });
    await screen.findByText("3 mets");
    await utilisateur.selectOptions(screen.getByRole("combobox", { name: "Type de plat" }), "Végétarien");
    await utilisateur.selectOptions(screen.getByRole("combobox", { name: "Allergène exclu" }), "Noix");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Rechercher" }));

    // Assert
    expect(await screen.findByText("1 mets")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Crêpes" })).toBeInTheDocument();
    expect(routeur.state.location.search).toBe("?typePlatId=t-veg&allergeneExcluId=a-noix");
    expect(screen.getByText("Filtres (2 appliqués)")).toBeInTheDocument();
    expect(screen.getByRole("combobox", { name: "Type de plat" })).toHaveValue("t-veg");
    expect(await violations(container)).toEqual([]);
  });

  it("ouvre le bottin filtré depuis l'adresse", async () => {
    // Act
    rendreRoute(`${CHEMIN}?recherche=poulet&etat=ACTIVE`, { configuration: redacteur() });

    // Assert
    expect(await screen.findByText("1 mets")).toBeInTheDocument();
    expect(screen.getByRole("searchbox", { name: "Rechercher un mets" })).toHaveValue("poulet");
    expect(screen.getByRole("combobox", { name: "État" })).toHaveValue("ACTIVE");
  });

  it("propose d'effacer les filtres quand aucun mets ne correspond", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendreRoute(`${CHEMIN}?recherche=lasagne`, { configuration: redacteur() });
    await screen.findByText("Aucune recette ne correspond aux filtres.");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Effacer les filtres" }));

    // Assert
    expect(await screen.findByText("3 mets")).toBeInTheDocument();
    expect(routeur.state.location.search).toBe("");
  });
});

describe("PageBottinRecettes — nouvelle recette", () => {
  it("crée la recette et ouvre sa fiche", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendreRoute(CHEMIN, { configuration: redacteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Nouvelle recette" }));
    const modale = screen.getByRole("dialog", { name: "Nouvelle recette" });
    await utilisateur.type(within(modale).getByRole("textbox", { name: "Nom du mets (obligatoire)" }), "Lasagne");
    await utilisateur.selectOptions(within(modale).getByRole("combobox", { name: "Type de plat (obligatoire)" }), "Casserole");
    await utilisateur.type(within(modale).getByRole("textbox", { name: "Portions de base (obligatoire)" }), "24");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Créer la recette" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Lasagne" })).toBeInTheDocument();
    expect(routeur.state.location.pathname).toBe("/planification/recettes/r-4");
  });

  it("nomme chaque champ refusé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { configuration: redacteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Nouvelle recette" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Créer la recette" }));

    // Assert
    expect(await screen.findByText("Saisissez un nom de mets de 2 à 120 caractères, sans caractère de contrôle.")).toBeInTheDocument();
    expect(screen.getByText("Choisissez un type de plat en vigueur.")).toBeInTheDocument();
    expect(screen.getByText("Saisissez un nombre entier de portions de 1 à 10 000.")).toBeInTheDocument();
    expect(screen.getByRole("textbox", { name: "Nom du mets (obligatoire)" })).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
  });

  it("refuse un mets déjà existant et propose d'ouvrir la recette existante", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { configuration: redacteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Nouvelle recette" }));
    await saisirDoublon(utilisateur);

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Créer la recette" }));

    // Assert
    expect(await screen.findByText("Une recette porte déjà ce nom de mets : ouvrez-la pour en proposer une nouvelle version.")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Ouvrir la recette existante" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("mène du doublon au bottin filtré par son nom", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendreRoute(CHEMIN, { configuration: redacteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Nouvelle recette" }));
    await saisirDoublon(utilisateur);
    await utilisateur.click(screen.getByRole("button", { name: "Créer la recette" }));
    const lien = await screen.findByRole("link", { name: "Ouvrir la recette existante" });

    // Act
    await utilisateur.click(lien);

    // Assert
    expect(await screen.findByText("1 mets")).toBeInTheDocument();
    expect(routeur.state.location.search).toBe("?recherche=Poulet+%C3%A0+la+cr%C3%A8me");
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("se ferme sans rien créer", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { configuration: redacteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Nouvelle recette" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: /fermer/i }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });
});
