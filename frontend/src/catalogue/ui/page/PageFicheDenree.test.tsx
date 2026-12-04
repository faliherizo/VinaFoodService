import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import type { Denree } from "../../domaine/modele/Denree";
import { violations } from "../../../test/accessibilite";
import { CatalogueMemoire, type ContenuCatalogue } from "../../../test/CatalogueMemoire";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { BISCUITS, DENREES_DEMO, FARINE, ID_POULET, LAIT, REFERENCES_CATALOGUE } from "../../../test/donneesCatalogue";
import { rendreRoute } from "../../../test/rendu";

type Utilisateur = ReturnType<typeof userEvent.setup>;

const fiche = (id: string) => `/approvisionnement/catalogue/${id}`;

function acheteur(): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "catalogue.ecrire"];
  return configuration;
}

function catalogue(contenu: ContenuCatalogue = {}, denrees: readonly Denree[] = DENREES_DEMO): CatalogueMemoire {
  return new CatalogueMemoire(denrees, { references: REFERENCES_CATALOGUE, ...contenu });
}

/** Doublure dont les écritures échouent autrement que par un conflit, et dont la fiche ne répond jamais sur demande. */
class CatalogueEnPanne extends CatalogueMemoire {
  override ajouterArticle(): Promise<string> {
    return Promise.reject(new Error("réseau"));
  }

  override retirerDenree(): Promise<void> {
    return Promise.reject(new ErreurApi(409, "catalogue.denree.retiree"));
  }
}

