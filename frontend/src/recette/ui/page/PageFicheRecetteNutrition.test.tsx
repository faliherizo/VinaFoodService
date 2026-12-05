import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { NUTRITION_POULET, NUTRITION_VIDE, NutritionMemoire } from "../../../test/NutritionMemoire";
import { G, RecetteMemoire, SAUTE } from "../../../test/RecetteMemoire";
import { rendreRoute } from "../../../test/rendu";

const POULET = "/planification/recettes/r-poulet";
const SAUTE_CHEMIN = "/planification/recettes/r-saute";
/** Lecture de la valeur faite avant une désignation concurrente : la carte offre encore la commande. */
const NUTRITION_NON_DESIGNEE = { ...NUTRITION_POULET, uniteMasseDesignee: false, nutriments: [], exclus: [] };

function permissions(...ajoutees: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "recette.lire", ...ajoutees];
  return configuration;
}

async function carte(): Promise<HTMLElement> {
  return screen.findByRole("region", { name: "Valeur nutritive" });
}

function rangee(region: HTMLElement, nutriment: string): HTMLElement {
  const trouvee = within(region).getByRole("rowheader", { name: nutriment }).closest("tr");
  if (trouvee === null) throw new Error(`aucune rangée ${nutriment}`);
  return trouvee;
}

