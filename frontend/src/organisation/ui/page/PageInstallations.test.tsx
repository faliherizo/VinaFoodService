import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import type { Installation, Region, TypeStructure } from "../../domaine/modele/Installation";
import { violations } from "../../../test/accessibilite";
import { OrganisationMemoire } from "../../../test/OrganisationMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/administration/installations";
const NORD: Region = { id: "r-nord", code: "NORD", nom: "Nord" };
const CAMP: Installation = { id: "i-camp", code: "CAMP-NORD", nom: "Camp Nord", activeDu: "2020-01-01", activeAu: null, estActive: true,
  typeId: "t-camp", regionId: "r-nord", fuseau: "America/Toronto", capacite: 240, version: 0 };
const CAF: Installation = { id: "i-caf", code: "CAF-SUD", nom: "Cafétéria Sud", activeDu: "2020-01-01", activeAu: "2026-01-01",
  estActive: false, typeId: null, regionId: null, fuseau: "America/Montreal", capacite: null, version: 0 };
const TYPES: readonly TypeStructure[] = [
  { id: "t-camp", code: "CAMP", libelles: { "fr-CA": "Camp de travailleurs", "en-CA": "Work camp" }, estEnVigueur: true },
  { id: "t-res", code: "RESIDENCE", libelles: { "fr-CA": "Résidence" }, estEnVigueur: false },
];
const TYPES_LIEUX: readonly TypeStructure[] = [
  { id: "t-froid", code: "REFRIGERE", libelles: { "fr-CA": "Réfrigéré" }, estEnVigueur: true },
  { id: "t-sec", code: "SEC", libelles: { "fr-CA": "Sec" }, estEnVigueur: false },
];
const CATALOGUES = [
  { id: "k-sites", code: "natures-de-site", libelles: { "fr-CA": "Natures de site" } },
  { id: "k-lieux", code: "lieux-froids", libelles: { "fr-CA": "Lieux froids" } },
];

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

async function ouvrirCreation(utilisateur: ReturnType<typeof userEvent.setup>, code = "CAMP-NORD"): Promise<void> {
  await utilisateur.click(await screen.findByRole("button", { name: "Nouveau site" }));
  await utilisateur.type(within(modale()).getByLabelText("Code"), code);
  await utilisateur.type(within(modale()).getByLabelText("Nom"), "Camp Nord");
}

