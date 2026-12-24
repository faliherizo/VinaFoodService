import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import type { Bornes, CoutRecette } from "../../domaine/modele/Cout";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { CoutMemoire, type ContenuCout } from "../../../test/CoutMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/planification/couts";
const CASSEROLE = { id: "t-cas", code: "CASSEROLE", libelles: { "fr-CA": "Casserole", "en-CA": "Casserole dish" } };
const DESSERT = { id: "t-des", code: "DESSERT", libelles: { "fr-CA": "Dessert" } };
const KG = { id: "u-kg", code: "KG", libelles: { "fr-CA": "kg" } };
const OFFRE = { fournisseur: "Distribution Nord", codeProduit: "P-100", format: "Caisse 10 kg", prix: 52, coutUnitaire: 5.2 };
const SAUTE: CoutRecette = { recetteId: "r-saute", nom: "Sauté de poulet", typePlatId: "t-cas", version: 2, portions: 10, cout: 7.87,
  coutParPortion: 0.79, estPartiel: false, devise: "CAD", intervalle: "NEUTRE",
  lignes: [{ rang: 1, denreeId: "d-poulet", denree: "Poulet", quantite: 1.5, uniteId: "u-kg", cout: 7.87, cause: null, offre: OFFRE }] };
const CREME: CoutRecette = { recetteId: "r-creme", nom: "Poulet à la crème", typePlatId: "t-cas", version: 1, portions: 8, cout: 8.14,
  coutParPortion: 1.02, estPartiel: true, devise: "CAD", intervalle: null,
  lignes: [{ rang: 1, denreeId: "d-poulet", denree: "Poulet", quantite: 1.5, uniteId: "u-kg", cout: 8.14, cause: null, offre: OFFRE },
    { rang: 2, denreeId: "d-farine", denree: "Farine", quantite: 0.2, uniteId: "u-kg", cout: null, cause: "SANS_PRIX", offre: null },
    { rang: 3, denreeId: "d-retiree", denree: null, quantite: null, uniteId: null, cout: null, cause: "SANS_CONVERSION",
      offre: { ...OFFRE, fournisseur: "", format: "" } }] };
const POUDING: CoutRecette = { ...SAUTE, recetteId: "r-pouding", nom: "Pouding", typePlatId: "t-des", intervalle: null, lignes: [] };
const BORNES: Bornes = { typePlatId: "t-cas", borneBasse: 0.7, borneHaute: 1.2, devise: "CAD", version: 3 };

function contenu(surcharge: ContenuCout = {}): ContenuCout {
  return { sites: [{ id: "s-camp", code: "CAMP-NORD", nom: "Camp Nord" }], references: { typesPlat: [CASSEROLE, DESSERT], unites: [KG] },
    fournisseurs: [{ id: "f-nord", nom: "Distribution Nord" }, { id: "f-x", nom: "" }], couts: [CREME, SAUTE, POUDING], bornes: [BORNES],
    ...surcharge };
}

function gestionnaire(): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "cout.lire", "cout.ecrire"];
  return configuration;
}

/** Doublure qui refuse toute écriture des bornes : personne hors de la portée de tous les sites. */
class CoutHorsPortee extends CoutMemoire {
  override remplacerBornes(): Promise<void> {
    return Promise.reject(new ErreurApi(403, "cout.bornes.hors-portee"));
  }
}

type LectureEnPanne = "sites" | "fournisseurs" | "bornes";

/** Doublure dont une lecture échoue (service indisponible) : la page le dit au lieu d'afficher une liste vide. */
class CoutEnPanne extends CoutMemoire {
  private static readonly PANNE = new ErreurApi(503, "commun.service-indisponible");

  constructor(private readonly lecture: LectureEnPanne, contenuInitial: ContenuCout) {
    super(contenuInitial);
  }

  override listerSites() {
    return this.lecture === "sites" ? Promise.reject(CoutEnPanne.PANNE) : super.listerSites();
  }

  override listerFournisseurs() {
    return this.lecture === "fournisseurs" ? Promise.reject(CoutEnPanne.PANNE) : super.listerFournisseurs();
  }

  override listerBornes() {
    return this.lecture === "bornes" ? Promise.reject(CoutEnPanne.PANNE) : super.listerBornes();
  }
}

function rangee(tableau: HTMLElement, rang: number): HTMLElement {
  const ligne = within(tableau).getAllByRole("row")[rang];
  if (ligne === undefined) throw new Error(`Rangée ${String(rang)} absente`);
  return ligne;
}

async function choisirSite(utilisateur: ReturnType<typeof userEvent.setup>): Promise<void> {
  const site = screen.getByLabelText("Site");
  await within(site).findByRole("option", { name: "CAMP-NORD — Camp Nord" });
  await utilisateur.selectOptions(site, "CAMP-NORD — Camp Nord");
}

