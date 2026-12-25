import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import {
  VALIDATION_VIERGE, type CoutPrevisionnel, type GabaritMets, type MetsClasse, type ReferenceMenu, type ReferencesMenu, type RepasCompose,
  type SaisieRepas,
} from "../../domaine/modele/Composition";
import { LIGNEE_PREMIERE, type Cycle, type Site } from "../../domaine/modele/Cycle";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { MenuMemoire, type ContenuMenu } from "../../../test/MenuMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/planification/cycles/c-hiver";
const CAMP: Site = { id: "s-camp", code: "CAMP-NORD", nom: "Camp Nord", estActif: true };
const DINER: ReferenceMenu = { id: "t-diner", code: "DINER", libelles: { "fr-CA": "Dîner", "en-CA": "Lunch" }, estEnVigueur: true };
const REFERENCES: ReferencesMenu = { typesSite: [], typesRepas: [DINER], typesPlat: [], familles: [] };
const METS: readonly MetsClasse[] = [
  { id: "m-saute", nom: "Sauté de protéines", typePlatId: null, familles: [], version: 0 },
  { id: "m-soupe", nom: "Soupe aux pois", typePlatId: null, familles: [], version: 0 },
  { id: "m-tarte", nom: "Tarte au sucre", typePlatId: null, familles: [], version: 0 }];
const DINER_JOUR_1: RepasCompose = { jour: 1, recommandes: [], typeRepasId: "t-diner", choix: [
  { id: "m-saute", nom: "Sauté de protéines", typePlatId: null, estActif: true },
  { id: "m-soupe", nom: "Soupe aux pois", typePlatId: null, estActif: true },
  { id: "m-tarte", nom: "Tarte au sucre", typePlatId: null, estActif: true }],
variantes: [{ recetteId: "m-saute", substitutions: [{ rang: 1, denreeId: "d-soya" }] }] };
const HIVER: Cycle = { id: "c-hiver", lignee: LIGNEE_PREMIERE, siteId: "s-camp", nom: "Cycle hiver", dureeJours: 7, debut: "2027-01-04", etat: "BROUILLON",
  exceptions: [], version: 2, validation: VALIDATION_VIERGE, repas: [DINER_JOUR_1] };
const GABARIT: GabaritMets = { recetteId: "m-saute", version: 3, composantes: [
  { rang: 1, prevue: { id: "d-lait", nom: "Lait" }, substituts: [{ id: "d-soya", nom: "Boisson de soya" }, { id: "d-avoine", nom: null }] },
  { rang: 2, prevue: { id: "d-farine", nom: "Farine" }, substituts: [{ id: "d-riz", nom: "Farine de riz" }] }] };
const COUT: CoutPrevisionnel = { date: "2026-12-05", regle: "parts-egales", cout: 4.5, estPartiel: true, moyenneParJour: 0.64,
  facteurs: { strategie: "popularite-observee", repasParPopularite: 0, repasPartsEgales: 1 }, metsIncomplets: ["m-soupe"],
  jours: [{ jour: 1, cout: 4.5, estPartiel: true, repas: [{ typeRepasId: "t-diner", cout: 4.5, estPartiel: true, ponderation: "PARTS_EGALES",
    choix: [
      { recetteId: "m-saute", substitutions: [{ rang: 1, denreeId: "d-soya" }], coutParPortion: 3.25, estPartiel: false, cause: null, part: 0.3333 },
      { recetteId: "m-soupe", substitutions: [], coutParPortion: null, estPartiel: true, cause: "SANS_VERSION_ACTIVE", part: 0.3333 },
      { recetteId: "m-tarte", substitutions: [], coutParPortion: 1.2, estPartiel: true, cause: "COUT_PARTIEL", part: 0.3333 }] }] }] };

function avec(...permissions: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, ...permissions];
  return configuration;
}

function menu(contenu: ContenuMenu = {}): MenuMemoire {
  return new MenuMemoire([HIVER], { sites: [CAMP], references: REFERENCES, mets: METS, cout: COUT, gabarits: [GABARIT], ...contenu });
}

