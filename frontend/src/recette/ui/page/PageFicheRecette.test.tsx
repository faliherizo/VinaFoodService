import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { CREPES, POULET_A_LA_CREME, RecetteMemoire, SAUTE } from "../../../test/RecetteMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { Recette, Substitutions, VersionRecette } from "../../domaine/modele/Recette";

const POULET = "/planification/recettes/r-poulet";
const POUDING = "/planification/recettes/r-pouding";
const CREPES_CHEMIN = "/planification/recettes/r-crepes";

/** Doublure dont la recette ou la version lue est retouchée, pour les cas que le jeu de données ne produit pas. */
class RecetteRetouchee extends RecetteMemoire {
  constructor(private readonly retouches: { readonly recette?: Partial<Recette>; readonly version?: Partial<VersionRecette> | Error }) {
    super();
  }

  override async lireRecette(id: string): Promise<Recette> {
    return { ...await super.lireRecette(id), ...this.retouches.recette };
  }

  override async lireVersion(id: string, numero: number, portions: number | null, substitutions: Substitutions): Promise<VersionRecette> {
    const retouche = this.retouches.version;
    if (retouche instanceof Error) throw retouche;
    return { ...await super.lireVersion(id, numero, portions, substitutions), ...retouche };
  }
}

function permissions(...ajoutees: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "recette.lire", ...ajoutees];
  return configuration;
}

function responsable(): ConfigurationMemoire {
  return permissions("recette.ecrire", "recette.proposer", "recette.approuver");
}

function commandes(): HTMLElement {
  return screen.getByRole("group", { name: "Commandes de la recette" });
}

function rangee(nom: string): HTMLElement {
  return screen.getByRole("rowheader", { name: new RegExp(nom) }).closest("tr") as HTMLElement;
}

async function ouvrirActivation(utilisateur: ReturnType<typeof userEvent.setup>): Promise<HTMLElement> {
  await utilisateur.click(await screen.findByRole("button", { name: "Activer le brouillon" }));
  return screen.getByRole("dialog");
}

