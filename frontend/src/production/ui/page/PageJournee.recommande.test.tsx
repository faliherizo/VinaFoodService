import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { ProductionMemoire, type DonneesProduction } from "../../../test/ProductionMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { JourneeProduction, ReferencesProduction, Site } from "../../domaine/modele/Production";
import type { RecommandationRepas } from "../../domaine/modele/Recommandation";

const JOUR = "2026-12-03";
const CAMP: Site = { id: "s-camp", code: "CAMP-NORD", nom: "Camp Nord", estActif: true };
const CHEMIN = `/site/journee?siteId=s-camp&jour=${JOUR}&repas=r-souper`;
const REFERENCES: ReferencesProduction = {
  typesRepas: [{ id: "r-souper", code: "SOUPER", libelles: { "fr-CA": "souper", "en-CA": "supper" }, estEnVigueur: true }],
  categoriesPerte: [], causesPerte: [], unites: [], lieux: [], cataloguesManquants: [],
};
const JOURNEE: JourneeProduction = { siteId: "s-camp", jour: JOUR, seuilEcartPourcentage: 10, productions: [
  { id: "p1", typeRepasId: "r-souper", recetteId: "chili", nomMets: "Chili végé", planifiee: 30, produite: null, servie: null,
    ecartPourcentage: null, motifEcart: null, etat: "PREVU", saisiePar: "chef", saisieLe: "2026-12-03T10:00:00Z" }] };
const RECOMMANDATION: RecommandationRepas = { menuPublie: true, presences: { prevision: 148, minimum: 130, maximum: 165, repli: false },
  mets: [
    { recetteId: "pate", nom: "Pâté chinois", auMenu: true, quantite: { portions: 43, minimum: 30, maximum: 58,
      strategie: "consommation-observee", repli: false, facteurs: [
        { source: "FREQUENTATION", retenu: true, valeur: 148, effet: 148, observations: 0 },
        { source: "POPULARITE", retenu: true, valeur: 30, effet: -104, observations: 12 },
        { source: "CONSOMMATION", retenu: true, valeur: 1.1, effet: 5, observations: 10 },
        { source: "SURPLUS", retenu: false, valeur: 6, effet: 0, observations: 0 }] } },
    { recetteId: "chili", nom: "Chili végé", auMenu: false, quantite: { portions: 1, minimum: 1, maximum: 1, strategie: "parts-prevues",
      repli: true, facteurs: [{ source: "SURPLUS", retenu: true, valeur: 0, effet: 0, observations: 0 }] } },
    { recetteId: "retire", nom: null, auMenu: true, quantite: null },
    { recetteId: "sans-nom", nom: null, auMenu: true, quantite: { portions: 4, minimum: 4, maximum: 4, strategie: "parts-prevues",
      repli: false, facteurs: [] } },
  ] };
const DONNEES: DonneesProduction = { sites: [CAMP], references: REFERENCES, journee: JOURNEE, recommandation: () => RECOMMANDATION };

function configuration(permissions: readonly string[]): ConfigurationMemoire {
  const memoire = new ConfigurationMemoire();
  memoire.permissions = [...TOUTES_PERMISSIONS, "production.lire", ...permissions];
  return memoire;
}

function rendre(donnees: DonneesProduction = DONNEES, permissions: readonly string[] = ["production.enregistrer"], langue?: string) {
  const production = new ProductionMemoire(donnees);
  const rendu = rendreRoute(CHEMIN, { production, configuration: configuration(permissions), ...(langue === undefined ? {} : { langue }) });
  return { ...rendu, production };
}

async function presencesAffichees(): Promise<void> {
  await screen.findByRole("heading", { name: "Présences prévues — souper : 148" });
}