/** Doublure qui refuse la variante du premier mets envoyé (400 par champ). */
class MenuVarianteRefusee extends MenuMemoire {
  override composerRepas(): Promise<void> {
    return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ: "variantes[0].substitutions", code: "menu.variante.non-prevue" }]));
  }
}

/** Doublure qui retient la saisie reçue. */
class MenuQuiRetient extends MenuMemoire {
  saisie: SaisieRepas | null = null;

  override composerRepas(id: string, saisie: SaisieRepas, version: number): Promise<void> {
    this.saisie = saisie;
    return super.composerRepas(id, saisie, version);
  }
}

function largeur(pixels: number): void {
  Object.defineProperty(window, "innerWidth", { configurable: true, value: pixels });
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

/** Cellule du dîner du jour 1, trouvée par son plat principal. */
function cellule(): HTMLElement {
  return screen.getByText("Sauté de protéines").closest("td") ?? document.body;
}

afterEach(() => largeur(1024));

describe("PageCycle — coûts des menus (VF-89)", () => {
  it("affiche à la demande le coût par portion de chaque plat, partiel ou non disponible avec sa cause", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.ecrire", "cout.lire") });
    const caseCouts = await screen.findByRole("checkbox", { name: "Afficher les coûts par plat" });
    await screen.findByRole("region", { name: "Coût prévisionnel" });

    // Act
    await utilisateur.click(caseCouts);

    // Assert
    expect(caseCouts).toBeChecked();
    await waitFor(() => expect(cellule()).toHaveTextContent(/Coût par portion : 3,25\s\$/));
    expect(cellule()).toHaveTextContent("Non disponibleAucune version active");
    expect(cellule()).toHaveTextContent(/au moins 1,20\s\$/);
    expect(await violations(container)).toEqual([]);
  });

  it("ne montre aucun coût par plat tant que la case n'est pas cochée, sous 1 680 px", async () => {
    // Arrange
    largeur(1280);

    // Act
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec("cout.lire") });

    // Assert
    expect(await screen.findByRole("checkbox", { name: "Afficher les coûts par plat" })).not.toBeChecked();
    await screen.findByText("Sauté de protéines");
    await screen.findByRole("region", { name: "Coût prévisionnel" });
    expect(cellule()).not.toHaveTextContent("Coût par portion");
  });

  it("coche d'office les coûts par plat à 1 680 px, et les retire si on décoche", async () => {
    // Arrange
    largeur(1680);
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec("cout.lire") });
    const caseCouts = await screen.findByRole("checkbox", { name: "Afficher les coûts par plat" });
    await screen.findByText("Sauté de protéines");
    await waitFor(() => expect(cellule()).toHaveTextContent("Coût par portion"));

    // Act
    await utilisateur.click(caseCouts);

    // Assert
    expect(caseCouts).not.toBeChecked();
    expect(cellule()).not.toHaveTextContent("Coût par portion");
  });

  it("n'offre pas les coûts par plat sans cout.lire", async () => {
    // Arrange
    largeur(1680);

    // Act
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec() });

    // Assert
    await screen.findByText("Sauté de protéines");
    expect(screen.queryByRole("checkbox", { name: "Afficher les coûts par plat" })).not.toBeInTheDocument();
    expect(cellule()).not.toHaveTextContent("Coût par portion");
  });

  it("écrit sous le plat la variante servie, et la stratégie retenue avec les repas pondérés", async () => {
    // Arrange
    const configuration = avec("cout.lire");

    // Act
    rendreRoute(CHEMIN, { menu: menu(), configuration });

    // Assert
    await screen.findByText("Sauté de protéines");
    await waitFor(() => expect(cellule()).toHaveTextContent("Boisson de soya au lieu de Lait"));
    const cout = await screen.findByRole("region", { name: "Coût prévisionnel" });
    expect(cout).toHaveTextContent("Stratégie retenue par le tenant : popularite-observee");
    expect(cout).toHaveTextContent("Repas pondérés par la popularité : 0 ; repas aux parts égales : 1.");
  });

  it("nomme une denrée que le gabarit ne connaît plus", async () => {
    // Arrange
    const variantes = [{ recetteId: "m-saute", substitutions: [{ rang: 1, denreeId: "d-avoine" }] }];

    // Act
    rendreRoute(CHEMIN, { menu: new MenuMemoire([{ ...HIVER, repas: [{ ...DINER_JOUR_1, variantes }] }],
      { sites: [CAMP], references: REFERENCES, mets: METS, gabarits: [GABARIT] }), configuration: avec() });

    // Assert
    await screen.findByText("Sauté de protéines");
    await waitFor(() => expect(cellule()).toHaveTextContent("Denrée inconnue au lieu de Lait"));
  });

  it("choisit la variante servie d'un gabarit dans la modale et l'envoie avec le repas", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const doublure = new MenuQuiRetient([HIVER], { sites: [CAMP], references: REFERENCES, mets: METS, gabarits: [GABARIT] });
    const { container } = rendreRoute(CHEMIN, { menu: doublure, configuration: avec("menu.ecrire") });
    await utilisateur.click(await screen.findByRole("button", { name: "Composer : Dîner, jour 1" }));
    const farine = await within(modale()).findByLabelText("Au lieu de Farine");
    expect(within(modale()).getByLabelText("Au lieu de Lait")).toHaveValue("d-soya");
    expect(await violations(container)).toEqual([]);
    await utilisateur.selectOptions(farine, "Farine de riz");
    await utilisateur.selectOptions(within(modale()).getByLabelText("Au lieu de Lait"), "Lait (prévu)");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le repas" }));

    // Assert
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(doublure.saisie?.variantes).toEqual([{ recetteId: "m-saute", substitutions: [{ rang: 2, denreeId: "d-riz" }] }]);
    expect((await doublure.lireCycle("c-hiver")).repas[0]?.variantes).toEqual(doublure.saisie?.variantes);
  });

  it("garde la variante lue si la modale est enregistrée sans y toucher", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const doublure = new MenuQuiRetient([HIVER], { sites: [CAMP], references: REFERENCES, mets: METS });
    rendreRoute(CHEMIN, { menu: doublure, configuration: avec("menu.ecrire") });
    await utilisateur.click(await screen.findByRole("button", { name: "Composer : Dîner, jour 1" }));
    expect(await within(modale()).findByText("Aucun mets choisi n'offre de composante substituable.")).toBeInTheDocument();

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le repas" }));

    // Assert
    await waitFor(() => expect(doublure.saisie).not.toBeNull());
    expect(doublure.saisie?.variantes).toEqual(HIVER.repas[0]?.variantes);
  });

  it("oublie la variante d'un mets retiré du repas", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const doublure = new MenuQuiRetient([HIVER], { sites: [CAMP], references: REFERENCES, mets: METS });
    rendreRoute(CHEMIN, { menu: doublure, configuration: avec("menu.ecrire") });
    await utilisateur.click(await screen.findByRole("button", { name: "Composer : Dîner, jour 1" }));
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Retirer Sauté de protéines" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le repas" }));

    // Assert
    await waitFor(() => expect(doublure.saisie).not.toBeNull());
    expect(doublure.saisie?.variantes).toEqual([]);
  });

  it("nomme sous le plat une variante refusée par le serveur", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: new MenuVarianteRefusee([HIVER], { sites: [CAMP], references: REFERENCES, mets: METS, gabarits: [GABARIT] }),
      configuration: avec("menu.ecrire") });
    await utilisateur.click(await screen.findByRole("button", { name: "Composer : Dîner, jour 1" }));
    await within(modale()).findByLabelText("Au lieu de Farine");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le repas" }));

    // Assert
    expect(await within(modale()).findByText("La version active de ce mets ne prévoit pas cette substitution.")).toBeInTheDocument();
  });
});