describe("PageFicheRecette — lecture", () => {
  it("présente la version active : en-tête, ingrédients, préparation, allergènes calculés, service, rendement et historique", async () => {
    // Act
    const { container } = rendreRoute(POULET, { configuration: responsable() });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Poulet à la crème" })).toBeInTheDocument();
    expect(await screen.findByText("Ingrédients pour 10 portions, facteur 1")).toBeInTheDocument();
    expect(container.querySelector(".sous-titre-recette")).toHaveTextContent("Version 2ActiveCasserole");
    expect(within(commandes()).getAllByRole("button").map((bouton) => bouton.textContent)).toEqual(["Nouvelle version", "Modifier la fiche",
      "Imprimer"]);
    expect(rangee("Poitrine de poulet")).toHaveTextContent(/Poitrine de poulet désosséeen dés.*1,5\skg.*1,5\skg.*1,5\skg/);
    expect(rangee("Lait 2 %")).toHaveTextContent(/500\sml.*500\sml.*0,5\sl/);
    expect(screen.getByText("Contient : Lait (Lait 2 %)")).toBeInTheDocument();
    expect(screen.getByText("Contient : Sources de gluten (Farine tout usage)")).toBeInTheDocument();
    expect(screen.getByText("1 × Louche n° 6")).toBeInTheDocument();
    expect(screen.getByText("250 ml")).toBeInTheDocument();
    expect(screen.getByText("85,5 %")).toBeInTheDocument();
    expect(screen.getByText("Garder à 60 °C ou plus").tagName).toBe("STRONG");
    expect(screen.getByText("Four")).toBeInTheDocument();
    expect(screen.getByText("180 °C")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Version 2" })).toHaveAttribute("aria-current", "true");
    expect(screen.getByRole("link", { name: "Version 1" })).toHaveAttribute("href", `${POULET}?version=1`);
    expect(await violations(container)).toEqual([]);
  });

  it("présente une version vide : rien n'est laissé en blanc", async () => {
    // Act
    rendreRoute(CREPES_CHEMIN, { configuration: responsable() });

    // Assert
    expect(await screen.findByText("Aucun ingrédient.")).toBeInTheDocument();
    expect(screen.getByText("Aucune étape.")).toBeInTheDocument();
    expect(screen.getByText("Aucune consigne de maintien.")).toBeInTheDocument();
    expect(screen.getByText("Aucun allergène déclaré par les denrées.")).toBeInTheDocument();
    expect(screen.getByText("Aucun ustensile.")).toBeInTheDocument();
    expect(screen.getAllByText("Non précisé")).toHaveLength(7);
    expect(screen.getByText(/Brouillon · créée le/)).toBeInTheDocument();
  });

  it("signale une conversion absente, une unité principale non précisée et des traces sans source", async () => {
    // Arrange
    const ingredient = { rang: 1, denreeId: "d", code: "D", nom: "Sel", categorieId: null, composantes: [], quantite: 2, uniteId: "u-g", precision: null, quantiteAProduire: 2,
      enUnitePrincipale: null, conversionAbsente: true };
    const recette = new RecetteRetouchee({ version: { ingredients: [ingredient, { ...ingredient, rang: 2, nom: "Poivre", conversionAbsente: false }],
      allergenes: [{ allergeneId: "a-noix", presence: "TRACES", denrees: [] }] } });

    // Act
    rendreRoute(POULET, { configuration: responsable(), recette });

    // Assert
    expect(await screen.findByText("Traces : Noix")).toBeInTheDocument();
    expect(rangee("Sel")).toHaveTextContent("Conversion absente");
    expect(rangee("Poivre")).toHaveTextContent("Non précisé");
  });

  it("présente une version remplacée en lecture seule, sans commande", async () => {
    // Act
    const { container } = rendreRoute(`${POULET}?version=1`, { configuration: responsable() });

    // Assert
    expect(await screen.findByRole("note")).toHaveTextContent(/^Version 1, remplacée le 2026-11-0\d : lecture seule\.Voir la version active$/);
    expect(screen.getByRole("link", { name: "Voir la version active" })).toHaveAttribute("href", POULET);
    expect(screen.queryByRole("group", { name: "Commandes de la recette" })).not.toBeInTheDocument();
    expect(screen.getByText("40 min")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("date le bandeau de la création d'une version remplacée sans date de remplacement", async () => {
    // Arrange
    const recette = new RecetteRetouchee({ version: { remplaceeLe: null, creeeLe: "2026-10-01T15:00:00Z" } });

    // Act
    rendreRoute(`${POULET}?version=1`, { configuration: responsable(), recette });

    // Assert
    expect(await screen.findByRole("note")).toHaveTextContent(/remplacée le 2026-10-01/);
  });

  it("ne mène pas à une version active absente depuis le bandeau", async () => {
    // Arrange
    const recette = new RecetteRetouchee({ recette: { versionActive: null } });

    // Act
    rendreRoute(`${POULET}?version=1`, { configuration: responsable(), recette });

    // Assert
    expect(await screen.findByRole("note")).toBeInTheDocument();
    expect(screen.queryByRole("link", { name: "Voir la version active" })).not.toBeInTheDocument();
  });

  it("annonce une recette sans version", async () => {
    // Arrange
    const recette = new RecetteMemoire({ recettes: [{ ...CREPES, versions: [] }] });

    // Act
    rendreRoute(CREPES_CHEMIN, { configuration: responsable(), recette });

    // Assert
    expect(await screen.findByText("Cette recette n'a aucune version.")).toBeInTheDocument();
  });

  it("annonce une recette introuvable", async () => {
    // Act
    rendreRoute("/planification/recettes/r-inconnue", { configuration: responsable() });

    // Assert
    expect(await screen.findByText("Cette recette est introuvable.")).toBeInTheDocument();
  });

  it("annonce une version illisible", async () => {
    // Arrange
    const recette = new RecetteRetouchee({ version: new ErreurApi(404, "recette.version.introuvable") });

    // Act
    rendreRoute(POULET, { configuration: responsable(), recette });

    // Assert
    expect(await screen.findByText("Cette version de la recette est introuvable.")).toBeInTheDocument();
  });

  it("sans permission d'écriture, n'offre que l'impression", async () => {
    // Act
    rendreRoute(POUDING, { configuration: permissions() });

    // Assert
    expect(await screen.findByText("Ingrédients pour 12 portions, facteur 1")).toBeInTheDocument();
    expect(within(commandes()).getAllByRole("button").map((bouton) => bouton.textContent)).toEqual(["Imprimer"]);
    expect(within(commandes()).queryByRole("link")).not.toBeInTheDocument();
  });
});

describe("PageFicheRecette — mise à l'échelle", () => {
  it("relit la version pour 148 portions, affiche le facteur et annonce les quantités recalculées", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new RecetteMemoire();
    const { container } = rendreRoute(POULET, { configuration: responsable(), recette: memoire });
    const champ = await screen.findByRole("textbox", { name: "Portions à produire" });
    await utilisateur.clear(champ);
    await utilisateur.type(champ, "148");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Mettre à l'échelle" }));

    // Assert
    expect(await screen.findByText("Quantités recalculées pour 148 portions, facteur 14,8.")).toBeInTheDocument();
    expect(screen.getByText("Ingrédients pour 148 portions, facteur 14,8")).toBeInTheDocument();
    expect(screen.getByText("Facteur × 14,8")).toBeInTheDocument();
    expect(rangee("Poitrine de poulet")).toHaveTextContent(/22,2\skg/);
    expect(rangee("Lait 2 %")).toHaveTextContent(/7\s400\sml.*7,4\sl/);
    expect(rangee("Farine")).toHaveTextContent(/0,888\skg/);
    expect(memoire.lectures.at(-1)).toEqual({ numero: 2, portions: 148, substitutions: {} });
    expect(await violations(container)).toEqual([]);
  });

  it("refuse des portions hors bornes sans relire la version", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new RecetteMemoire();
    rendreRoute(POULET, { configuration: responsable(), recette: memoire });
    const champ = await screen.findByRole("textbox", { name: "Portions à produire" });
    await utilisateur.clear(champ);
    await utilisateur.type(champ, "100001");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Mettre à l'échelle" }));

    // Assert
    expect(screen.getByText("Saisissez un nombre entier de portions à produire de 1 à 100 000.")).toBeInTheDocument();
    expect(champ).toHaveAttribute("aria-invalid", "true");
    expect(memoire.lectures.every((lecture) => lecture.portions === null)).toBe(true);
  });
});

describe("PageFicheRecette — versions", () => {
  it("ouvre une nouvelle version et mène à son brouillon", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendreRoute(POULET, { configuration: responsable() });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Nouvelle version" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Brouillon de Poulet à la crème — version 3" })).toBeInTheDocument();
    expect(routeur.state.location.pathname).toBe(`${POULET}/brouillon`);
  });

  it("annonce une édition concurrente à l'ouverture d'une version, puis relit la recette", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new RecetteMemoire();
    memoire.conflit = true;
    rendreRoute(POULET, { configuration: responsable(), recette: memoire });
    await utilisateur.click(await screen.findByRole("button", { name: "Nouvelle version" }));
    await screen.findByText("Modifié entre-temps par une autre personne");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Recharger la version courante" }));

    // Assert
    expect(screen.queryByText("Modifié entre-temps par une autre personne")).not.toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Nouvelle version" })).toBeEnabled();
  });

  it("annonce le refus d'ouvrir une version", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const recette = new RecetteRetouchee({ recette: { versionBrouillon: null, versionActive: 1 } });
    rendreRoute(CREPES_CHEMIN, { configuration: responsable(), recette });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Nouvelle version" }));

    // Assert
    expect(await screen.findByText("Un brouillon est déjà ouvert pour cette recette : modifiez-le plutôt que d'en ouvrir un autre.")).toBeInTheDocument();
  });

  it("avec un brouillon proposé, mène à sa modification et propose son activation", async () => {
    // Act
    rendreRoute(POUDING, { configuration: responsable() });

    // Assert
    expect(await screen.findByRole("link", { name: "Modifier le brouillon" })).toHaveAttribute("href", `${POUDING}/brouillon`);
    expect(within(commandes()).getAllByRole("button").map((bouton) => bouton.textContent)).toEqual(["Activer le brouillon", "Modifier la fiche",
      "Imprimer"]);
  });
});