describe("PageFicheRecette — valeur nutritive (VF-05b, EF-30)", () => {
  it("présente la valeur par portion arrondie, le % de la valeur quotidienne et ce qui manque, écrit", async () => {
    // Arrange
    const { container } = rendreRoute(POULET, { configuration: permissions() });

    // Act
    const region = await carte();

    // Assert
    expect(await within(region).findByRole("table", { name: "Par portion (recette de 10 portions)" })).toBeInTheDocument();
    expect(rangee(region, "Énergie")).toHaveTextContent(/210\skcal.*Sans valeur quotidienne/);
    expect(rangee(region, "Protéines")).toHaveTextContent("Incomplet : manque Lait 2 % et Farine tout usage");
    expect(rangee(region, "Calcium")).toHaveTextContent(/60\smg.*5\s%/);
    expect(within(region).getByText("Farine tout usage : aucune valeur nutritive déclarée au catalogue")).toBeInTheDocument();
    expect(within(region).getByText(/Arrondis de l'étiquette : Santé Canada\. Valeurs quotidiennes : Santé Canada\./)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("suit la composante choisie du gabarit, sans créer de recette (EF-02)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const nutrition = new NutritionMemoire();
    rendreRoute(SAUTE_CHEMIN, { configuration: permissions(), nutrition, recette: new RecetteMemoire({ recettes: [SAUTE] }) });
    await carte();

    // Act
    await utilisateur.selectOptions(await screen.findByRole("combobox", { name: "Composante de la ligne 1" }), "d-tofu");

    // Assert
    await waitFor(() => { expect(rangee(screen.getByRole("region", { name: "Valeur nutritive" }), "Énergie")).toHaveTextContent(/200\skcal/); });
    expect(nutrition.lectures.at(-1)).toEqual({ id: "r-saute", numero: 1, substitutions: { 1: "d-tofu" } });
    expect(screen.getByText("Lait 2 % : ne se convertit pas en grammes")).toBeInTheDocument();
  });

  it("dit qu'aucun ingrédient pesable ne déclare de valeurs", async () => {
    // Arrange
    const nutrition = new NutritionMemoire({ uniteMasseId: G.id, nutrition: NUTRITION_VIDE });

    // Act
    rendreRoute(POULET, { configuration: permissions(), nutrition });

    // Assert
    expect(await within(await carte()).findByText("Aucun ingrédient pesable ne déclare de valeurs nutritives.")).toBeInTheDocument();
  });

  it("annonce l'unité non désignée sans commande à qui ne peut pas approuver", async () => {
    // Arrange
    const nutrition = new NutritionMemoire({});

    // Act
    const { container } = rendreRoute(POULET, { configuration: permissions("recette.ecrire"), nutrition });

    // Assert
    const region = await carte();
    expect(await within(region).findByText(/se calculera quand une personne autorisée aura désigné/)).toBeInTheDocument();
    expect(within(region).queryByRole("button")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("offre la désignation à qui approuve, carte sans violation", async () => {
    // Arrange
    const nutrition = new NutritionMemoire({});

    // Act
    const { container } = rendreRoute(POULET, { configuration: permissions("recette.approuver"), nutrition });

    // Assert
    expect(await within(await carte()).findByRole("button", { name: "Désigner l'unité de masse" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("ouvre la modale de désignation sans violation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(POULET, { configuration: permissions("recette.approuver"), nutrition: new NutritionMemoire({}) });
    const commande = await within(await carte()).findByRole("button", { name: "Désigner l'unité de masse" });

    // Act
    await utilisateur.click(commande);

    // Assert
    expect(await screen.findByRole("dialog", { name: "Unité de masse « gramme »" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("fait désigner l'unité « gramme » par qui approuve, puis calcule la valeur", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const nutrition = new NutritionMemoire({});
    rendreRoute(POULET, { configuration: permissions("recette.approuver"), nutrition });
    await utilisateur.click(await within(await carte()).findByRole("button", { name: "Désigner l'unité de masse" }));
    const dialogue = await screen.findByRole("dialog", { name: "Unité de masse « gramme »" });
    await utilisateur.selectOptions(await within(dialogue).findByRole("combobox", { name: "Unité qui vaut un gramme" }), G.id);

    // Act
    await utilisateur.click(within(dialogue).getByRole("button", { name: "Désigner cette unité" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).not.toBeInTheDocument(); });
    expect(nutrition.designations).toEqual([{ uniteMasseId: G.id, version: 0 }]);
    expect(await within(await carte()).findByRole("rowheader", { name: "Énergie" })).toBeInTheDocument();
  });

  it("annonce une désignation concurrente sans fermer la modale", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const nutrition = new NutritionMemoire({});
    nutrition.conflit = true;
    const { container } = rendreRoute(POULET, { configuration: permissions("recette.approuver"), nutrition });
    await utilisateur.click(await within(await carte()).findByRole("button", { name: "Désigner l'unité de masse" }));
    const dialogue = await screen.findByRole("dialog");
    await within(dialogue).findByRole("combobox", { name: "Unité qui vaut un gramme" });

    // Act
    await utilisateur.click(within(dialogue).getByRole("button", { name: "Désigner cette unité" }));

    // Assert
    expect(await within(dialogue).findByText(/Julie Gagnon/)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("présélectionne l'unité déjà désignée quand une désignation concurrente précède la lecture", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const nutrition = new NutritionMemoire({ uniteMasseId: G.id, nutrition: NUTRITION_NON_DESIGNEE });
    rendreRoute(POULET, { configuration: permissions("recette.approuver"), nutrition });

    // Act
    await utilisateur.click(await within(await carte()).findByRole("button", { name: "Désigner l'unité de masse" }));

    // Assert
    expect(await within(await screen.findByRole("dialog")).findByRole("combobox", { name: "Unité qui vaut un gramme" })).toHaveValue(G.id);
  });

  it("rapporte une panne de lecture de la valeur nutritive", async () => {
    // Arrange
    const nutrition = new NutritionMemoire({ panne: new ErreurApi(503, "commun.service.indisponible") });

    // Act
    const { container } = rendreRoute(POULET, { configuration: permissions("recette.approuver"), nutrition });

    // Assert
    expect(await within(await carte()).findByRole("alert")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("rapporte dans la modale une panne de lecture des paramètres", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const nutrition = new NutritionMemoire({ panneParametres: new ErreurApi(503, "commun.service.indisponible") });
    const { container } = rendreRoute(POULET, { configuration: permissions("recette.approuver"), nutrition });

    // Act
    await utilisateur.click(await within(await carte()).findByRole("button", { name: "Désigner l'unité de masse" }));

    // Assert
    expect(await within(await screen.findByRole("dialog")).findByRole("alert")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });
});