describe("PageInstallations", () => {
  it("liste les sites avec leur type, leur implantation, leur période et leur état", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { organisation: new OrganisationMemoire([CAMP, CAF], { types: TYPES, regions: [NORD] }) });

    // Assert
    expect(await screen.findByRole("cell", { name: "Camp de travailleurs" })).toBeInTheDocument();
    const [, camp, caf] = within(screen.getByRole("table")).getAllByRole("row");
    expect(camp).toHaveTextContent("CAMP-NORD — Camp NordCamp de travailleursNORD — NordAmerica/Toronto240 couvertsDepuis le 2020-01-01Actif");
    expect(caf).toHaveTextContent(
      "CAF-SUD — Cafétéria SudAucun typeHors régionAmerica/MontrealCapacité non préciséeDu 2020-01-01 jusqu'au 2026-01-01 (exclu)Inactif");
    expect(screen.queryByRole("button", { name: "Fermer CAF-SUD" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("indique qu'aucun site n'est configuré", async () => {
    // Act
    rendreRoute(CHEMIN);

    // Assert
    expect(await screen.findByText("Aucun site n'est configuré pour votre organisation.")).toBeInTheDocument();
  });

  it("annonce un refus d'accès", async () => {
    // Act
    rendreRoute(CHEMIN, { organisation: new OrganisationMemoire([], { panne: new ErreurApi(403, "commun.securite.acces-refuse") }) });

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("crée un site dont le code est normalisé, au fuseau de la plateforme, puis l'affiche actif", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN);
    await ouvrirCreation(utilisateur, "camp-nord");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le site" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "CAMP-NORD — Camp Nord" })).toBeInTheDocument();
    expect(screen.getByRole("cell", { name: /America\/Toronto/ })).toHaveTextContent("Capacité non précisée");
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("crée un site rattaché à une région, dans un fuseau choisi et avec sa capacité", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { organisation: new OrganisationMemoire([], { regions: [NORD] }) });
    await ouvrirCreation(utilisateur);
    const region = within(modale()).getByLabelText("Région (facultatif)");
    await within(region).findByRole("option", { name: "NORD — Nord" });
    await utilisateur.selectOptions(region, "NORD — Nord");
    await utilisateur.selectOptions(within(modale()).getByLabelText("Fuseau horaire"), "America/Vancouver");
    await utilisateur.type(within(modale()).getByLabelText("Capacité (couverts par repas, facultatif)"), "120");
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le site" }));

    // Assert
    expect(await screen.findByRole("cell", { name: /America\/Vancouver/ })).toHaveTextContent("NORD — NordAmerica/Vancouver120 couverts");
  });

  it("propose les fuseaux IANA, précédés du fuseau de la plateforme, et explique leur usage", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Nouveau site" }));

    // Assert
    const fuseau = within(modale()).getByLabelText("Fuseau horaire");
    expect(fuseau).toHaveValue("");
    expect(within(fuseau).getAllByRole("option")[0]).toHaveTextContent("Fuseau par défaut de la plateforme");
    expect(within(fuseau).getByRole("option", { name: "America/Toronto" })).toBeInTheDocument();
    expect(fuseau).toHaveAccessibleDescription("Les heures de service et de livraison du site s'expriment dans ce fuseau.");
  });

  it("explique sous chaque champ ce qu'il faut corriger", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN);
    await utilisateur.click(await screen.findByRole("button", { name: "Nouveau site" }));
    await utilisateur.type(within(modale()).getByLabelText("Capacité (couverts par repas, facultatif)"), "0");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le site" }));

    // Assert
    const code = within(modale()).getByLabelText("Code");
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Certaines valeurs sont invalides.");
    expect(code).toHaveAttribute("aria-invalid", "true");
    expect(code).toHaveAccessibleDescription(expect.stringContaining("Saisissez un code de 1 à 30 caractères"));
    expect(within(modale()).getByLabelText("Nom")).toHaveAccessibleDescription("Saisissez un nom de 2 à 150 caractères.");
    expect(within(modale()).getByLabelText("Capacité (couverts par repas, facultatif)"))
      .toHaveAccessibleDescription(expect.stringContaining("Saisissez une capacité entière de 1 à 100 000 couverts."));
    expect(await violations(container)).toEqual([]);
  });

  it("explique une région refusée par le serveur sous la liste des régions", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const organisation = new OrganisationMemoire();
    organisation.creerInstallation = () => Promise.reject(new ErreurApi(400, "commun.validation.invalide",
      [{ champ: "regionId", code: "organisation.installation.region-inconnue" }, { champ: "fuseau", code: "organisation.fuseau-invalide" }]));
    rendreRoute(CHEMIN, { organisation });
    await ouvrirCreation(utilisateur);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le site" }));

    // Assert
    expect(await within(modale()).findByText("Choisissez une région de votre organisation.")).toBeInTheDocument();
    expect(within(modale()).getByLabelText("Région (facultatif)")).toHaveAttribute("aria-invalid", "true");
    expect(within(modale()).getByLabelText("Fuseau horaire"))
      .toHaveAccessibleDescription(expect.stringContaining("Choisissez un fuseau horaire de la liste."));
  });

  it("refuse un code de site déjà utilisé dans le tenant", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { organisation: new OrganisationMemoire([CAMP]) });
    await ouvrirCreation(utilisateur);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le site" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Ce code de site est déjà utilisé.");
  });

  it("liste les régions triées par code et en ajoute une", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { organisation: new OrganisationMemoire([], { regions: [NORD] }) });
    await utilisateur.click(await screen.findByRole("button", { name: "Régions" }));
    await within(modale()).findByRole("list", { name: "Régions de l'organisation" });
    await utilisateur.type(within(modale()).getByLabelText("Code"), "est");
    await utilisateur.type(within(modale()).getByLabelText("Nom"), "Haute-Rive");
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter la région" }));

    // Assert
    await within(modale()).findByText("EST — Haute-Rive");
    expect(within(within(modale()).getByRole("list")).getAllByRole("listitem").map((element) => element.textContent))
      .toEqual(["EST — Haute-Rive", "NORD — Nord"]);
    expect(within(modale()).getByLabelText("Code")).toHaveValue("");
  });

  it("indique qu'aucune région n'est définie et refuse un code de région en double", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const organisation = new OrganisationMemoire();
    await organisation.creerRegion({ code: "NORD", nom: "Nord" });
    organisation.listerRegions = () => Promise.resolve([]);
    rendreRoute(CHEMIN, { organisation });
    await utilisateur.click(await screen.findByRole("button", { name: "Régions" }));
    await within(modale()).findByText("Aucune région n'est définie.");
    await utilisateur.type(within(modale()).getByLabelText("Code"), "NORD");
    await utilisateur.type(within(modale()).getByLabelText("Nom"), "Nord");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter la région" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Ce code de région est déjà utilisé.");
  });

  it("annonce une erreur de lecture des régions", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const organisation = new OrganisationMemoire();
    organisation.listerRegions = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
    rendreRoute(CHEMIN, { organisation });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Régions" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("ouvre un lieu de stockage typé dans un site et vide le formulaire", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { organisation: new OrganisationMemoire([CAMP], { typesLieux: TYPES_LIEUX }) });
    await utilisateur.click(await screen.findByRole("button", { name: "Lieux de stockage de CAMP-NORD" }));
    await within(modale()).findByText("Aucun lieu de stockage n'est ouvert dans ce site.");
    await utilisateur.type(within(modale()).getByLabelText("Code"), "froid");
    await utilisateur.type(within(modale()).getByLabelText("Nom"), "Chambre froide");
    const type = within(modale()).getByLabelText("Type de lieu (facultatif)");
    await within(type).findByRole("option", { name: "Réfrigéré" });
    expect(within(type).getAllByRole("option").map((option) => option.textContent)).toEqual(["Sans type", "Réfrigéré"]);
    await utilisateur.selectOptions(type, "Réfrigéré");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ouvrir le lieu de stockage" }));

    // Assert
    const liste = await within(modale()).findByRole("list", { name: "Lieux de stockage du site" });
    expect(liste).toHaveTextContent("FROID — Chambre froide (Réfrigéré)");
    expect(within(modale()).getByLabelText("Code")).toHaveValue("");
    expect(await violations(container)).toEqual([]);
  });

  it("affiche « Sans type » pour un lieu de stockage non typé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const organisation = new OrganisationMemoire([CAMP]);
    await organisation.ouvrirLieuStockage("i-camp", { code: "SEC", nom: "Réserve sèche", typeId: "" });
    rendreRoute(CHEMIN, { organisation });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Lieux de stockage de CAMP-NORD" }));

    // Assert
    expect(await within(modale()).findByRole("listitem")).toHaveTextContent("SEC — Réserve sèche (Sans type)");
  });

  it("refuse un lieu de stockage déjà présent dans le site", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const organisation = new OrganisationMemoire([CAMP]);
    await organisation.ouvrirLieuStockage("i-camp", { code: "FROID", nom: "Chambre froide", typeId: "" });
    rendreRoute(CHEMIN, { organisation });
    await utilisateur.click(await screen.findByRole("button", { name: "Lieux de stockage de CAMP-NORD" }));
    await utilisateur.type(within(modale()).getByLabelText("Code"), "FROID");
    await utilisateur.type(within(modale()).getByLabelText("Nom"), "Chambre froide");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ouvrir le lieu de stockage" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Ce code de lieu de stockage est déjà utilisé dans le site.");
  });

  it("n'offre aucune ouverture de lieu dans un site fermé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { organisation: new OrganisationMemoire([CAF]) });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Lieux de stockage de CAF-SUD" }));

    // Assert
    expect(within(modale()).getByText("Ce site est fermé : aucun lieu de stockage ne peut y être ouvert.")).toBeInTheDocument();
    expect(within(modale()).queryByRole("button", { name: "Ouvrir le lieu de stockage" })).not.toBeInTheDocument();
  });

  it("annonce une erreur de lecture des lieux de stockage", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const organisation = new OrganisationMemoire([CAMP]);
    organisation.listerLieuxStockage = () => Promise.reject(new ErreurApi(404, "organisation.installation.introuvable"));
    rendreRoute(CHEMIN, { organisation });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Lieux de stockage de CAMP-NORD" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Ce site est introuvable.");
  });

  it("exige une date pour fermer un site", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { organisation: new OrganisationMemoire([CAMP]) });
    await utilisateur.click(await screen.findByRole("button", { name: "Fermer CAMP-NORD" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Fermer le site" }));

    // Assert
    expect(await within(modale()).findByLabelText("Date de fermeture")).toHaveAccessibleDescription("Saisissez la date de fermeture.");
    expect(await violations(container)).toEqual([]);
  });

  it("ferme un site qui devient inactif", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { organisation: new OrganisationMemoire([CAMP]) });
    await utilisateur.click(await screen.findByRole("button", { name: "Fermer CAMP-NORD" }));
    await utilisateur.type(within(modale()).getByLabelText("Date de fermeture"), "2026-01-01");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Fermer le site" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "Inactif" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("explique une fermeture refusée par une affectation qui la dépasse (VF-01d)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const organisation = new OrganisationMemoire([CAMP]);
    organisation.fermerInstallation = () => Promise.reject(new ErreurApi(422, "organisation.installation.affectations-au-dela"));
    const { container } = rendreRoute(CHEMIN, { organisation });
    await utilisateur.click(await screen.findByRole("button", { name: "Fermer CAMP-NORD" }));
    await utilisateur.type(within(modale()).getByLabelText("Date de fermeture"), "2026-01-01");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Fermer le site" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent(
      "Une affectation de ce site commence à cette date ou après, ou se termine après elle.");
    expect(await violations(container)).toEqual([]);
  });

  it("ferme la modale sans rien enregistrer", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { organisation: new OrganisationMemoire([CAMP]) });
    await utilisateur.click(await screen.findByRole("button", { name: "Fermer CAMP-NORD" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(screen.getByRole("cell", { name: "Actif" })).toBeInTheDocument();
  });

  it("affiche l'administration et le type en anglais", async () => {
    // Act
    rendreRoute(CHEMIN, { organisation: new OrganisationMemoire([CAMP], { types: TYPES }), langue: "en-CA" });

    // Assert
    expect(await screen.findByRole("button", { name: "Storage locations of CAMP-NORD" })).toBeInTheDocument();
    expect(await screen.findByRole("cell", { name: "Work camp" })).toBeInTheDocument();
  });

  it("ne propose que les types de site en vigueur et crée un site typé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { organisation: new OrganisationMemoire([], { types: TYPES }) });
    await ouvrirCreation(utilisateur);
    const type = within(modale()).getByLabelText("Type de site (facultatif)");
    await within(type).findByRole("option", { name: "Camp de travailleurs" });
    expect(within(type).getAllByRole("option").map((option) => option.textContent)).toEqual(["Aucun type", "Camp de travailleurs"]);
    await utilisateur.selectOptions(type, "Camp de travailleurs");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le site" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "Camp de travailleurs" })).toBeInTheDocument();
  });

  it("permet de créer un site sans type ni région quand ces listes sont indisponibles", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const organisation = new OrganisationMemoire([], { types: TYPES });
    organisation.listerTypes = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
    organisation.listerRegions = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
    rendreRoute(CHEMIN, { organisation });
    await ouvrirCreation(utilisateur);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le site" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "Aucun type" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("explique un type refusé par le serveur sous la liste des types", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const organisation = new OrganisationMemoire([], { types: TYPES });
    organisation.creerInstallation = () => Promise.reject(new ErreurApi(400, "commun.validation.invalide",
      [{ champ: "typeId", code: "organisation.installation.type-inconnu" }]));
    const { container } = rendreRoute(CHEMIN, { organisation });
    await utilisateur.click(await screen.findByRole("button", { name: "Nouveau site" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le site" }));

    // Assert
    const type = within(modale()).getByLabelText("Type de site (facultatif)");
    expect(await within(modale()).findByText("Choisissez un type de site en vigueur.")).toBeInTheDocument();
    expect(type).toHaveAttribute("aria-invalid", "true");
    expect(type).toHaveAccessibleDescription("Choisissez un type de site en vigueur.");
    expect(await violations(container)).toEqual([]);
  });

  it("désigne un catalogue quelconque du tenant pour chacun des deux usages", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const organisation = new OrganisationMemoire();
    organisation.parametres = { catalogueTypesInstallationId: null, catalogueTypesLieuxId: null, catalogues: CATALOGUES };
    const { container } = rendreRoute(CHEMIN, { organisation });
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres" }));
    const sites = await within(modale()).findByLabelText("Catalogue des types de site");
    expect(sites).toHaveValue("");
    expect(await violations(container)).toEqual([]);
    await utilisateur.selectOptions(sites, "natures-de-site — Natures de site");
    await utilisateur.selectOptions(within(modale()).getByLabelText("Catalogue des types de lieu de stockage"), "lieux-froids — Lieux froids");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(organisation.parametres).toMatchObject({ catalogueTypesInstallationId: "k-sites", catalogueTypesLieuxId: "k-lieux" });
  });

  it("présélectionne les catalogues déjà désignés", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const organisation = new OrganisationMemoire();
    organisation.parametres = { catalogueTypesInstallationId: "k-sites", catalogueTypesLieuxId: "k-lieux", catalogues: CATALOGUES };
    rendreRoute(CHEMIN, { organisation });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres" }));

    // Assert
    expect(await within(modale()).findByLabelText("Catalogue des types de site")).toHaveValue("k-sites");
    expect(within(modale()).getByLabelText("Catalogue des types de lieu de stockage")).toHaveValue("k-lieux");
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

  it("explique un catalogue de lieux refusé par le serveur sous sa liste", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const organisation = new OrganisationMemoire();
    organisation.parametres = { catalogueTypesInstallationId: null, catalogueTypesLieuxId: null, catalogues: CATALOGUES };
    organisation.designerCatalogues = () => Promise.reject(new ErreurApi(400, "commun.validation.invalide",
      [{ champ: "catalogueTypesLieuxId", code: "organisation.parametres.catalogue-inconnu" }]));
    rendreRoute(CHEMIN, { organisation });
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres" }));
    await within(modale()).findByLabelText("Catalogue des types de site");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    expect(await within(modale()).findByText("Choisissez un catalogue de votre organisation.")).toBeInTheDocument();
    expect(within(modale()).getByLabelText("Catalogue des types de lieu de stockage")).toHaveAttribute("aria-invalid", "true");
    expect(within(modale()).getByLabelText("Catalogue des types de site")).toHaveAttribute("aria-invalid", "false");
  });
});