describe("PageFicheRecette — activation", () => {
  it("demande confirmation en nommant la version remplacée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(POUDING, { configuration: responsable() });

    // Act
    const modale = await ouvrirActivation(utilisateur);

    // Assert
    expect(modale).toHaveAccessibleName("Activer la version 2");
    expect(within(modale).getByText(/La version 2 deviendra la seule version active de « Pouding aux biscuits »/)).toBeInTheDocument();
    expect(within(modale).getByText("La version 1 sera remplacée : elle restera consultable, sans jamais être modifiée.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("active le brouillon : la fiche présente la nouvelle version active", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(POUDING, { configuration: responsable() });
    const modale = await ouvrirActivation(utilisateur);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Activer la version 2" }));

    // Assert
    expect(await screen.findByText(/Remplacée · créée le/)).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(container.querySelector(".sous-titre-recette")).toHaveTextContent("Version 2ActiveVégétarien");
    expect(within(commandes()).getByRole("button", { name: "Nouvelle version" })).toBeInTheDocument();
  });

  it("affiche dans la modale le refus d'un brouillon incomplet", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CREPES_CHEMIN, { configuration: responsable() });
    const modale = await ouvrirActivation(utilisateur);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Activer la version 1" }));

    // Assert
    expect(await within(modale).findByText("Le brouillon doit compter au moins un ingrédient et une étape avant d'être activé.")).toBeInTheDocument();
    expect(within(modale).getByText("Aucune version n'est encore active : celle-ci sera la première.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("affiche dans la modale une édition concurrente", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new RecetteMemoire();
    memoire.conflit = true;
    rendreRoute(POUDING, { configuration: responsable(), recette: memoire });
    const modale = await ouvrirActivation(utilisateur);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Activer la version 2" }));

    // Assert
    expect(await within(modale).findByText("Modifié entre-temps par une autre personne")).toBeInTheDocument();
  });

  it("se ferme sans activer", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(POUDING, { configuration: responsable() });
    const modale = await ouvrirActivation(utilisateur);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });
});