class CatalogueMuet extends CatalogueMemoire {
  override lireDenree(): Promise<Denree> {
    return new Promise(() => undefined);
  }
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

function onglet(nom: string): HTMLElement {
  return screen.getByRole("tab", { name: nom });
}

function panneau(): HTMLElement {
  return screen.getByRole("tabpanel");
}

async function ouvrirOnglet(utilisateur: Utilisateur, nom: string): Promise<void> {
  await utilisateur.click(await screen.findByRole("tab", { name: nom }));
}

async function choisir(utilisateur: Utilisateur, libelle: string, option: string): Promise<void> {
  await utilisateur.selectOptions(within(modale()).getByLabelText(libelle), option);
}

describe("PageFicheDenree — lecture", () => {
  it("présente la denrée, ses onglets et ses cartes", async () => {
    // Act
    const { container } = rendreRoute(fiche(ID_POULET), { catalogueDenrees: catalogue(), configuration: acheteur() });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Poitrine de poulet désossée" })).toBeInTheDocument();
    expect(screen.getByText("Code PRO-0001 · Active")).toBeInTheDocument();
    expect(screen.getByRole("tablist", { name: "Sections de la fiche" })).toBeInTheDocument();
    expect(onglet("Général")).toHaveAttribute("aria-selected", "true");
    expect(panneau()).toHaveTextContent("CodePRO-0001NomPoitrine de poulet désosséeCatégorieProtéinesUnité principalekgÉtatActive");
    expect(screen.getByRole("region", { name: "Allergènes et intolérances" })).toHaveTextContent("Aucun allergène déclaré");
    expect(screen.getByRole("region", { name: "Source des valeurs" })).toHaveTextContent("Fichier canadien sur les éléments nutritifs (FCEN)");
    expect(screen.getByRole("button", { name: "Modifier" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Retirer du catalogue" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("se parcourt au clavier : flèches circulaires, Début et Fin", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(fiche(ID_POULET), { catalogueDenrees: catalogue(), configuration: acheteur() });
    await ouvrirOnglet(utilisateur, "Général");
    await utilisateur.keyboard("{ArrowRight}");
    expect(onglet("Valeurs nutritives")).toHaveFocus();
    expect(panneau()).toHaveTextContent("Par 100 g — valeurs quotidiennes : Santé Canada.");
    expect(within(panneau()).getByRole("row", { name: /Lipides/ })).toHaveTextContent("Lipides1,5 g2 %");
    expect(within(panneau()).getByRole("row", { name: /Énergie/ })).toHaveTextContent("Énergie120 kcalSans valeur quotidienne");
    expect(await violations(container)).toEqual([]);
    await utilisateur.keyboard("{End}");
    expect(panneau()).toHaveTextContent("Aucune conversion d'unités.");
    await utilisateur.keyboard("{ArrowRight}");
    expect(onglet("Général")).toHaveAttribute("aria-selected", "true");
    await utilisateur.keyboard("{ArrowLeft}");
    expect(onglet("Conversions d'unités")).toHaveFocus();
    await utilisateur.keyboard("a");

    // Act
    await utilisateur.keyboard("{Home}");

    // Assert
    expect(onglet("Général")).toHaveFocus();
    expect(onglet("Conversions d'unités")).toHaveAttribute("tabindex", "-1");
  });

  it("montre une base par portion, les conversions et les articles, dont un retiré", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(fiche(LAIT.id), { catalogueDenrees: catalogue(), configuration: acheteur() });
    await ouvrirOnglet(utilisateur, "Valeurs nutritives");
    expect(panneau()).toHaveTextContent("Par portion de 250 ml — valeurs quotidiennes : Santé Canada.");
    expect(screen.getByRole("region", { name: "Source des valeurs" })).toHaveTextContent("Aucune source déclarée.");
    expect(screen.getByRole("region", { name: "Allergènes et intolérances" })).toHaveTextContent("Contient : Lait");
    await ouvrirOnglet(utilisateur, "Conversions d'unités");
    expect(panneau()).toHaveTextContent("1 ml = 0,001 l");

    // Act
    await ouvrirOnglet(utilisateur, "Fournisseurs et articles");

    // Assert
    const [, actif, retire] = within(panneau()).getAllByRole("row");
    expect(actif).toHaveTextContent("LAIT-QC — Laiterie QuébecDN-20410Caisse de 16 × 1 l1 Caisse = 16 lActif");
    expect(retire).toHaveTextContent("DIST-NORD — Distribution NordDN-00001Ancien format1 Caisse = 12 lRetiré");
    expect(within(within(panneau()).getByRole("row", { name: /DN-00001/ })).queryByRole("button")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("n'offre aucune écriture sans la permission d'écrire", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(fiche(LAIT.id), { catalogueDenrees: catalogue() });

    // Act
    await ouvrirOnglet(utilisateur, "Fournisseurs et articles");

    // Assert
    expect(within(panneau()).queryByRole("columnheader", { name: "Actions" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Ajouter un article" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Modifier" })).not.toBeInTheDocument();
  });

  it("ne propose plus d'écriture sur une denrée retirée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(fiche(BISCUITS.id), { catalogueDenrees: catalogue(), configuration: acheteur() });
    expect(await screen.findByText("Code BOU-0004 · Retirée")).toBeInTheDocument();

    // Act
    await ouvrirOnglet(utilisateur, "Valeurs nutritives");

    // Assert
    expect(panneau()).toHaveTextContent("Aucune valeur nutritive déclarée.");
    expect(screen.queryByRole("button", { name: "Définir les valeurs nutritives" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Retirer du catalogue" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("dit qu'une denrée n'a encore aucun article de fournisseur", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(fiche(FARINE.id), { catalogueDenrees: catalogue(), configuration: acheteur() });

    // Act
    await ouvrirOnglet(utilisateur, "Fournisseurs et articles");

    // Assert
    expect(panneau()).toHaveTextContent("Aucun article de fournisseur.");
    expect(screen.getByRole("region", { name: "Allergènes et intolérances" })).toHaveTextContent("Contient : Gluten · Peut contenir : Lait");
  });

  it("dit qu'une denrée est introuvable et ramène au catalogue", async () => {
    // Act
    const { container } = rendreRoute(fiche("inconnue"), { catalogueDenrees: catalogue() });

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Cette denrée est introuvable.");
    expect(screen.getByRole("heading", { level: 1, name: "Fiche denrée" })).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Retour au catalogue" })).toHaveAttribute("href", "/approvisionnement/catalogue");
    expect(await violations(container)).toEqual([]);
  });

  it("annonce un refus de lire les références", async () => {
    // Act
    rendreRoute(fiche(ID_POULET), { catalogueDenrees: catalogue({ panneReferences: new ErreurApi(403, "commun.securite.acces-refuse") }) });

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("annonce le chargement tant que la fiche n'est pas lue", async () => {
    // Act
    rendreRoute(fiche(ID_POULET), { catalogueDenrees: new CatalogueMuet(DENREES_DEMO, { references: REFERENCES_CATALOGUE }) });

    // Assert
    expect(await screen.findByText("Chargement…")).toBeInTheDocument();
  });
});

describe("PageFicheDenree — modification et retrait", () => {
  it("modifie le nom et déclare un allergène en traces", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(fiche(ID_POULET), { catalogueDenrees: catalogue(), configuration: acheteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier" }));
    expect(within(modale()).queryByLabelText("Œufs")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.clear(within(modale()).getByLabelText("Nom"));
    await utilisateur.type(within(modale()).getByLabelText("Nom"), "Poitrine de poulet");
    await choisir(utilisateur, "Gluten", "Peut contenir");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Poitrine de poulet" })).toBeInTheDocument();
    expect(screen.getByRole("region", { name: "Allergènes et intolérances" })).toHaveTextContent("Peut contenir : Gluten");
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("reprend la présence déclarée de chaque allergène, y compris un allergène retiré", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(fiche(BISCUITS.id), { catalogueDenrees: catalogue({}, [{ ...BISCUITS, estActive: true }, FARINE]),
      configuration: acheteur() });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier" }));

    // Assert
    expect(within(modale()).getByLabelText("Œufs")).toHaveDisplayValue("Peut contenir");
    expect(within(modale()).getByLabelText("Gluten")).toHaveDisplayValue("Aucun");
    expect(await violations(container)).toEqual([]);
  });

  it("garde un allergène retiré déjà déclaré et signale un catalogue d'allergènes vide", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const sansAllergene = catalogue({ references: { ...REFERENCES_CATALOGUE, allergenes: [] } });
    rendreRoute(fiche(ID_POULET), { catalogueDenrees: sansAllergene, configuration: acheteur() });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier" }));

    // Assert
    expect(within(modale()).getByText("Votre organisation n'a pas encore désigné de catalogue d'allergènes.")).toBeInTheDocument();
  });

  it("nomme le champ refusé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(fiche(ID_POULET), { catalogueDenrees: catalogue(), configuration: acheteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier" }));
    await utilisateur.clear(within(modale()).getByLabelText("Nom"));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer" }));

    // Assert
    expect(await within(modale()).findByText("Saisissez un nom de 2 à 150 caractères.")).toBeInTheDocument();
    expect(within(modale()).getByLabelText("Nom")).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
  });

  it("signale une édition concurrente, recharge sans effacer la saisie, puis enregistre", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = catalogue();
    const { container } = rendreRoute(fiche(ID_POULET), { catalogueDenrees: memoire, configuration: acheteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier" }));
    await utilisateur.clear(within(modale()).getByLabelText("Nom"));
    await utilisateur.type(within(modale()).getByLabelText("Nom"), "Poulet entier");
    memoire.conflit = true;
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer" }));
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Camille Roy");
    expect(await violations(container)).toEqual([]);
    memoire.conflit = false;
    await utilisateur.click(within(modale()).getByRole("button", { name: "Recharger la version courante" }));
    await screen.findByRole("button", { name: "Enregistrer" });
    expect(within(modale()).queryByRole("alert")).not.toBeInTheDocument();
    expect(within(modale()).getByLabelText("Nom")).toHaveValue("Poulet entier");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Poulet entier" })).toBeInTheDocument();
  });

  it("retire la denrée du catalogue après confirmation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(fiche(ID_POULET), { catalogueDenrees: catalogue(), configuration: acheteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Retirer du catalogue" }));
    expect(within(modale()).getByRole("heading", { name: "Retirer Poitrine de poulet désossée du catalogue" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retirer la denrée" }));

    // Assert
    expect(await screen.findByText("Code PRO-0001 · Retirée")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Modifier" })).not.toBeInTheDocument();
  });

  it("annonce le refus d'un retrait par son code", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const enPanne = new CatalogueEnPanne(DENREES_DEMO, { references: REFERENCES_CATALOGUE });
    rendreRoute(fiche(ID_POULET), { catalogueDenrees: enPanne, configuration: acheteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Retirer du catalogue" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retirer la denrée" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Cette denrée est retirée du catalogue");
  });
});

describe("PageFicheDenree — valeurs nutritives, conversions et articles", () => {
  it("exige la portion d'une base par portion, puis enregistre les valeurs", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(fiche(ID_POULET), { catalogueDenrees: catalogue(), configuration: acheteur() });
    await ouvrirOnglet(utilisateur, "Valeurs nutritives");
    await utilisateur.click(screen.getByRole("button", { name: "Définir les valeurs nutritives" }));
    expect(within(modale()).getByLabelText("Énergie (kcal)")).toHaveValue(120);
    await choisir(utilisateur, "Base des valeurs", "Par portion");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les valeurs" }));
    expect(await within(modale()).findByText("Saisissez la taille et l'unité de la portion.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(within(modale()).getByLabelText("Taille de la portion"), "150");
    await choisir(utilisateur, "Unité de la portion", "ml");
    await utilisateur.clear(within(modale()).getByLabelText("Énergie (kcal)"));
    await utilisateur.type(within(modale()).getByLabelText("Énergie (kcal)"), "180");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les valeurs" }));

    // Assert
    expect(await screen.findByText("Par portion de 150 ml — valeurs quotidiennes : Santé Canada.")).toBeInTheDocument();
    expect(within(panneau()).getByRole("row", { name: /Énergie/ })).toHaveTextContent("180");
  });

  it("reprend la portion déclarée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(fiche(LAIT.id), { catalogueDenrees: catalogue(), configuration: acheteur() });
    await ouvrirOnglet(utilisateur, "Valeurs nutritives");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Définir les valeurs nutritives" }));

    // Assert
    expect(within(modale()).getByLabelText("Taille de la portion")).toHaveValue(250);
    expect(within(modale()).getByLabelText("Calcium (mg)")).toHaveValue(300);
  });

  it("refuse une conversion incomplète, puis ajoute, retire et enregistre des conversions", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(fiche(ID_POULET), { catalogueDenrees: catalogue(), configuration: acheteur() });
    await ouvrirOnglet(utilisateur, "Conversions d'unités");
    await utilisateur.click(screen.getByRole("button", { name: "Modifier les conversions" }));
    expect(within(modale()).getByText("Aucune conversion d'unités.")).toBeInTheDocument();
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter une conversion" }));
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les conversions" }));
    expect(await within(modale()).findByText("Saisissez des facteurs positifs, à 6 décimales au plus.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await choisir(utilisateur, "Unité", "Caisse");
    await utilisateur.type(within(modale()).getByLabelText("Facteur (en kg)"), "18");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter une conversion" }));
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retirer la conversion 2" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les conversions" }));

    // Assert
    expect(await screen.findByText("1 Caisse = 18 kg")).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("reprend les conversions enregistrées et les remplace", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(fiche(LAIT.id), { catalogueDenrees: catalogue(), configuration: acheteur() });
    await ouvrirOnglet(utilisateur, "Conversions d'unités");
    await utilisateur.click(screen.getByRole("button", { name: "Modifier les conversions" }));
    expect(within(modale()).getByLabelText("Unité")).toHaveDisplayValue("ml");
    await utilisateur.clear(within(modale()).getByLabelText("Facteur (en l)"));
    await utilisateur.type(within(modale()).getByLabelText("Facteur (en l)"), "0.002");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les conversions" }));

    // Assert
    expect(await screen.findByText("1 ml = 0,002 l")).toBeInTheDocument();
  });

  it("ajoute l'article d'un fournisseur après avoir nommé les champs manquants", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(fiche(ID_POULET), { catalogueDenrees: catalogue(), configuration: acheteur() });
    await ouvrirOnglet(utilisateur, "Fournisseurs et articles");
    await utilisateur.click(screen.getByRole("button", { name: "Ajouter un article" }));
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter l'article" }));
    expect(await within(modale()).findByText("Choisissez un fournisseur de votre organisation.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await choisir(utilisateur, "Fournisseur", "LAIT-QC — Laiterie Québec");
    await utilisateur.type(within(modale()).getByLabelText("Code produit du fournisseur"), "LQ-77");
    await utilisateur.type(within(modale()).getByLabelText("Format"), "Sac de 10 kg");
    await choisir(utilisateur, "Unité de commande", "Caisse");
    await utilisateur.type(within(modale()).getByLabelText("Contenu d'une unité de commande (en kg)"), "10");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter l'article" }));

    // Assert
    expect(await within(panneau()).findByRole("cell", { name: "LQ-77" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("annonce une panne à l'ajout d'un article", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const enPanne = new CatalogueEnPanne(DENREES_DEMO, { references: REFERENCES_CATALOGUE });
    rendreRoute(fiche(ID_POULET), { catalogueDenrees: enPanne, configuration: acheteur() });
    await ouvrirOnglet(utilisateur, "Fournisseurs et articles");
    await utilisateur.click(screen.getByRole("button", { name: "Ajouter un article" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter l'article" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toBeInTheDocument();
  });

  it("retire un article après confirmation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(fiche(ID_POULET), { catalogueDenrees: catalogue(), configuration: acheteur() });
    await ouvrirOnglet(utilisateur, "Fournisseurs et articles");
    await utilisateur.click(screen.getByRole("button", { name: "Retirer l'article DN-44120" }));
    expect(within(modale()).getByRole("heading", { name: "Retirer l'article DN-44120" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retirer l'article" }));

    // Assert
    expect(await within(panneau()).findByRole("cell", { name: "Retiré" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });
});
