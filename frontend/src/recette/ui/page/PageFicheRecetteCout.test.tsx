import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { COUT_POUDING_SANS_CAUSE, COUT_POULET_SANS_BORNES, CoutRecetteMemoire } from "../../../test/CoutRecetteMemoire";
import { CREPES, POUDING, POULET_A_LA_CREME, RecetteMemoire, SAUTE } from "../../../test/RecetteMemoire";
import { rendreRoute } from "../../../test/rendu";

const POULET = "/planification/recettes/r-poulet";
const SAUTE_AU_CAMP = "/planification/recettes/r-saute?site=s-nord";

function permissions(...ajoutees: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "recette.lire", ...ajoutees];
  return configuration;
}

function rendre(chemin: string, couts = new CoutRecetteMemoire(), langue?: string) {
  return { couts, ...rendreRoute(chemin, { configuration: permissions("cout.lire"), coutRecette: couts,
    recette: new RecetteMemoire({ recettes: [POULET_A_LA_CREME, POUDING, SAUTE, CREPES] }), ...(langue === undefined ? {} : { langue }) }) };
}

async function carte(nom = "Coût"): Promise<HTMLElement> {
  return screen.findByRole("region", { name: nom });
}

async function mettreALEchelle(utilisateur: ReturnType<typeof userEvent.setup>, portions: string): Promise<void> {
  const champ = await screen.findByRole("textbox", { name: "Portions à produire" });
  await utilisateur.clear(champ);
  await utilisateur.type(champ, portions);
  await utilisateur.click(screen.getByRole("button", { name: "Mettre à l'échelle" }));
}