describe("PageFicheRecette — fiche", () => {
  it("modifie le nom du mets", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(POULET, { configuration: responsable() });
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier la fiche" }));
    const modale = screen.getByRole("dialog", { name: `Modifier la fiche de ${POULET_A_LA_CREME.nom}` });
    const nom = within(modale).getByRole("textbox", { name: "Nom du mets (obligatoire)" });
    await utilisateur.clear(nom);
    await utilisateur.type(nom, "Poulet crémeux");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer la fiche" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Poulet crémeux" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("nomme le champ refusé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(POULET, { configuration: responsable() });
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier la fiche" }));
    await utilisateur.clear(screen.getByRole("textbox", { name: "Nom du mets (obligatoire)" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer la fiche" }));

    // Assert
    expect(await screen.findByText("Saisissez un nom de mets de 2 à 120 caractères, sans caractère de contrôle.")).toBeInTheDocument();
    expect(screen.getByRole("dialog")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });
});

describe("PageFicheRecette — gabarit (EF-02)", () => {
  const CHEMIN_SAUTE = "/planification/recettes/r-saute";

  function choix(): HTMLSelectElement {
    return screen.getByRole("combobox", { name: "Composante de la ligne 1" });
  }

  function ligne(rang: number): HTMLElement {
    const trouvee = screen.getAllByRole("row")[rang];
    if (trouvee === undefined) throw new Error(`aucune rangée ${String(rang)}`);
    return trouvee;
  }

  it("présente un gabarit : pastille, catégorie et choix de la composante, la denrée prévue d'abord", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN_SAUTE, { configuration: responsable(), recette: new RecetteMemoire({ recettes: [SAUTE] }) });

    // Assert
    expect(await screen.findByText("Gabarit")).toBeInTheDocument();
    expect(screen.getByText(/se remplacent pour cette lecture seulement/)).toBeInTheDocument();
    expect(within(ligne(2)).getByText("Catégorie : Protéines")).toBeInTheDocument();
    expect(within(ligne(1)).queryByRole("combobox")).not.toBeInTheDocument();
    expect(within(choix()).getAllByRole("option").map((option) => option.textContent)).toEqual(
      ["Poitrine de poulet désossée, 1,5 kg (prévue)", "Tofu ferme, 1,2 kg", "Dinde hachée, 1,5 kg"]);
    expect(choix()).toHaveValue("d-poulet");
    expect(within(ligne(3)).queryByRole("combobox")).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Revenir à la recette prévue" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("relit la variante au tofu : quantité et allergènes suivent le substitut, la variante est annoncée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new RecetteMemoire({ recettes: [SAUTE] });
    const { container } = rendreRoute(CHEMIN_SAUTE, { configuration: responsable(), recette: memoire });
    await screen.findByText("Gabarit");

    // Act
    await utilisateur.selectOptions(choix(), "d-tofu");

    // Assert
    expect(await screen.findByText("Variante : 1 composante remplacée. La recette n'est pas modifiée.")).toHaveAttribute("role", "status");
    expect(await screen.findByText("Contient : Soja (Tofu ferme)")).toBeInTheDocument();
    expect(ligne(1)).toHaveTextContent(/Tofu ferme.*1,2\skg/);
    expect(choix()).toHaveValue("d-tofu");
    expect(memoire.lectures.at(-1)).toEqual({ numero: 1, portions: null, substitutions: { 1: "d-tofu" } });
    expect(await violations(container)).toEqual([]);
  });

  it("revient à la recette prévue en choisissant la denrée prévue", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new RecetteMemoire({ recettes: [SAUTE] });
    rendreRoute(CHEMIN_SAUTE, { configuration: responsable(), recette: memoire });
    await screen.findByText("Gabarit");
    await utilisateur.selectOptions(choix(), "d-dinde");
    await screen.findByText(/1 composante remplacée/);

    // Act
    await utilisateur.selectOptions(choix(), "d-poulet");

    // Assert
    expect(memoire.lectures.at(-1)?.substitutions).toEqual({});
    expect(screen.queryByText(/composante remplacée/)).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Revenir à la recette prévue" })).not.toBeInTheDocument();
  });

  it("revient à la recette prévue par la commande dédiée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new RecetteMemoire({ recettes: [SAUTE] });
    rendreRoute(CHEMIN_SAUTE, { configuration: responsable(), recette: memoire });
    await screen.findByText("Gabarit");
    await utilisateur.selectOptions(choix(), "d-tofu");

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Revenir à la recette prévue" }));

    // Assert
    expect(memoire.lectures.at(-1)?.substitutions).toEqual({});
    expect(await screen.findByRole("combobox", { name: "Composante de la ligne 1" })).toHaveValue("d-poulet");
    expect(screen.getByRole("heading", { level: 2, name: "Ingrédients" })).toHaveFocus();
  });

  it("nomme une composante dont la denrée a quitté le catalogue, sans catégorie connue ; sans choix retenu, la ligne lue", async () => {
    // Arrange
    const ingredient = { rang: 1, denreeId: "d-poulet", code: "POULET", nom: "Poulet", categorieId: null, quantite: 1, uniteId: "u-kg",
      precision: null, quantiteAProduire: 1, enUnitePrincipale: null, conversionAbsente: false,
      composantes: [{ denreeId: "d-poulet", code: "POULET", nom: "Poulet", quantite: { valeur: 1, uniteId: "u-kg" }, allergenes: [],
        estPrevue: true, estRetenue: false }, { denreeId: "d-x", code: null, nom: null, quantite: { valeur: 2, uniteId: "u-kg" },
        allergenes: [], estPrevue: false, estRetenue: false }] };
    const recette = new RecetteRetouchee({ version: { estGabarit: true, ingredients: [ingredient] } });

    // Act
    rendreRoute(POULET, { configuration: responsable(), recette });

    // Assert
    expect(await screen.findByRole("option", { name: "Denrée retirée du catalogue, 2 kg" })).toBeInTheDocument();
    expect(screen.queryByText(/Catégorie :/)).not.toBeInTheDocument();
    expect(choix()).toHaveValue("d-poulet");
  });
});
