import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import {
  VALIDATION_VIERGE, type Controles, type PopularitesCycle, type ReferenceMenu, type ReferencesMenu,
} from "../../domaine/modele/Composition";
import { LIGNEE_PREMIERE, type Cycle } from "../../domaine/modele/Cycle";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { MenuMemoire, type ContenuMenu } from "../../../test/MenuMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/planification/cycles/c-hiver";
const DINER: ReferenceMenu = { id: "t-diner", code: "DINER", libelles: { "fr-CA": "Dîner", "en-CA": "Lunch" }, estEnVigueur: true };
const SOUPER: ReferenceMenu = { id: "t-souper", code: "SOUPER", libelles: { "fr-CA": "Souper", "en-CA": "Supper" }, estEnVigueur: true };
const CASSEROLE: ReferenceMenu = { id: "tp-cass", code: "CASSEROLE", libelles: { "fr-CA": "Casserole", "en-CA": "Casserole" },
  estEnVigueur: true };
const VEGE: ReferenceMenu = { id: "tp-vege", code: "VEGETARIEN", libelles: { "fr-CA": "Végétarien", "en-CA": "Vegetarian" },
  estEnVigueur: true };
const REFERENCES: ReferencesMenu = { typesSite: [], typesRepas: [DINER, SOUPER], typesPlat: [CASSEROLE, VEGE], familles: [] };
const HIVER: Cycle = { id: "c-hiver", lignee: LIGNEE_PREMIERE, siteId: "s-camp", nom: "Cycle hiver", dureeJours: 14, debut: "2027-01-04", etat: "BROUILLON",
  exceptions: [], version: 2, validation: VALIDATION_VIERGE, repas: [
    { variantes: [], recommandes: [], jour: 1, typeRepasId: "t-diner", choix: [
      { id: "m-saute", nom: "Sauté de protéines", typePlatId: "tp-cass", estActif: true },
      { id: "m-pouding", nom: "Pouding aux biscuits", typePlatId: "tp-vege", estActif: true },
      { id: "m-soupe", nom: "Soupe", typePlatId: null, estActif: true }] },
    { variantes: [], recommandes: [], jour: 1, typeRepasId: "t-souper", choix: [{ id: "m-saute", nom: "Sauté de protéines", typePlatId: "tp-cass", estActif: true }] },
    { variantes: [], recommandes: [], jour: 2, typeRepasId: "t-diner", choix: [{ id: "m-soupe", nom: "Soupe", typePlatId: null, estActif: true }] }] };
const POPULARITES: PopularitesCycle = { date: "2026-12-05", repas: [
  { jour: 1, typeRepasId: "t-diner", dateReference: "2027-01-04", estimee: true, repli: true, observations: 24,
    mets: [{ recetteId: "m-saute", typePlatId: "tp-cass", popularite: 61.8 }, { recetteId: "m-pouding", typePlatId: "tp-vege", popularite: 38.2 },
      { recetteId: "m-soupe", typePlatId: null, popularite: null }],
    facteurs: [{ source: "AUTRES_CHOIX", retenu: true, valeurs: ["tp-cass", "tp-vege"] },
      { source: "CONTINGENT", retenu: false, valeurs: ["Équipe A"] }, { source: "OBSERVATIONS", retenu: true, valeurs: ["24"] }] },
  { jour: 1, typeRepasId: "t-souper", dateReference: "2027-01-04", estimee: false, repli: true, observations: 2,
    mets: [{ recetteId: "m-saute", typePlatId: "tp-cass", popularite: null }],
    facteurs: [{ source: "OBSERVATIONS", retenu: true, valeurs: ["2"] }] }] };
const CONTROLES: Controles = { date: "2026-12-05", reglesFigeesLe: null, estBloquant: false, regles: [
  { regleId: "r-pop", strategie: "popularite-minimale", severite: "AVERTISSEMENT", statut: "NON_CONFORME",
    violations: [{ jour: 1, typeRepasId: "t-diner", mets: ["m-pouding"], facteurs: [{ code: "seuil", valeur: "40" },
      { code: "popularitePrevue", valeur: "38.2" }, { code: "observations", valeur: "24" }] }],
    facteurs: [{ code: "repasNonEstimes", valeur: "1" }] }] };

function avec(...permissions: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, ...permissions];
  return configuration;
}

