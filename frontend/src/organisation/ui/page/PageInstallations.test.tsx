import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import type { Installation, TypeInstallation } from "../../domaine/modele/Installation";
import { violations } from "../../../test/accessibilite";
import { OrganisationMemoire } from "../../../test/OrganisationMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/administration/installations";
const HGAT: Installation = { id: "i-hgat", code: "HGAT", nom: "Hôpital de Gatineau", activeDu: "2020-01-01", activeAu: null, estActive: true,
  typeId: "t-ch" };
const HULL: Installation = { id: "i-hull", code: "HULL", nom: "Hôpital de Hull", activeDu: "2020-01-01", activeAu: "2026-01-01", estActive: false,
  typeId: null };
const TYPES: readonly TypeInstallation[] = [
  { id: "t-ch", code: "CH", libelles: { "fr-CA": "Centre hospitalier", "en-CA": "Hospital" }, estEnVigueur: true },
  { id: "t-clsc", code: "CLSC", libelles: { "fr-CA": "CLSC" }, estEnVigueur: false },
];

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

describe("PageInstallations", () => {
  it("liste les installations du tenant avec leur période et leur état", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { organisation: new OrganisationMemoire([HGAT, HULL], undefined, TYPES) });

    // Assert
    const [, gatineau, hull] = within(await screen.findByRole("table")).getAllByRole("row");
    expect(gatineau).toHaveTextContent("HGAT — Hôpital de GatineauCentre hospitalierDepuis le 2020-01-01Active");
    expect(hull).toHaveTextContent("HULL — Hôpital de HullAucun typeDu 2020-01-01 jusqu'au 2026-01-01 (exclu)Inactive");
    expect(screen.queryByRole("button", { name: "Fermer HULL" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("indique qu'aucune installation n'est configurée", async () => {
    // Act
    rendreRoute(CHEMIN);

    // Assert
    expect(await screen.findByText("Aucune installation n'est configurée pour votre organisation.")).toBeInTheDocument();
  });

  it("annonce un refus d'accès", async () => {
    // Act
    rendreRoute(CHEMIN, { organisation: new OrganisationMemoire([], new ErreurApi(403, "commun.securite.acces-refuse")) });

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("crée une installation dont le code est normalisé, puis l'affiche active", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN);
    await utilisateur.click(await screen.findByRole("button", { name: "Nouvelle installation" }));
    await utilisateur.type(within(modale()).getByLabelText("Code"), "hgat");
    await utilisateur.type(within(modale()).getByLabelText("Nom"), "Hôpital de Gatineau");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer l'installation" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "HGAT — Hôpital de Gatineau" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("explique sous chaque champ ce qu'il faut corriger", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN);
    await utilisateur.click(await screen.findByRole("button", { name: "Nouvelle installation" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer l'installation" }));

    // Assert
    const code = within(modale()).getByLabelText("Code");
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Certaines valeurs sont invalides.");
    expect(code).toHaveAttribute("aria-invalid", "true");
    expect(code).toHaveAccessibleDescription(expect.stringContaining("Saisissez un code de 1 à 30 caractères"));
    expect(within(modale()).getByLabelText("Nom")).toHaveAccessibleDescription("Saisissez un nom de 2 à 150 caractères.");
    expect(await violations(container)).toEqual([]);
  });

  it("refuse un code déjà utilisé dans le tenant", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { organisation: new OrganisationMemoire([HGAT]) });
    await utilisateur.click(await screen.findByRole("button", { name: "Nouvelle installation" }));
    await utilisateur.type(within(modale()).getByLabelText("Code"), "HGAT");
    await utilisateur.type(within(modale()).getByLabelText("Nom"), "Doublon");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer l'installation" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Ce code d'installation est déjà utilisé.");
  });

  it("ajoute une unité à une installation et vide le formulaire", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { organisation: new OrganisationMemoire([HGAT]) });
    await utilisateur.click(await screen.findByRole("button", { name: "Unités de HGAT" }));
    await within(modale()).findByText("Aucune unité n'est rattachée à cette installation.");
    await utilisateur.type(within(modale()).getByLabelText("Code"), "4e");
    await utilisateur.type(within(modale()).getByLabelText("Nom"), "Médecine 4e est");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter l'unité" }));

    // Assert
    const liste = await within(modale()).findByRole("list", { name: "Unités de l'installation" });
    expect(liste).toHaveTextContent("4E — Médecine 4e est");
    expect(within(modale()).getByLabelText("Code")).toHaveValue("");
    expect(await violations(container)).toEqual([]);
  });

  it("refuse une unité déjà présente dans l'installation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const organisation = new OrganisationMemoire([HGAT]);
    await organisation.creerUnite("i-hgat", { code: "4E", nom: "Médecine" });
    rendreRoute(CHEMIN, { organisation });
    await utilisateur.click(await screen.findByRole("button", { name: "Unités de HGAT" }));
    await utilisateur.type(within(modale()).getByLabelText("Code"), "4E");
    await utilisateur.type(within(modale()).getByLabelText("Nom"), "Médecine");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter l'unité" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Ce code d'unité est déjà utilisé dans l'installation.");
  });

  it("n'offre aucun ajout d'unité dans une installation fermée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { organisation: new OrganisationMemoire([HULL]) });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Unités de HULL" }));

    // Assert
    expect(within(modale()).getByText("Cette installation est fermée : aucune unité ne peut y être ajoutée.")).toBeInTheDocument();
    expect(within(modale()).queryByRole("button", { name: "Ajouter l'unité" })).not.toBeInTheDocument();
  });

  it("annonce une erreur de lecture des unités", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const organisation = new OrganisationMemoire([HGAT]);
    organisation.listerUnites = () => Promise.reject(new ErreurApi(404, "organisation.installation.introuvable"));
    rendreRoute(CHEMIN, { organisation });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Unités de HGAT" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Cette installation est introuvable.");
  });

  it("exige une date pour fermer une installation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { organisation: new OrganisationMemoire([HGAT]) });
    await utilisateur.click(await screen.findByRole("button", { name: "Fermer HGAT" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Fermer l'installation" }));

    // Assert
    expect(await within(modale()).findByLabelText("Date de fermeture")).toHaveAccessibleDescription("Saisissez la date de fermeture.");
    expect(await violations(container)).toEqual([]);
  });

  it("ferme une installation qui devient inactive", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { organisation: new OrganisationMemoire([HGAT]) });
    await utilisateur.click(await screen.findByRole("button", { name: "Fermer HGAT" }));
    await utilisateur.type(within(modale()).getByLabelText("Date de fermeture"), "2026-01-01");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Fermer l'installation" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "Inactive" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("ferme la modale sans rien enregistrer", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { organisation: new OrganisationMemoire([HGAT]) });
    await utilisateur.click(await screen.findByRole("button", { name: "Fermer HGAT" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(screen.getByRole("cell", { name: "Active" })).toBeInTheDocument();
  });

  it("affiche l'administration et le type en anglais", async () => {
    // Act
    rendreRoute(CHEMIN, { organisation: new OrganisationMemoire([HGAT], undefined, TYPES), langue: "en-CA" });

    // Assert
    expect(await screen.findByRole("button", { name: "Units of HGAT" })).toBeInTheDocument();
    expect(await screen.findByRole("cell", { name: "Hospital" })).toBeInTheDocument();
  });

  it("ne propose que les types d'installation en vigueur", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { organisation: new OrganisationMemoire([], undefined, TYPES) });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Nouvelle installation" }));

    // Assert
    const type = within(modale()).getByLabelText("Type d'installation (facultatif)");
    expect(await within(type).findByRole("option", { name: "Centre hospitalier" })).toBeInTheDocument();
    expect(within(type).getAllByRole("option").map((option) => option.textContent)).toEqual(["Aucun type", "Centre hospitalier"]);
  });

  it("crée une installation typée et affiche son type", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { organisation: new OrganisationMemoire([], undefined, TYPES) });
    await utilisateur.click(await screen.findByRole("button", { name: "Nouvelle installation" }));
    await utilisateur.type(within(modale()).getByLabelText("Code"), "HGAT");
    await utilisateur.type(within(modale()).getByLabelText("Nom"), "Hôpital de Gatineau");
    const type = within(modale()).getByLabelText("Type d'installation (facultatif)");
    await within(type).findByRole("option", { name: "Centre hospitalier" });
    await utilisateur.selectOptions(type, "Centre hospitalier");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer l'installation" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "Centre hospitalier" })).toBeInTheDocument();
  });

  it("permet de créer une installation sans type quand les types sont indisponibles", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const organisation = new OrganisationMemoire([], undefined, TYPES);
    organisation.listerTypes = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
    rendreRoute(CHEMIN, { organisation });
    await utilisateur.click(await screen.findByRole("button", { name: "Nouvelle installation" }));
    await utilisateur.type(within(modale()).getByLabelText("Code"), "HGAT");
    await utilisateur.type(within(modale()).getByLabelText("Nom"), "Hôpital de Gatineau");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer l'installation" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "Aucun type" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("explique un type refusé par le serveur sous la liste des types", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const organisation = new OrganisationMemoire([], undefined, TYPES);
    organisation.creerInstallation = () => Promise.reject(new ErreurApi(400, "commun.validation.invalide",
      [{ champ: "typeId", code: "organisation.installation.type-inconnu" }]));
    const { container } = rendreRoute(CHEMIN, { organisation });
    await utilisateur.click(await screen.findByRole("button", { name: "Nouvelle installation" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer l'installation" }));

    // Assert
    const type = within(modale()).getByLabelText("Type d'installation (facultatif)");
    expect(await within(modale()).findByText("Choisissez un type d'installation en vigueur.")).toBeInTheDocument();
    expect(type).toHaveAttribute("aria-invalid", "true");
    expect(type).toHaveAccessibleDescription("Choisissez un type d'installation en vigueur.");
    expect(await violations(container)).toEqual([]);
  });

  it("désigne un catalogue quelconque du tenant comme catalogue des types", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const organisation = new OrganisationMemoire();
    organisation.parametres = { catalogueTypesInstallationId: null,
      catalogues: [{ id: "k-natures", code: "natures-de-site", libelles: { "fr-CA": "Natures de site" } }] };
    const { container } = rendreRoute(CHEMIN, { organisation });
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres" }));
    const catalogue = await within(modale()).findByLabelText("Catalogue des types d'installation");
    expect(catalogue).toHaveValue("");
    expect(await violations(container)).toEqual([]);
    await utilisateur.selectOptions(catalogue, "natures-de-site — Natures de site");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(organisation.parametres.catalogueTypesInstallationId).toBe("k-natures");
  });

  it("présélectionne le catalogue déjà désigné", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const organisation = new OrganisationMemoire();
    organisation.parametres = { catalogueTypesInstallationId: "k-natures",
      catalogues: [{ id: "k-natures", code: "natures-de-site", libelles: { "fr-CA": "Natures de site" } }] };
    rendreRoute(CHEMIN, { organisation });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres" }));

    // Assert
    expect(await within(modale()).findByLabelText("Catalogue des types d'installation")).toHaveValue("k-natures");
  });

  it("annonce un refus de lecture des paramètres", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const organisation = new OrganisationMemoire();
    organisation.lireParametres = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
    rendreRoute(CHEMIN, { organisation });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("explique un catalogue refusé par le serveur", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const organisation = new OrganisationMemoire();
    organisation.parametres = { catalogueTypesInstallationId: null,
      catalogues: [{ id: "k-natures", code: "natures-de-site", libelles: { "fr-CA": "Natures de site" } }] };
    organisation.designerCatalogueTypes = () => Promise.reject(new ErreurApi(400, "commun.validation.invalide",
      [{ champ: "catalogueTypesInstallationId", code: "organisation.parametres.catalogue-inconnu" }]));
    rendreRoute(CHEMIN, { organisation });
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres" }));
    await within(modale()).findByLabelText("Catalogue des types d'installation");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    expect(await within(modale()).findByText("Choisissez un catalogue de votre organisation.")).toBeInTheDocument();
  });
});