async function ouvrirBornes(utilisateur: ReturnType<typeof userEvent.setup>): Promise<HTMLElement> {
  await utilisateur.click(await screen.findByRole("button", { name: "Modifier les bornes" }));
  return screen.getByRole("dialog");
}

describe("PageCoutsRecettes", () => {
  it("invite à choisir un site avant tout calcul", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { cout: new CoutMemoire(contenu()) });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Coût de revient" })).toBeInTheDocument();
    expect(screen.getByText("Choisissez un site pour calculer le coût de ses recettes.")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Recalculer" })).toBeDisabled();
    expect(await violations(container)).toEqual([]);
  });

  it("écrit les bornes dans la devise de tenue qu'elles portent (VF-88)", async () => {
    // Act
    rendreRoute(CHEMIN, { cout: new CoutMemoire(contenu({ bornes: [{ ...BORNES, devise: "EUR" }] })) });

    // Assert
    expect(await screen.findByText("Casserole : neutre de 0,70 € à 1,20 € par portion")).toBeInTheDocument();
  });

  it("écrit les montants dans la devise de tenue du tenant portée par le coût (VF-88)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { cout: new CoutMemoire(contenu({ couts: [{ ...SAUTE, devise: "EUR" }] })) });

    // Act
    await choisirSite(utilisateur);

    // Assert
    const tableau = await screen.findByRole("table", { name: "Coût des recettes au site" });
    expect(rangee(tableau, 1)).toHaveTextContent("Sauté de poulet7,87 €100,79 €NeutreAucun");
  });

  it("chiffre les recettes du site et signale les coûts partiels sans les compter à 0 $", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { cout: new CoutMemoire(contenu()) });

    // Act
    await choisirSite(utilisateur);

    // Assert
    const tableau = await screen.findByRole("table", { name: "Coût des recettes au site" });
    expect(screen.getByText(/Attention : 1 recette de cette page a des ingrédients sans prix/)).toBeInTheDocument();
    expect(screen.getByText("Fournisseurs qui desservent ce site : Distribution Nord, Fournisseur inconnu.")).toBeInTheDocument();
    const [creme, saute, pouding] = [rangee(tableau, 1), rangee(tableau, 2), rangee(tableau, 3)];
    expect(within(creme).getAllByRole("cell")[0]).toHaveTextContent("au moins 8,14 $");
    expect(creme).toHaveTextContent("Non classé (coût partiel)");
    expect(within(creme).getByRole("link", { name: "Farine : sans prix" })).toHaveAttribute("href", "/approvisionnement/catalogue/d-farine");
    expect(within(creme).getByRole("link", { name: "Denrée retirée du catalogue : unité sans conversion" })).toBeInTheDocument();
    expect(saute).toHaveTextContent("Sauté de poulet7,87 $100,79 $NeutreAucun");
    expect(within(saute).getByRole("link", { name: "Sauté de poulet" })).toHaveAttribute("href", "/planification/recettes/r-saute");
    expect(pouding).toHaveTextContent("Sans bornes");
    expect(await violations(container)).toEqual([]);
  });

  it("annonce qu'aucun contrat ne dessert le site", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { cout: new CoutMemoire(contenu({ fournisseurs: [] })) });

    // Act
    await choisirSite(utilisateur);

    // Assert
    expect(await screen.findByText("Aucun contrat d'approvisionnement ne dessert ce site.")).toBeInTheDocument();
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("indique qu'aucune recette active n'est à chiffrer quand aucun type n'est filtré", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { cout: new CoutMemoire(contenu({ couts: [] })) });

    // Act
    await choisirSite(utilisateur);

    // Assert
    expect(await screen.findByText("Aucune recette active à chiffrer.")).toBeInTheDocument();
  });

  it("annonce que les sites ne peuvent être lus", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { cout: new CoutEnPanne("sites", contenu()) });

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
    expect(within(screen.getByLabelText("Site")).queryByRole("option", { name: "CAMP-NORD — Camp Nord" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("annonce que les fournisseurs du site ne peuvent être lus, sans chiffrer", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { cout: new CoutEnPanne("fournisseurs", contenu()) });

    // Act
    await choisirSite(utilisateur);

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
  });

  it("annonce que les bornes ne peuvent être lues", async () => {
    // Act
    rendreRoute(CHEMIN, { cout: new CoutEnPanne("bornes", contenu()) });

    // Assert
    const carte = await screen.findByRole("region", { name: "Intervalles de coût" });
    expect(await within(carte).findByRole("alert")).toBeInTheDocument();
  });

  it("filtre par type de plat et date, puis indique qu'aucune recette n'y correspond", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const cout = new CoutMemoire(contenu({ couts: [SAUTE] }));
    rendreRoute(CHEMIN, { cout });
    await choisirSite(utilisateur);
    await screen.findByRole("table");
    await utilisateur.selectOptions(screen.getByLabelText("Type de plat"), "Dessert");

    // Act
    await utilisateur.type(screen.getByLabelText("Date des prix"), "2027-01-02");

    // Assert
    expect(await screen.findByText("Aucune recette pour ce type de plat.")).toBeInTheDocument();
    expect(cout.demandes.at(-1)).toEqual({ siteId: "s-camp", date: "2027-01-02", typePlatId: "t-des" });
  });

  it("recalcule à la demande", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const cout = new CoutMemoire(contenu());
    rendreRoute(CHEMIN, { cout });
    await choisirSite(utilisateur);
    await screen.findByRole("table");
    const avant = cout.demandes.length;

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Recalculer" }));

    // Assert
    await screen.findByRole("table");
    expect(cout.demandes.length).toBeGreaterThan(avant);
  });

  it("annonce l'échec du calcul", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { cout: new CoutMemoire(contenu({ panne: new ErreurApi(404, "cout.site.introuvable") })) });

    // Act
    await choisirSite(utilisateur);

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Ce site est introuvable ou hors de votre portée.");
    expect(await violations(container)).toEqual([]);
  });

  it("pagine les coûts côté serveur", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const couts = Array.from({ length: 21 }, (_v, rang) => ({ ...SAUTE, recetteId: `r-${String(rang)}`, nom: `Recette ${String(rang)}` }));
    rendreRoute(CHEMIN, { cout: new CoutMemoire(contenu({ couts })) });
    await choisirSite(utilisateur);
    await screen.findByRole("link", { name: "Recette 0" });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await screen.findByRole("link", { name: "Recette 20" })).toBeInTheDocument();
  });

  it("décompose le coût d'une recette par ingrédient, avec l'offre retenue", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { cout: new CoutMemoire(contenu()) });
    await choisirSite(utilisateur);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Détail du coût de Poulet à la crème" }));

    // Assert
    const modale = screen.getByRole("dialog", { name: "Détail du coût — Poulet à la crème" });
    expect(modale).toHaveTextContent("Version 1, 8 portions.");
    expect(modale).toHaveTextContent("Coût partiel : au moins un ingrédient n'a pas de prix");
    const [, poulet, farine, retiree] = within(within(modale).getByRole("table")).getAllByRole("row");
    expect(poulet).toHaveTextContent("Poulet1,5 kgDistribution NordP-100 — Caisse 10 kg52,00 $5,20 $8,14 $");
    expect(farine).toHaveTextContent("Farine0,2 kgAucune offre au siteSans prix");
    expect(retiree).toHaveTextContent("Denrée retirée du catalogueUnité sans conversionFournisseur inconnuP-100");
    expect(await violations(container)).toEqual([]);
  });

  it("ferme le détail et revient au tableau", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { cout: new CoutMemoire(contenu()) });
    await choisirSite(utilisateur);
    await utilisateur.click(await screen.findByRole("button", { name: "Détail du coût de Sauté de poulet" }));

    // Act
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(screen.getByRole("table", { name: "Coût des recettes au site" })).toBeInTheDocument();
  });

  it("ferme les bornes sans rien enregistrer", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const cout = new CoutMemoire(contenu());
    rendreRoute(CHEMIN, { cout, configuration: gestionnaire() });
    const modale = await ouvrirBornes(utilisateur);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(await cout.listerBornes()).toEqual([BORNES]);
  });

  it("décompose un coût complet sans avertissement", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { cout: new CoutMemoire(contenu()) });
    await choisirSite(utilisateur);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Détail du coût de Sauté de poulet" }));

    // Assert
    const modale = screen.getByRole("dialog");
    expect(modale).toHaveTextContent("Coût de la recette : 7,87 $ · par portion : 0,79 $");
    expect(within(modale).queryByText(/Coût partiel/)).not.toBeInTheDocument();
  });

  it("montre les bornes des intervalles sans offrir de les modifier sans la permission d'écrire", async () => {
    // Act
    rendreRoute(CHEMIN, { cout: new CoutMemoire(contenu()) });

    // Assert
    const carte = await screen.findByRole("region", { name: "Intervalles de coût" });
    expect(await within(carte).findByText("Casserole : neutre de 0,70 $ à 1,20 $ par portion")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Modifier les bornes" })).not.toBeInTheDocument();
  });

  it("indique qu'aucun type de plat n'est borné", async () => {
    // Act
    rendreRoute(CHEMIN, { cout: new CoutMemoire(contenu({ bornes: [] })) });

    // Assert
    expect(await screen.findByText("Aucun type de plat n'a de bornes.")).toBeInTheDocument();
  });

  it("enregistre de nouvelles bornes sur la version lue", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { cout: new CoutMemoire(contenu()), configuration: gestionnaire() });
    const modale = await ouvrirBornes(utilisateur);
    const basse = within(modale).getByLabelText("Borne basse (par portion)");
    await within(modale).findByDisplayValue("0,70");
    expect(await violations(container)).toEqual([]);
    await utilisateur.clear(basse);
    await utilisateur.type(basse, "0,80");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les bornes" }));

    // Assert
    expect(await screen.findByText("Casserole : neutre de 0,80 $ à 1,20 $ par portion")).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("borne un type jamais borné, puis refuse un ordre inversé en nommant le champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { cout: new CoutMemoire(contenu()), configuration: gestionnaire() });
    const modale = await ouvrirBornes(utilisateur);
    await utilisateur.selectOptions(within(modale).getByLabelText("Type de plat"), "Dessert");
    await utilisateur.type(within(modale).getByLabelText("Borne basse (par portion)"), "2");
    await utilisateur.type(within(modale).getByLabelText("Borne haute (par portion)"), "1");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les bornes" }));

    // Assert
    expect(await within(modale).findByText("La borne haute doit dépasser la borne basse.")).toBeInTheDocument();
    expect(within(modale).getByLabelText("Borne haute (par portion)")).toHaveAttribute("aria-invalid", "true");
    expect(within(modale).queryByRole("alert")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("refuse une borne illisible ou absente", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { cout: new CoutMemoire(contenu({ bornes: [] })), configuration: gestionnaire() });
    const modale = await ouvrirBornes(utilisateur);
    await utilisateur.type(within(modale).getByLabelText("Borne basse (par portion)"), "0,005");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les bornes" }));

    // Assert
    expect(await within(modale).findAllByText("Saisissez un montant de 0,01 à 10 000 dans la devise de tenue, au cent (ex. 0,70).")).toHaveLength(2);
  });

  it("annonce une modification concurrente et relit la version courante", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const cout = new CoutMemoire(contenu());
    rendreRoute(CHEMIN, { cout, configuration: gestionnaire() });
    const modale = await ouvrirBornes(utilisateur);
    await within(modale).findByDisplayValue("0,70");
    await cout.remplacerBornes("t-cas", { borneBasse: "0,60", borneHaute: "1,20" }, 3);
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les bornes" }));
    const recharger = await within(modale).findByRole("button", { name: "Recharger la version courante" });

    // Act
    await utilisateur.click(recharger);

    // Assert
    expect(await within(modale).findByDisplayValue("0,60")).toBeInTheDocument();
    expect(within(modale).queryByRole("alert")).not.toBeInTheDocument();
  });

  it("annonce qu'une personne limitée à certains sites ne modifie pas les bornes", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { cout: new CoutHorsPortee(contenu()), configuration: gestionnaire() });
    const modale = await ouvrirBornes(utilisateur);
    await within(modale).findByDisplayValue("0,70");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les bornes" }));

    // Assert
    expect(await within(modale).findByRole("alert")).toHaveTextContent("Seule une personne qui gère tous les sites modifie les bornes");
  });

  it("retient le premier type de plat reçu après l'ouverture de la modale", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    let livrer: (references: { typesPlat: readonly typeof CASSEROLE[]; unites: readonly typeof KG[] }) => void = () => undefined;
    const cout = new CoutMemoire(contenu());
    cout.lireReferences = () => new Promise((resoudre) => { livrer = resoudre; });
    rendreRoute(CHEMIN, { cout, configuration: gestionnaire() });
    const modale = await ouvrirBornes(utilisateur);
    expect(within(modale).getByRole("button", { name: "Enregistrer les bornes" })).toBeDisabled();

    // Act
    livrer({ typesPlat: [CASSEROLE], unites: [KG] });

    // Assert
    expect(await within(modale).findByDisplayValue("0,70")).toBeInTheDocument();
    expect(within(modale).getByRole("button", { name: "Enregistrer les bornes" })).toBeEnabled();
  });

  it("s'affiche en anglais", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { cout: new CoutMemoire(contenu()), langue: "en-CA" });
    const site = screen.getByLabelText("Site");
    await within(site).findByRole("option", { name: "CAMP-NORD — Camp Nord" });

    // Act
    await utilisateur.selectOptions(site, "CAMP-NORD — Camp Nord");

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Recipe costing" })).toBeInTheDocument();
    expect(await screen.findByText("Casserole dish: neutral from $0.70 to $1.20 per serving")).toBeInTheDocument();
    expect(screen.getAllByText("at least")).not.toHaveLength(0);
  });
});