function menu(contenu: ContenuMenu = {}): MenuMemoire {
  return new MenuMemoire([HIVER], { references: REFERENCES, popularites: POPULARITES, controles: CONTROLES, ...contenu });
}

/** Doublure dont la lecture des popularités échoue : la grille reste lisible, la modale annonce l'échec. */
class MenuSansPopularite extends MenuMemoire {
  override lirePopularites(): Promise<PopularitesCycle> {
    return Promise.reject(new ErreurApi(503, "commun.indisponible"));
  }
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

describe("PageCycle — popularité prévue (VF-17, EF-24)", () => {
  it("affiche sous chaque mets typé sa popularité prévue, et explique la règle de popularité minimale", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.ecrire") });

    // Assert
    const grille = await screen.findByRole("table", { name: "Jours 1 à 7 sur 14" });
    const diner = within(grille).getByRole("row", { name: /^Dîner/ });
    expect(await within(diner).findByText(/^61,8\s%$/)).toBeInTheDocument();
    expect(diner).toHaveTextContent(/Sauté de protéinesPopularité prévue : 61,8\s%Pouding aux biscuitsPopularité prévue : 38,2\s%Soupe/);
    expect(within(grille).getByRole("row", { name: /^Souper/ })).not.toHaveTextContent("Popularité prévue");
    const controles = await screen.findByRole("region", { name: "Contrôles du cycle" });
    expect(controles).toHaveTextContent("Popularité minimaleAvertissement");
    expect(controles).toHaveTextContent("Repas visés sans popularité estimée : 1");
    expect(controles).toHaveTextContent(/Popularité prévue : 38,2\s%/);
    expect(controles).toHaveTextContent("Services observés : 24");
    expect(await violations(container)).toEqual([]);
  });

  it("explique dans la modale du repas les parts prévues, le repli et les facteurs", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.ecrire") });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Composer : Dîner, jour 1" }));

    // Assert
    const section = await within(modale()).findByRole("region", { name: "Popularité prévue" });
    expect(await within(section).findByText(/^Sauté de protéines : 61,8\s%$/)).toBeInTheDocument();
    expect(section).toHaveTextContent(/Prochain service : 4 janvier 2027\./);
    expect(section).toHaveTextContent(/la stratégie en a relâché/);
    expect(within(section).getByRole("list", { name: "Facteurs de la popularité" })).toHaveTextContent(
      "Autres choix offerts au même repas : Casserole et VégétarienContingents non retenus faute d'observations : Équipe AServices observés retenus : 24");
    expect(section).not.toHaveTextContent("Soupe :");
    expect(await violations(container)).toEqual([]);
  });

  it("dit d'un repas non estimé qu'il manque d'observations, et d'un repas sans mets typé qu'il n'a pas de popularité", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.ecrire") });
    await utilisateur.click(await screen.findByRole("button", { name: "Composer : Souper, jour 1" }));
    expect(await within(modale()).findByText(/Trop peu d'observations pour estimer/)).toBeInTheDocument();
    await utilisateur.click(within(modale()).getByRole("button", { name: "Fermer" }));

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Composer : Dîner, jour 2" }));

    // Assert
    expect(await within(modale()).findByText(/Aucune popularité prévue/)).toBeInTheDocument();
  });

  it("garde la grille lisible quand la popularité ne se lit pas, et l'annonce dans la modale", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: new MenuSansPopularite([HIVER], { references: REFERENCES, controles: CONTROLES }),
      configuration: avec("menu.ecrire") });
    const grille = await screen.findByRole("table", { name: "Jours 1 à 7 sur 14" });

    // Act
    await utilisateur.click(within(grille).getByRole("button", { name: "Composer : Dîner, jour 1" }));

    // Assert
    expect(within(grille).getByRole("row", { name: /^Dîner/ })).not.toHaveTextContent("Popularité prévue");
    expect(await within(modale()).findByRole("alert")).toBeInTheDocument();
  });

  it("parle anglais en en-CA", async () => {
    // Act
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.ecrire"), langue: "en-CA" });

    // Assert
    const grille = await screen.findByRole("table");
    expect(await within(grille).findByText(/^61\.8%$/)).toBeInTheDocument();
    expect(await screen.findByRole("region", { name: "Cycle checks" })).toHaveTextContent("Minimum popularity");
  });
});
