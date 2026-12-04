import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import type { Denree } from "../../domaine/modele/Denree";
import { violations } from "../../../test/accessibilite";
import { CatalogueMemoire, type ContenuCatalogue } from "../../../test/CatalogueMemoire";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { DENREES_DEMO, FARINE, ID_POULET, REFERENCES_CATALOGUE } from "../../../test/donneesCatalogue";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/approvisionnement/catalogue";

function acheteur(): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "catalogue.ecrire"];
  return configuration;
}

function catalogue(denrees: readonly Denree[] = DENREES_DEMO, contenu: ContenuCatalogue = {}): CatalogueMemoire {
  return new CatalogueMemoire(denrees, { references: REFERENCES_CATALOGUE, ...contenu });
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

function lignes(): HTMLElement[] {
  return within(screen.getByRole("table")).getAllByRole("row").slice(1);
}

async function choisirOption(utilisateur: ReturnType<typeof userEvent.setup>, champ: HTMLElement, option: string): Promise<void> {
  await within(champ).findByRole("option", { name: option });
  await utilisateur.selectOptions(champ, option);
}

describe("PageCatalogue", () => {
  it("liste les denrées actives avec leur catégorie, leur unité, leurs fournisseurs et leurs allergènes en texte", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { catalogueDenrees: catalogue(), configuration: acheteur() });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Catalogue des denrées" })).toBeInTheDocument();
    expect(await screen.findByText("3 denrées trouvées.")).toBeInTheDocument();
    const [farine, lait, poulet] = lignes();
    expect(farine).toHaveTextContent("EPI-0003Farine tout usageÉpiceriekg0Contient : Gluten · Peut contenir : Lait");
    expect(lait).toHaveTextContent("LAI-0002Lait 2 %Produits laitiersl1Contient : Lait");
    expect(poulet).toHaveTextContent("PRO-0001Poitrine de poulet désosséeProtéineskg1Aucun allergène déclaré");
    expect(within(screen.getByRole("row", { name: /PRO-0001/ })).getByRole("link", { name: "Poitrine de poulet désossée" }))
      .toHaveAttribute("href", `/approvisionnement/catalogue/${ID_POULET}`);
    expect(screen.getByRole("button", { name: "Nouvelle denrée" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("n'offre pas la création sans la permission d'écrire", async () => {
    // Act
    rendreRoute(CHEMIN, { catalogueDenrees: catalogue() });

    // Assert
    expect(await screen.findByRole("link", { name: "Lait 2 %" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Nouvelle denrée" })).not.toBeInTheDocument();
  });

  it("cherche par code produit d'un fournisseur et annonce le nombre de résultats", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = catalogue();
    rendreRoute(CHEMIN, { catalogueDenrees: memoire });
    await screen.findByText("3 denrées trouvées.");
    await utilisateur.type(screen.getByRole("searchbox", { name: "Rechercher (nom, code ou code du fournisseur)" }), "DN-44120");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Rechercher" }));

    // Assert
    expect(await screen.findByText("1 denrée trouvée.")).toBeInTheDocument();
    expect(screen.getByRole("status")).toHaveAttribute("aria-live", "polite");
    expect(lignes()).toHaveLength(1);
    expect(screen.getByText("Filtres (1)")).toBeInTheDocument();
    expect(memoire.filtres.at(-1)).toEqual({ recherche: "DN-44120", categorieId: "", allergeneId: "", inclureRetirees: false });
  });

  it("combine catégorie, allergène et denrées retirées, puis montre la pastille « Retirée »", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { catalogueDenrees: catalogue() });
    await screen.findByText("3 denrées trouvées.");
    await choisirOption(utilisateur, screen.getByLabelText("Catégorie"), "Ancienne catégorie");
    await choisirOption(utilisateur, screen.getByLabelText("Allergène"), "Œufs");
    await utilisateur.click(screen.getByRole("checkbox", { name: "Inclure les denrées retirées" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Rechercher" }));

    // Assert
    expect(await screen.findByText("1 denrée trouvée.")).toBeInTheDocument();
    expect(lignes()[0]).toHaveTextContent("BOU-0004Biscuits à l'avoineRetiréeAncienne catégorie");
    expect(lignes()[0]).toHaveTextContent("Peut contenir : Œufs");
    expect(screen.getByText("Filtres (3)")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("dit qu'aucune denrée ne correspond et efface les filtres", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { catalogueDenrees: catalogue() });
    await screen.findByText("3 denrées trouvées.");
    await utilisateur.type(screen.getByRole("searchbox"), "Introuvable");
    await utilisateur.click(screen.getByRole("button", { name: "Rechercher" }));
    expect(await screen.findByText("Aucune denrée ne correspond.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Effacer les filtres" }));

    // Assert
    expect(await screen.findByText("3 denrées trouvées.")).toBeInTheDocument();
    expect(screen.getByRole("searchbox")).toHaveValue("");
    expect(screen.getByText("Filtres (0)")).toBeInTheDocument();
  });

  it("pagine les denrées par dix, côté serveur", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const denrees = Array.from({ length: 11 }, (_v, rang) => ({ ...FARINE, id: `d-${String(rang)}`, code: `EPI-${String(100 + rang)}`,
      nom: `Denrée ${String(100 + rang)}` }));
    rendreRoute(CHEMIN, { catalogueDenrees: catalogue(denrees) });
    await screen.findByRole("link", { name: "Denrée 109" });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await screen.findByRole("link", { name: "Denrée 110" })).toBeInTheDocument();
    expect(screen.getByText("Page 2 sur 2")).toBeInTheDocument();
  });

  it("annonce un refus de la liste sans annoncer de résultat", async () => {
    // Act
    rendreRoute(CHEMIN, { catalogueDenrees: catalogue([], { panne: new ErreurApi(403, "commun.securite.acces-refuse") }) });

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
    expect(screen.getByRole("status")).toHaveTextContent("");
  });

  it("reste utilisable quand les références ne se lisent pas", async () => {
    // Act
    rendreRoute(CHEMIN, { catalogueDenrees: catalogue(DENREES_DEMO, { panneReferences: new Error("références") }) });

    // Assert
    expect(await screen.findByText("3 denrées trouvées.")).toBeInTheDocument();
    expect(within(screen.getByLabelText("Catégorie")).getAllByRole("option")).toHaveLength(1);
  });

  it("crée une denrée puis ouvre sa fiche", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { catalogueDenrees: catalogue(), configuration: acheteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Nouvelle denrée" }));
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(within(modale()).getByLabelText("Code"), "leg-0005");
    await utilisateur.type(within(modale()).getByLabelText("Nom"), "Carottes");
    await choisirOption(utilisateur, within(modale()).getByLabelText("Catégorie"), "Épicerie");
    await choisirOption(utilisateur, within(modale()).getByLabelText("Unité principale"), "kg");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Créer la denrée" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Carottes" })).toBeInTheDocument();
    expect(screen.getByText("Code LEG-0005 · Active")).toBeInTheDocument();
  });

  it("ne propose pas une catégorie retirée à la création, et nomme chaque champ refusé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { catalogueDenrees: catalogue(), configuration: acheteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Nouvelle denrée" }));
    await within(within(modale()).getByLabelText("Catégorie")).findByRole("option", { name: "Épicerie" });
    expect(within(modale()).queryByRole("option", { name: "Ancienne catégorie" })).not.toBeInTheDocument();

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Créer la denrée" }));

    // Assert
    expect(await within(modale()).findByText("Saisissez un nom de 2 à 150 caractères.")).toBeInTheDocument();
    expect(within(modale()).getByLabelText("Code")).toHaveAttribute("aria-invalid", "true");
    expect(within(modale()).getByLabelText("Unité principale")).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
  });

  it("refuse un code déjà utilisé et se ferme sur demande", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { catalogueDenrees: catalogue(), configuration: acheteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Nouvelle denrée" }));
    await utilisateur.type(within(modale()).getByLabelText("Code"), "PRO-0001");
    await utilisateur.type(within(modale()).getByLabelText("Nom"), "Doublon");
    await choisirOption(utilisateur, within(modale()).getByLabelText("Catégorie"), "Protéines");
    await choisirOption(utilisateur, within(modale()).getByLabelText("Unité principale"), "kg");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Créer la denrée" }));
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Ce code est déjà celui d'une autre denrée");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });
});