describe("PageJournee — quantités recommandées (VF-18)", () => {
  it("affiche les présences prévues et le recommandé de chaque mets planifié", async () => {
    // Act
    const { container, production } = rendre();

    // Assert
    await presencesAffichees();
    expect(screen.getByText("Entre 130 et 165 personnes.")).toBeInTheDocument();
    const tableau = screen.getByRole("table", { name: /Quantités en portions/ });
    await waitFor(() => expect(within(tableau).getAllByRole("row")[1]).toHaveTextContent("Chili végé1 portionPourquoi ce chiffre ?"));
    expect(within(tableau).getByRole("columnheader", { name: "Recommandé" })).toBeInTheDocument();
    expect(production.demandesRecommandation.at(-1)).toEqual({ siteId: "s-camp", jour: JOUR, typeRepasId: "r-souper",
      recettes: ["chili"] });
    expect(await violations(container)).toEqual([]);
  });

  it("explique le recommandé par ses facteurs et rend le focus au bouton d'origine", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre();
    await presencesAffichees();
    await utilisateur.click(screen.getByRole("button", { name: "Pré-remplir avec le recommandé" }));
    const bouton = await screen.findByRole("button", { name: "Pourquoi ce chiffre ? Pâté chinois" });

    // Act
    await utilisateur.click(bouton);

    // Assert
    const dialogue = screen.getByRole("dialog");
    expect(within(dialogue).getByText("Pâté chinois : 43 portions recommandées, entre 30 et 58.")).toBeInTheDocument();
    expect(within(dialogue).getByText("Stratégie appliquée : Consommation observée.")).toBeInTheDocument();
    const [, presences, popularite, consommation, surplus] = within(dialogue).getAllByRole("row");
    expect(presences).toHaveTextContent("Présences prévues148+1480 service observé");
    expect(popularite).toHaveTextContent(/Popularité du mets30\s%−10412 services observés/);
    expect(consommation).toHaveTextContent("Portions servies par convive1,10+510 services observés");
    expect(surplus).toHaveTextContent("Surplus utilisables6Non retenu");
    expect(await violations(container)).toEqual([]);
    await utilisateur.click(within(dialogue).getByRole("button", { name: "Fermer" }));
    await waitFor(() => expect(bouton).toHaveFocus());
  });

  it("dit le repli d'une quantité et un effet nul", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await presencesAffichees();

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Pourquoi ce chiffre ? Chili végé" }));

    // Assert
    expect(within(screen.getByRole("dialog")).getByRole("note")).toHaveTextContent("Historique insuffisant");
    expect(within(screen.getByRole("dialog")).getAllByRole("row")[1]).toHaveTextContent("Surplus utilisables00");
  });

  it("pré-remplit avec le recommandé : ajoute les mets du menu connus, sans écraser une planification saisie", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre();
    await presencesAffichees();

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Pré-remplir avec le recommandé" }));

    // Assert
    expect(screen.getByRole("textbox", { name: "Planifiée, Pâté chinois, en portions" })).toHaveValue("43");
    expect(screen.getByRole("textbox", { name: "Planifiée, Chili végé, en portions" })).toHaveValue("30");
    expect(screen.queryByRole("textbox", { name: /Planifiée, ,/ })).not.toBeInTheDocument();
    await waitFor(() => expect(screen.queryByRole("button", { name: "Pré-remplir avec le recommandé" })).not.toBeInTheDocument());
    expect(await violations(container)).toEqual([]);
  });

  it("remplit une planification vide d'un mets déjà présent", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await presencesAffichees();
    await utilisateur.clear(await screen.findByRole("textbox", { name: "Planifiée, Chili végé, en portions" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Pré-remplir avec le recommandé" }));

    // Assert
    expect(screen.getByRole("textbox", { name: "Planifiée, Chili végé, en portions" })).toHaveValue("1");
  });

  it("dit qu'aucune présence n'est prévue ni aucun menu approuvé, sans rien proposer de pré-remplir", async () => {
    // Act
    rendre({ ...DONNEES, recommandation: () => ({ menuPublie: false, presences: null, mets: [] }) });

    // Assert
    expect(await screen.findByRole("heading", { name: "Présences prévues — souper : aucune prévision" })).toBeInTheDocument();
    expect(screen.getByText(/Aucun menu approuvé pour ce repas/)).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Pré-remplir avec le recommandé" })).not.toBeInTheDocument();
  });

  it("dit un repli des présences sur les contingents", async () => {
    // Act
    rendre({ ...DONNEES, recommandation: () => ({ ...RECOMMANDATION, presences: { prevision: 10, minimum: 10, maximum: 10,
      repli: true } }) });

    // Assert
    expect(await screen.findByText("Entre 10 et 10 personnes. Historique insuffisant : prévision égale aux contingents."))
      .toBeInTheDocument();
  });

  it("annonce l'échec de la recommandation sans empêcher la saisie", async () => {
    // Act
    rendre({ ...DONNEES, pannes: { recommandation: new ErreurApi(503, "commun.indisponible") } });

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
    expect(screen.getByRole("textbox", { name: "Planifiée, Chili végé, en portions" })).toHaveValue("30");
    expect(screen.queryByRole("columnheader", { name: "Recommandé" })).not.toBeInTheDocument();
  });

  it("ne lit aucune recommandation sans la permission de lire les prévisions", async () => {
    // Arrange
    const production = new ProductionMemoire(DONNEES);
    const memoire = configuration(["production.enregistrer"]);
    memoire.permissions = memoire.permissions.filter((permission) => permission !== "prevision.lire");

    // Act
    rendreRoute(CHEMIN, { production, configuration: memoire });

    // Assert
    expect(await screen.findByRole("table", { name: /Quantités en portions/ })).toBeInTheDocument();
    expect(screen.queryByRole("columnheader", { name: "Recommandé" })).not.toBeInTheDocument();
    expect(screen.queryByRole("heading", { name: /Présences prévues/ })).not.toBeInTheDocument();
    expect(production.demandesRecommandation).toEqual([]);
  });

  it("montre le recommandé en lecture seule, sans pré-remplissage", async () => {
    // Act
    rendre(DONNEES, []);

    // Assert
    await presencesAffichees();
    expect(await screen.findByRole("button", { name: "Pourquoi ce chiffre ? Chili végé" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Pré-remplir avec le recommandé" })).not.toBeInTheDocument();
  });

  it("s'affiche en anglais", async () => {
    // Act
    rendre(DONNEES, ["production.enregistrer"], "en-CA");

    // Assert
    expect(await screen.findByRole("heading", { name: "Expected attendance — supper: 148" })).toBeInTheDocument();
    expect(await screen.findByRole("button", { name: "Why this number? Chili végé" })).toBeInTheDocument();
  });
});