describe("PageFicheRecette — coût de revient (VF-88, EF-02, EF-05, EF-08)", () => {
  it("demande le site avant tout coût, sans rien demander au coût", async () => {
    // Act
    const { couts, container } = rendre(POULET);

    // Assert
    const region = await carte();
    expect(within(region).getByText("Choisissez un site pour lire le coût aux prix de ses fournisseurs.")).toBeInTheDocument();
    expect(screen.getByRole("region", { name: "Mise à l'échelle" })).not.toHaveTextContent("Coût du lot");
    expect(couts.lecturesVersion).toEqual([]);
    expect(await violations(container)).toEqual([]);
  });

  it("chiffre la version au site choisi, lignes expliquées, et le lot de base", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { couts, container, routeur } = rendre(POULET);
    const region = await carte();

    // Act
    await utilisateur.selectOptions(await within(region).findByRole("combobox", { name: "Site des coûts" }), "NORD — Camp Nord");

    // Assert
    expect(await within(region).findByText("7,87 $")).toBeInTheDocument();
    expect(region).toHaveTextContent("Coût de la recette (10 portions)7,87 $Coût par portion0,79 $IntervalleNeutre");
    expect(within(region).getByText("Lait 2 % — Laiterie Boréale : 1,25 $")).toBeInTheDocument();
    expect(screen.getByRole("region", { name: "Mise à l'échelle" })).toHaveTextContent("Coût du lot (10 portions) : 7,87 $");
    expect(couts.lecturesVersion.at(-1)).toEqual({ id: "r-poulet", numero: 2, demande: { siteId: "s-nord", portions: null, substitutions: {} } });
    expect(routeur.state.location.search).toBe("?site=s-nord");
    expect(await violations(container)).toEqual([]);
  });

  it("suit la variante choisie du gabarit, sans créer de recette (EF-02)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { couts, container } = rendre(SAUTE_AU_CAMP);
    const region = await carte();
    await within(region).findByText("Variable (cette variante : Neutre)");

    // Act
    await utilisateur.selectOptions(await screen.findByRole("combobox", { name: "Composante de la ligne 1" }), "d-tofu");

    // Assert
    expect(await within(region).findByText("Variable (cette variante : Moins cher)")).toBeInTheDocument();
    expect(region).toHaveTextContent("Coût de la recette (10 portions)4,95 $Coût par portion0,50 $");
    expect(within(region).getByText("Tofu ferme — Distribution Nord : 4,20 $")).toBeInTheDocument();
    expect(couts.lecturesVersion.at(-1)?.demande.substitutions).toEqual({ 1: "d-tofu" });
    expect(await violations(container)).toEqual([]);
  });

  it("dit « Non disponible » et nomme l'ingrédient sans prix d'une variante, jamais compté à 0 $", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(SAUTE_AU_CAMP);
    const region = await carte();
    await within(region).findByText("0,62 $");

    // Act
    await utilisateur.selectOptions(await screen.findByRole("combobox", { name: "Composante de la ligne 1" }), "d-dinde");

    // Assert
    expect(await within(region).findByText("Dinde hachée : aucun prix au site")).toBeInTheDocument();
    expect(region).toHaveTextContent("Coût de la recette (10 portions)≥ au moins 0,75 $");
    expect(region).toHaveTextContent("Non disponibleMinimum : ≥ au moins 0,08 $Sans coût : Dinde hachée");
    expect(region).toHaveTextContent("Variable (cette variante : Non disponible)");
    expect(await violations(container)).toEqual([]);
  });

  it("nomme par son rang une denrée inconnue, sans fournisseur connu, et un type de plat sans bornes", async () => {
    // Act
    rendre(`${POULET}?site=s-nord`, new CoutRecetteMemoire({ couts: [COUT_POULET_SANS_BORNES] }));

    // Assert
    const region = await carte();
    expect(await within(region).findByText("Ingrédient 1 — fournisseur inconnu : 7,87 $")).toBeInTheDocument();
    expect(region).toHaveTextContent("IntervalleAucun");
  });

  it("tient une ligne sans coût ni cause publiée pour une ligne sans prix", async () => {
    // Act
    rendre("/planification/recettes/r-pouding?site=s-nord", new CoutRecetteMemoire({ couts: [COUT_POUDING_SANS_CAUSE] }));

    // Assert
    expect(await within(await carte()).findByText("Ingrédient 1 : aucun prix au site")).toBeInTheDocument();
  });

  it("écrit le coût du lot à la mise à l'échelle, arrondi une fois (EF-05)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { couts } = rendre(SAUTE_AU_CAMP);
    await within(await carte()).findByText("0,62 $");

    // Act
    await mettreALEchelle(utilisateur, "148");

    // Assert
    const echelle = screen.getByRole("region", { name: "Mise à l'échelle" });
    await waitFor(() => { expect(echelle).toHaveTextContent("Coût du lot (148 portions) : 91,02 $"); });
    expect(couts.lecturesVersion.at(-1)?.demande.portions).toBe(148);
  });

  it("garde le minimum d'un lot partiel", async () => {
    // Act
    rendre("/planification/recettes/r-pouding?site=s-nord");

    // Assert
    const echelle = await screen.findByRole("region", { name: "Mise à l'échelle" });
    await waitFor(() => { expect(echelle).toHaveTextContent("Coût du lot (12 portions) : ≥ au moins 0,00 $"); });
    expect(await carte()).toHaveTextContent("Biscuits à l'avoine : aucun prix au site");
  });

  it("annonce un site hors de la portée, sans coût du lot", async () => {
    // Act
    const { container } = rendre("/planification/recettes/r-poulet?site=s-sud");

    // Assert
    expect(await within(await carte()).findByText("Ce site est introuvable ou hors de votre portée.")).toBeInTheDocument();
    expect(screen.getByRole("region", { name: "Mise à l'échelle" })).not.toHaveTextContent("Coût du lot");
    expect(await violations(container)).toEqual([]);
  });

  it("annonce une version sans coût", async () => {
    // Act
    const { container } = rendre("/planification/recettes/r-crepes?site=s-nord");

    // Assert
    expect(await within(await carte()).findByText("Cette recette ou cette version est introuvable.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("sans cout.lire, n'offre aucune carte du coût et ne demande rien", async () => {
    // Arrange
    const couts = new CoutRecetteMemoire();

    // Act
    rendreRoute(`${POULET}?site=s-nord`, { configuration: permissions(), coutRecette: couts });

    // Assert
    expect(await screen.findByRole("region", { name: "Mise à l'échelle" })).not.toHaveTextContent("Coût du lot");
    expect(screen.queryByRole("region", { name: "Coût" })).not.toBeInTheDocument();
    expect(couts.lecturesVersion).toEqual([]);
  });

  it("écrit le coût en anglais, dans la devise de tenue", async () => {
    // Act
    rendre(`${POULET}?site=s-nord`, new CoutRecetteMemoire({ devise: "EUR" }), "en-CA");

    // Assert
    const region = await carte("Cost");
    expect(await within(region).findByText("Recipe cost (10 servings)")).toBeInTheDocument();
    expect(region).toHaveTextContent("Cost per serving€0.79RangeNeutral");
    expect(screen.getByRole("region", { name: "Scaling" })).toHaveTextContent("Batch cost (10 servings): €7.87");
  });
});
