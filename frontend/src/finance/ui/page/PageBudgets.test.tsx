import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { BudgetsMemoire, type DonneesBudgets } from "../../../test/BudgetsMemoire";
import {
  BUDGET_BROUILLON, COMPTE, CONSOMMATION, CONSOMMATION_SANS_BUDGET, contenuBudgets, ECRITURE, permissionsBudgets, PREVISIONNEL, REFERENCES_BUDGETS,
  SITE_CAMP, SITE_DEUX_PRESTATAIRES,
} from "../../../test/donneesBudgets";
import { rendreRoute } from "../../../test/rendu";
import type { ImputationEnReprise } from "../../domaine/modele/Budgets";

const TOUT = ["finance.budget.lire", "finance.budget.saisir", "finance.budget.approuver", "finance.previsionnel.saisir", "finance.parametrer"];
const CHEMIN = "/finances/budgets";
const PANNE = new ErreurApi(503, "commun.service-indisponible");

type Utilisateur = ReturnType<typeof userEvent.setup>;

const ABANDONNEE: ImputationEnReprise = { id: "imp-1", genre: "ECRITURES", source: "DEMANDE", faitId: "d1", reference: "CR-2026-0001",
  etat: "ABANDONNEE", essais: 6, prochainEssai: null, dernierCode: "DataAccessResourceFailureException", consigneeLe: "2026-12-14T15:00:00Z",
  repriseLe: null };
const EN_ATTENTE: ImputationEnReprise = { ...ABANDONNEE, id: "imp-2", genre: "ACHAT", source: "RECEPTION", faitId: "r1", reference: null,
  etat: "EN_ATTENTE", essais: 2, prochainEssai: "2026-12-14T15:04:00Z" };

function rendre(donnees: DonneesBudgets = contenuBudgets(), permissions: readonly string[] = TOUT, chemin = CHEMIN) {
  const budgets = new BudgetsMemoire(donnees);
  return { budgets, ...rendreRoute(chemin, { budgets, configuration: permissionsBudgets(...permissions) }) };
}

async function onglet(utilisateur: Utilisateur, nom: string): Promise<HTMLElement> {
  await utilisateur.click(await screen.findByRole("tab", { name: nom }));
  return screen.findByRole("tabpanel", { name: nom });
}

describe("PageBudgets — information financière (EF-51, EF-53)", () => {
  it("présente l'exercice, ses indicateurs, le prévisionnel et chaque site avec son écart écrit", async () => {
    // Act
    const { container, budgets } = rendre();

    // Assert
    const tableau = await screen.findByRole("table", { name: "Information par site" });
    expect(screen.getByRole("heading", { level: 1, name: "Budgets et information financière" })).toBeInTheDocument();
    expect(screen.getByText("Exercice 2026 · données comptables reçues le 2 décembre 2026")).toBeInTheDocument();
    const indicateurs = screen.getByRole("list", { name: "Indicateurs de l'exercice" });
    expect(indicateurs).toHaveTextContent("Budget annuel120 000,00 $");
    expect(indicateurs).toHaveTextContent("de l'année");
    expect(indicateurs).toHaveTextContent("Engagements6 400,00 $");
    expect(indicateurs).toHaveTextContent("Débours : 500,00 $");
    const chantier = within(tableau).getByRole("row", { name: /^Chantier Nord/ });
    expect(chantier).toHaveTextContent(/\+4,3\s%\s·\sAvertissement/);
    expect(tableau).toHaveTextContent(/−2,1\s%\s·\sConforme/);
    expect(tableau).toHaveTextContent(/0\s%\s·\sConforme/);
    expect(tableau).toHaveTextContent("Sans budget");
    expect(tableau).toHaveTextContent("Aucun prestataire");
    expect(screen.getByText("Prévisionnel hebdomadaire et réel — tous les sites")).toBeInTheDocument();
    expect(screen.getByText("Prévisionnel (barre pleine)")).toBeInTheDocument();
    expect(screen.getByText("S44")).toBeInTheDocument();
    expect(budgets.consommations[0]).toEqual({ exercice: 2026, siteId: "", prestataireId: "", frequence: "HEBDOMADAIRE" });
    expect(budgets.previsionnels[0]).toEqual({ semaine: "2026-W49", siteId: "" });
    expect(await violations(container)).toEqual([]);
  });

  it("garde les filtres dans l'adresse et masque le prestataire d'une portée limitée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { budgets, routeur } = rendre();
    await screen.findByRole("table", { name: "Information par site" });
    await utilisateur.selectOptions(screen.getByLabelText("Site"), "Camp Lac-Vert");
    await utilisateur.selectOptions(screen.getByLabelText("Prestataire"), "Cuisine Boréale");
    await utilisateur.selectOptions(screen.getByLabelText("Exercice"), "2025");

    // Act
    await utilisateur.selectOptions(screen.getByLabelText("Fréquence"), "Mensuelle");

    // Assert
    expect(routeur.state.location.search).toBe("?exercice=2025&frequence=MENSUELLE&site=camp&prestataire=boreale");
    expect(budgets.consommations.at(-1)).toEqual({ exercice: 2025, siteId: "camp", prestataireId: "boreale", frequence: "MENSUELLE" });
    expect(budgets.previsionnels.at(-1)).toEqual({ semaine: "2026-W49", siteId: "camp" });
    expect(await screen.findByText("Prévisionnel hebdomadaire et réel")).toBeInTheDocument();
  });

  it("tire la fraîcheur du connecteur financier et signale l'échange suivant échoué", async () => {
    // Arrange
    const references = { ...REFERENCES_BUDGETS, donneesComptables: { connecteurActif: true, dernierChargement: "2026-11-25T05:00:00Z",
      dernierEchec: "2026-11-26T05:00:00Z", enRetard: true } };

    // Act
    const { container } = rendre({ ...contenuBudgets(), references });

    // Assert
    expect(await screen.findByText("Exercice 2026 · données comptables reçues le 25 novembre 2026")).toBeInTheDocument();
    expect(screen.getByRole("note")).toHaveTextContent(
      "Attention : données comptables du 25 novembre 2026 ; l'échange suivant a échoué le 26 novembre 2026.");
    expect(await violations(container)).toEqual([]);
  });

  it("signale un échec sans aucune donnée comptable chargée", async () => {
    // Arrange
    const references = { ...REFERENCES_BUDGETS, derniereEcriture: null, donneesComptables: { connecteurActif: true, dernierChargement: null,
      dernierEchec: "2026-11-26T05:00:00Z", enRetard: true } };

    // Act
    rendre({ ...contenuBudgets(), references });

    // Assert
    expect(await screen.findByText("Attention : aucune donnée comptable chargée ; le dernier échange a échoué le 26 novembre 2026."))
      .toBeInTheDocument();
  });

  it("ne propose pas le filtre Prestataire à un prestataire limité à ses sites", async () => {
    // Act
    rendre({ ...contenuBudgets(), references: { ...REFERENCES_BUDGETS, porteeLimitee: true, derniereEcriture: null } }, ["finance.budget.lire"],
      `${CHEMIN}?prestataire=boreale&exercice=abc`);

    // Assert
    expect(await screen.findByText("Exercice 2026 · aucune donnée comptable reçue")).toBeInTheDocument();
    expect(screen.queryByLabelText("Prestataire")).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Saisir le budget" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Seuils d'alerte" })).not.toBeInTheDocument();
  });

  it("invite à saisir le budget d'un exercice qui n'en a aucun", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ ...contenuBudgets(), consommation: CONSOMMATION_SANS_BUDGET }, TOUT, `${CHEMIN}?exercice=2027`);
    const section = await screen.findByRole("region", { name: "Budget de l'exercice" });
    expect(section).toHaveTextContent("Aucun budget saisi pour 2027.");

    // Act
    await utilisateur.click(within(section).getByRole("button", { name: "Saisir le budget" }));

    // Assert
    const modale = await screen.findByRole("dialog", { name: "Saisir un budget" });
    expect(within(modale).getByLabelText("Exercice")).toHaveValue("2027");
  });

  it("annonce des références en panne", async () => {
    // Act
    rendre({ panneReferences: PANNE });

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
    expect(screen.queryByRole("list", { name: "Indicateurs de l'exercice" })).not.toBeInTheDocument();
  });

  it("annonce une consommation et un prévisionnel en panne, sans exporter", async () => {
    // Act
    rendre({ references: REFERENCES_BUDGETS, panneConsommation: PANNE, pannePrevisionnel: PANNE });

    // Assert
    expect(await screen.findAllByRole("alert")).toHaveLength(2);
    expect(screen.getByRole("button", { name: "Exporter" })).toBeDisabled();
  });

  it("dit qu'aucun site ni aucune période ne sont dans la portée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ references: REFERENCES_BUDGETS, consommation: { ...CONSOMMATION_SANS_BUDGET, sites: [] } }, ["finance.budget.lire"]);
    expect(await screen.findByText("Aucun site dans votre portée.")).toBeInTheDocument();

    // Act
    const periodes = await onglet(utilisateur, "Par période");

    // Assert
    expect(periodes).toHaveTextContent("Aucune période pour cet exercice.");
  });
});

describe("PageBudgets — prévisionnel et export (EF-52)", () => {
  it("affiche le prévisionnel en tableau avec sa source et ses facteurs, puis revient au graphique", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    const bouton = await screen.findByRole("button", { name: "Afficher en tableau" });

    // Act
    await utilisateur.click(bouton);

    // Assert
    const tableau = screen.getByRole("table", { name: "Prévisionnel hebdomadaire et réel" });
    expect(within(tableau).getByRole("row", { name: /^2026-W49/ })).toHaveTextContent(/Saisi \(calculé : 65\s000,00\s\$\)/);
    expect(tableau).toHaveTextContent("1260 présences prévues");
    expect(bouton).toHaveAttribute("aria-pressed", "true");
    await utilisateur.click(bouton);
    expect(screen.queryByRole("table", { name: "Prévisionnel hebdomadaire et réel" })).not.toBeInTheDocument();
  });

  it("montre le tableau d'office sur un téléphone", async () => {
    // Arrange
    vi.stubGlobal("matchMedia", (requete: string) => ({ matches: true, media: requete }));

    // Act
    rendre();

    // Assert
    expect(await screen.findByRole("table", { name: "Prévisionnel hebdomadaire et réel" })).toBeInTheDocument();
    vi.unstubAllGlobals();
  });

  it("laisse le prestataire modifier le prévisionnel d'une semaine de son site", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { budgets } = rendre({ ...contenuBudgets(), previsionnel: { ...PREVISIONNEL, estModifiable: true } }, TOUT, `${CHEMIN}?site=camp`);
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier le prévisionnel" }));
    const modale = await screen.findByRole("dialog", { name: "Prévisionnel hebdomadaire — Camp Lac-Vert" });
    await utilisateur.selectOptions(within(modale).getByLabelText("Semaine"), "2026-W45");
    expect(modale).toHaveTextContent(/Prévisionnel calculé : 66\s000,00\s\$/);
    const montant = within(modale).getByLabelText("Prévisionnel de la semaine");
    await utilisateur.clear(montant);
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le prévisionnel" }));
    expect(await within(modale).findByText("Saisissez un montant de 0 à 10 000 000 $.")).toBeInTheDocument();
    await utilisateur.type(montant, "70000");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le prévisionnel" }));

    // Assert
    expect(await screen.findByText("Prévisionnel de la semaine 2026-W45 enregistré pour Camp Lac-Vert.")).toBeInTheDocument();
    expect(budgets.saisiesPrevisionnel).toEqual([{ siteId: "camp", semaine: "2026-W45", montant: "70000" }]);
  });

  it("ne propose pas de modifier le prévisionnel sans la permission", async () => {
    // Act
    rendre({ ...contenuBudgets(), previsionnel: { ...PREVISIONNEL, estModifiable: true } }, ["finance.budget.lire"], `${CHEMIN}?site=camp`);

    // Assert
    expect(await screen.findByRole("button", { name: "Afficher en tableau" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Modifier le prévisionnel" })).not.toBeInTheDocument();
  });

  it.each([[["MENSUELLE", "ANNUELLE"] as const, "MENSUELLE"], [[] as const, "MENSUELLE"]])(
    "retient la première fréquence du tenant %j, à défaut la mensuelle", async (frequences, attendue) => {
      // Arrange
      const donnees = { ...contenuBudgets(), references: { ...REFERENCES_BUDGETS, frequences } };

      // Act
      const { budgets } = rendre(donnees);

      // Assert
      await screen.findByRole("table", { name: "Information par site" });
      expect(budgets.consommations[0]?.frequence).toBe(attendue);
    });

  it("revient à tous les sites en retirant le site de l'adresse", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendre(contenuBudgets(), TOUT, `${CHEMIN}?exercice=2026&frequence=MENSUELLE&site=camp`);
    await screen.findByRole("table", { name: "Information par site" });

    // Act
    await utilisateur.selectOptions(screen.getByLabelText("Site"), "Tous mes sites");

    // Assert
    expect(routeur.state.location.search).toBe("?exercice=2026&frequence=MENSUELLE");
  });

  it("ouvre la saisie du prévisionnel d'un site sans semaine connue, sans valeur proposée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ ...contenuBudgets(), previsionnel: { ...PREVISIONNEL, estModifiable: true, semaines: [] } }, TOUT, `${CHEMIN}?site=camp`);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier le prévisionnel" }));

    // Assert
    const modale = await screen.findByRole("dialog", { name: "Prévisionnel hebdomadaire — Camp Lac-Vert" });
    expect(within(modale).getByLabelText("Prévisionnel de la semaine")).toHaveValue("");
    expect(modale).not.toHaveTextContent("Prévisionnel calculé");
  });

  it("exporte le tableau par site en CSV, en-têtes traduits", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const cliques: string[] = [];
    vi.spyOn(HTMLAnchorElement.prototype, "click").mockImplementation(function enregistrer(this: HTMLAnchorElement) {
      cliques.push(this.download);
    });
    rendre();
    await screen.findByRole("table", { name: "Information par site" });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Exporter" }));

    // Assert
    expect(cliques).toEqual(["budgets-2026.csv"]);
  });
});

describe("PageBudgets — budgets, approbation, débours, journal, seuils", () => {
  it("saisit un budget réparti sur douze mois et nomme le montant refusé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { budgets } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Saisir le budget" }));
    const modale = await screen.findByRole("dialog", { name: "Saisir un budget" });
    await utilisateur.selectOptions(within(modale).getByLabelText("Site"), "Camp Lac-Vert");
    expect(within(modale).getByLabelText("Prestataire")).toHaveValue("saveurs");
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le brouillon" }));
    expect(await within(modale).findByText("Saisissez un montant de 0 à 100 000 000 $, au cent.")).toBeInTheDocument();
    expect(within(modale).getByLabelText("janvier")).toHaveAttribute("aria-invalid", "true");
    expect(modale).toHaveTextContent("Total annuel : saisissez les douze montants.");
    await utilisateur.type(within(modale).getByLabelText("Montant annuel à répartir"), "120000,05");
    await utilisateur.click(within(modale).getByRole("button", { name: "Répartir sur 12 mois" }));
    expect(within(modale).getByLabelText("décembre")).toHaveValue("10000.05");
    expect(modale).toHaveTextContent(/Total annuel : 120\s000,05\s\$/);
    await utilisateur.clear(within(modale).getByLabelText("mars"));
    await utilisateur.type(within(modale).getByLabelText("mars"), "9000");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le brouillon" }));

    // Assert
    expect(await screen.findByText("Budget 2026 enregistré en brouillon.")).toBeInTheDocument();
    expect(budgets.creations.at(-1)).toMatchObject({ siteId: "camp", prestataireId: "saveurs", exercice: "2026" });
    expect(budgets.creations.at(-1)?.montants[2]).toBe("9000");
  });

  it("vide le prestataire d'un site qui n'en a pas et refuse un site manquant", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Saisir le budget" }));
    const modale = await screen.findByRole("dialog", { name: "Saisir un budget" });
    await utilisateur.selectOptions(within(modale).getByLabelText("Site"), "Résidence Pointe-Boréale");
    expect(within(modale).getByLabelText("Prestataire")).toHaveValue("");
    await utilisateur.selectOptions(within(modale).getByLabelText("Prestataire"), "Cuisine Boréale");
    await utilisateur.selectOptions(within(modale).getByLabelText("Site"), "Choisissez un site");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le brouillon" }));

    // Assert
    expect(await within(modale).findByText("Site introuvable ou hors de votre portée")).toBeInTheDocument();
    expect(within(modale).getByLabelText("Site")).toHaveAttribute("aria-invalid", "true");
  });

  it("nomme l'exercice refusé d'un nouveau budget", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Saisir le budget" }));
    const modale = await screen.findByRole("dialog", { name: "Saisir un budget" });
    await utilisateur.selectOptions(within(modale).getByLabelText("Site"), "Camp Lac-Vert");
    await utilisateur.type(within(modale).getByLabelText("Montant annuel à répartir"), "1200");
    await utilisateur.click(within(modale).getByRole("button", { name: "Répartir sur 12 mois" }));
    await utilisateur.clear(within(modale).getByLabelText("Exercice"));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le brouillon" }));

    // Assert
    const exercice = within(modale).getByLabelText("Exercice");
    await vi.waitFor(() => expect(exercice).toHaveAttribute("aria-invalid", "true"));
    expect(exercice).toHaveAccessibleDescription(/.+/);
  });

  it("saisit un budget sur la période de service du prestataire et nomme la période refusée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { budgets, container } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Saisir le budget" }));
    const modale = await screen.findByRole("dialog", { name: "Saisir un budget" });
    await utilisateur.selectOptions(within(modale).getByLabelText("Site"), "Camp Lac-Vert");
    await utilisateur.type(within(modale).getByLabelText("Montant annuel à répartir"), "1200");
    await utilisateur.click(within(modale).getByRole("button", { name: "Répartir sur 12 mois" }));
    const du = within(modale).getByLabelText("Période de service : du");
    await utilisateur.type(du, "2026-07-01");
    await utilisateur.type(within(modale).getByLabelText("au"), "2026-06-01");
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le brouillon" }));
    expect(await within(modale).findByText("La période doit tenir dans l'exercice, et sa fin suivre son début.")).toBeInTheDocument();
    expect(du).toHaveAttribute("aria-invalid", "true");
    expect(du).toHaveAccessibleDescription(/période d'affectation du prestataire.+La période doit tenir/);
    expect(await violations(container)).toEqual([]);
    await utilisateur.clear(within(modale).getByLabelText("au"));
    await utilisateur.type(within(modale).getByLabelText("au"), "2026-12-31");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le brouillon" }));

    // Assert
    expect(await screen.findByText("Budget 2026 enregistré en brouillon.")).toBeInTheDocument();
    expect(budgets.creations.at(-1)).toMatchObject({ siteId: "camp", prestataireId: "saveurs", du: "2026-07-01", au: "2026-12-31" });
  });

  it("présente la part de chaque prestataire d'un site partagé et ses écritures non attribuées", async () => {
    // Arrange
    const donnees = { ...contenuBudgets(), consommation: { ...CONSOMMATION, sites: [SITE_DEUX_PRESTATAIRES, ...CONSOMMATION.sites] } };

    // Act
    const { container } = rendre(donnees);

    // Assert
    const parts = await screen.findByRole("table", { name: "Consommation par prestataire des sites partagés" });
    const rangees = within(parts).getAllByRole("row").slice(1);
    expect(rangees).toHaveLength(4);
    expect(rangees[0]).toHaveTextContent(/Relais Rivière-NoireSaveurs du Norddu 1 janvier 2026 au 30 juin 2026/);
    expect(rangees[1]).toHaveTextContent(/Cuisine Boréaledu 1 juillet 2026 au 31 décembre 2026/);
    expect(rangees[2]).toHaveTextContent(/Non attribuéHors de toute période de service0,00\s\$1\s250,00\s\$/);
    expect(rangees[3]).toHaveTextContent(/Résidence Pointe-BoréaleNon attribué/);
    expect(await violations(container)).toEqual([]);
  });

  it("n'ajoute aucun tableau par prestataire quand aucun site n'est partagé", async () => {
    // Act
    rendre({ ...contenuBudgets(), consommation: { ...CONSOMMATION, sites: [SITE_CAMP] } });

    // Assert
    expect(await screen.findByRole("table", { name: "Information par site" })).toBeInTheDocument();
    expect(screen.queryByRole("table", { name: "Consommation par prestataire des sites partagés" })).not.toBeInTheDocument();
  });

  it("liste chaque budget avec la période de service de son prestataire", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ ...contenuBudgets(), budgets: [{ ...BUDGET_BROUILLON, periodeDu: "2026-07-01" }] });

    // Act
    const panneau = await onglet(utilisateur, "Budgets");

    // Assert
    expect(await within(panneau).findByRole("row", { name: /^Chantier Nord/ })).toHaveTextContent("du 1 juillet 2026 au 31 décembre 2026");
  });

  it("liste un budget jamais approuvé par sa seule révision", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ ...contenuBudgets(), budgets: [{ ...BUDGET_BROUILLON, revision: 1, revisionApprouvee: null }] });

    // Act
    const panneau = await onglet(utilisateur, "Budgets");

    // Assert
    expect(await within(panneau).findByRole("row", { name: /^Chantier Nord/ })).toHaveTextContent("Révision 1");
    expect(within(panneau).getByRole("row", { name: /^Chantier Nord/ })).not.toHaveTextContent("approuvée");
  });

  it("referme une modale sans rien enregistrer", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { budgets } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Seuils d'alerte" }));
    const modale = await screen.findByRole("dialog", { name: "Seuils d'alerte des budgets" });

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog", { name: "Seuils d'alerte des budgets" })).not.toBeInTheDocument();
    expect(budgets.parametres).toEqual([]);
  });

  it("ouvre un budget en brouillon, le révise puis l'approuve sur la version lue", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { budgets } = rendre();
    const panneau = await onglet(utilisateur, "Budgets");
    expect(await within(panneau).findByRole("row", { name: /^Chantier Nord/ })).toHaveTextContent("Révision 2 (approuvée : 1)");
    await utilisateur.click(within(panneau).getByRole("button", { name: "Ouvrir le budget Chantier Nord 2026" }));
    let modale = await screen.findByRole("dialog", { name: "Budget Chantier Nord 2026" });
    expect(await within(modale).findByRole("table", { name: "Montants mensuels" })).toHaveTextContent(/10\s500,00\s\$/);
    expect(modale).toHaveTextContent("Approuvée (révision 1)");
    expect(modale).toHaveTextContent("La personne qui a saisi la révision ne peut pas l'approuver.");
    await utilisateur.click(within(modale).getByRole("button", { name: "Réviser" }));
    modale = await screen.findByRole("dialog", { name: "Réviser le budget Chantier Nord 2026" });
    expect(within(modale).getByLabelText("janvier")).toHaveValue("10500.00");
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le brouillon" }));
    expect(await screen.findByText("Nouvelle révision du budget Chantier Nord 2026 enregistrée.")).toBeInTheDocument();
    await utilisateur.click(within(panneau).getByRole("button", { name: "Ouvrir le budget Chantier Nord 2026" }));
    modale = await screen.findByRole("dialog", { name: "Budget Chantier Nord 2026" });

    // Act
    await utilisateur.click(await within(modale).findByRole("button", { name: "Approuver" }));

    // Assert
    expect(await screen.findByText("Budget Chantier Nord 2026 approuvé.")).toBeInTheDocument();
    expect(budgets.revisions).toEqual([{ id: "b2", montants: Array.from({ length: 12 }, () => "10500.00"), version: 2 }]);
    expect(budgets.approbations).toEqual([{ id: "b2", version: 2 }]);
  });

  it("annonce l'approbation refusée à l'auteur et filtre les budgets par état", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ ...contenuBudgets(), refusApprobation: new ErreurApi(409, "finance.budget.approbation-par-l-auteur") }, ["finance.budget.lire",
      "finance.budget.approuver"]);
    const panneau = await onglet(utilisateur, "Budgets");
    await utilisateur.selectOptions(within(panneau).getByLabelText("État du budget"), "Brouillon");
    expect(within(panneau).queryByRole("row", { name: /^Camp Lac-Vert/ })).not.toBeInTheDocument();
    await utilisateur.click(await within(panneau).findByRole("button", { name: "Ouvrir le budget Chantier Nord 2026" }));
    const modale = await screen.findByRole("dialog", { name: "Budget Chantier Nord 2026" });
    expect(within(modale).queryByRole("button", { name: "Réviser" })).not.toBeInTheDocument();

    // Act
    await utilisateur.click(await within(modale).findByRole("button", { name: "Approuver" }));

    // Assert
    expect(await within(modale).findByText("Vous avez saisi cette révision : une autre personne doit l'approuver.")).toBeInTheDocument();
  });

  it("présente un budget approuvé sans approbation possible, et annonce un budget introuvable", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ ...contenuBudgets(), details: [] }, TOUT);
    const panneau = await onglet(utilisateur, "Budgets");

    // Act
    await utilisateur.click(await within(panneau).findByRole("button", { name: "Ouvrir le budget Camp Lac-Vert 2026" }));

    // Assert
    const modale = await screen.findByRole("dialog", { name: "Budget Camp Lac-Vert 2026" });
    expect(await within(modale).findByRole("alert")).toHaveTextContent("Budget introuvable ou hors de votre portée.");
  });

  it("montre les révisions approuvées d'un budget approuvé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    const panneau = await onglet(utilisateur, "Budgets");

    // Act
    await utilisateur.click(await within(panneau).findByRole("button", { name: "Ouvrir le budget Camp Lac-Vert 2026" }));

    // Assert
    const modale = await screen.findByRole("dialog", { name: "Budget Camp Lac-Vert 2026" });
    expect(await within(modale).findByText(/Approuvée par directrice/)).toBeInTheDocument();
    expect(within(modale).queryByRole("button", { name: "Approuver" })).not.toBeInTheDocument();
  });

  it.each([["Budgets", "Aucun budget pour cet exercice."], ["Comptes à payer", "Aucun compte à payer."], ["Journal", "Aucune écriture."]])(
    "dit que l'onglet « %s » est vide", async (nom, message) => {
      // Arrange
      const utilisateur = userEvent.setup();
      rendre({ references: REFERENCES_BUDGETS });

      // Act
      const panneau = await onglet(utilisateur, nom);

      // Assert
      expect(await within(panneau).findByText(message)).toBeInTheDocument();
    });

  it("annonce des listes en panne", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ references: REFERENCES_BUDGETS, panneListes: PANNE });

    // Act
    const budgetsPanneau = await onglet(utilisateur, "Budgets");

    // Assert
    expect(await within(budgetsPanneau).findByRole("alert")).toBeInTheDocument();
    expect(await within(await onglet(utilisateur, "Comptes à payer")).findByRole("alert")).toBeInTheDocument();
    expect(await within(await onglet(utilisateur, "Journal")).findByRole("alert")).toBeInTheDocument();
  });

  it("saisit le débours d'une facture et nomme le montant refusé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { budgets } = rendre();
    const panneau = await onglet(utilisateur, "Comptes à payer");
    expect(within(panneau).queryByRole("button", { name: "Saisir un débours — F-2026-0002" })).not.toBeInTheDocument();
    await utilisateur.click(await within(panneau).findByRole("button", { name: "Saisir un débours — F-2026-0001" }));
    const modale = await screen.findByRole("dialog", { name: "Saisir un débours — F-2026-0001" });
    expect(modale).toHaveTextContent(/Distribution Nord · solde à payer : 176,00\s\$/);
    expect(within(modale).getByLabelText("Date du paiement")).toHaveValue("2026-12-06");
    const montant = within(modale).getByLabelText("Montant payé");
    await utilisateur.clear(montant);
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le débours" }));
    expect(await within(modale).findByText("Saisissez un montant positif, au cent.")).toBeInTheDocument();
    await utilisateur.type(montant, "100");
    await utilisateur.type(within(modale).getByLabelText("Référence du paiement"), "CHQ-2");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le débours" }));

    // Assert
    expect(await screen.findByText("Débours de la facture F-2026-0001 enregistré.")).toBeInTheDocument();
    expect(budgets.debours).toEqual([{ factureId: COMPTE.factureId, saisie: { date: "2026-12-06", montant: "100", reference: "CHQ-2" } }]);
  });

  it("annonce un débours qui dépasse le solde", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ ...contenuBudgets(), refusDebours: new ErreurApi(409, "finance.debours.depasse-le-solde") });
    const panneau = await onglet(utilisateur, "Comptes à payer");
    await utilisateur.click(await within(panneau).findByRole("button", { name: "Saisir un débours — F-2026-0001" }));
    const modale = await screen.findByRole("dialog", { name: "Saisir un débours — F-2026-0001" });

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le débours" }));

    // Assert
    expect(await within(modale).findByRole("alert")).toHaveTextContent("Le débours dépasse le solde à payer de la facture.");
  });

  it("ne propose aucun débours sans la permission de saisie", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(contenuBudgets(), ["finance.budget.lire"]);

    // Act
    const panneau = await onglet(utilisateur, "Comptes à payer");

    // Assert
    expect(await within(panneau).findByRole("row", { name: /^F-2026-0001/ })).toBeInTheDocument();
    expect(within(panneau).queryByRole("columnheader", { name: "Actions" })).not.toBeInTheDocument();
  });

  it("filtre le journal des écritures par nature", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    const panneau = await onglet(utilisateur, "Journal");
    expect(await within(panneau).findByRole("row", { name: /Compte à payer/ })).toHaveTextContent("F-2026-0001");

    // Act
    await utilisateur.selectOptions(within(panneau).getByLabelText("Nature de l'écriture"), "Débours");

    // Assert
    expect(await within(panneau).findByRole("row", { name: /CHQ-1/ })).toBeInTheDocument();
    expect(within(panneau).queryByRole("row", { name: /Compte à payer/ })).not.toBeInTheDocument();
  });

  it("distingue au journal l'imputation d'une demande de sa contrepassation à la réponse du fournisseur", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const demande = { ...ECRITURE, id: "e3", nature: "AJUSTEMENT", montant: -12, source: "DEMANDE", reference: "CR-2026-0001" } as const;
    rendre({ ...contenuBudgets(), ecritures: [demande, { ...demande, id: "e4", montant: 12, source: "REPONSE" }] });

    // Act
    const panneau = await onglet(utilisateur, "Journal");

    // Assert
    const lignes = await within(panneau).findAllByRole("row", { name: /CR-2026-0001/ });
    expect(lignes).toHaveLength(2);
    expect(lignes.map((ligne) => ligne.textContent)).toEqual(expect.arrayContaining([expect.stringContaining("Demande d’ajustement"),
      expect.stringContaining("Réponse du fournisseur")]));
    expect(await violations(panneau)).toEqual([]);
  });

  it("présente la consolidation par période", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();

    // Act
    const panneau = await onglet(utilisateur, "Par période");

    // Assert
    expect(within(panneau).getByRole("row", { name: /^2026-W48/ })).toHaveTextContent("Du 23 novembre 2026 au 29 novembre 2026");
  });

  it("remplace les seuils d'alerte sur la version lue et nomme le seuil refusé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { budgets } = rendre({ ...contenuBudgets(), refusParametres: new ErreurApi(400, "commun.validation.invalide",
      [{ champ: "seuilCritique", code: "finance.budget.seuil-invalide" }]) });
    await utilisateur.click(await screen.findByRole("button", { name: "Seuils d'alerte" }));
    const modale = await screen.findByRole("dialog", { name: "Seuils d'alerte des budgets" });
    expect(within(modale).getByLabelText("Seuil d'avertissement (%)")).toHaveValue("5");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les seuils" }));

    // Assert
    expect(await within(modale).findByText(/Saisissez un seuil de 0 à 100/)).toBeInTheDocument();
    expect(budgets.parametres).toEqual([{ saisie: { seuilAvertissement: "5", seuilCritique: "10" }, version: 1 }]);
  });

  it("annonce les seuils enregistrés", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Seuils d'alerte" }));
    const modale = await screen.findByRole("dialog", { name: "Seuils d'alerte des budgets" });

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les seuils" }));

    // Assert
    expect(await screen.findByText("Seuils d'alerte enregistrés.")).toBeInTheDocument();
  });

  it("liste les imputations en reprise, filtre par état et relance une imputation abandonnée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { budgets } = rendre({ ...contenuBudgets(), imputations: [ABANDONNEE, EN_ATTENTE] });
    const panneau = await onglet(utilisateur, "Imputations en reprise");
    const abandonnee = await within(panneau).findByRole("row", { name: /^CR-2026-0001/ });
    expect(abandonnee).toHaveTextContent("Abandonnée");
    expect(abandonnee).toHaveTextContent("Demande d’ajustement");
    expect(within(panneau).getByRole("row", { name: /^Réception/ })).toHaveTextContent("En attente");
    expect(within(panneau).getAllByRole("button", { name: /^Relancer/ })).toHaveLength(1);
    expect(await violations(panneau)).toEqual([]);

    // Act
    await utilisateur.click(within(abandonnee).getByRole("button", { name: "Relancer CR-2026-0001" }));

    // Assert
    expect(await screen.findByText("Imputation remise en attente : elle sera reprise au prochain passage.")).toBeInTheDocument();
    expect(budgets.relances).toEqual(["imp-1"]);
    await utilisateur.selectOptions(within(panneau).getByLabelText("État"), "En attente");
    await vi.waitFor(() => expect(within(panneau).queryByRole("row", { name: /^CR-2026-0001/ })).not.toBeInTheDocument());
  });

  it("annonce une relance refusée et une file vide, et réserve l'onglet au paramétrage", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ ...contenuBudgets(), imputations: [ABANDONNEE], refusRelance: new ErreurApi(409, "finance.imputation.non-relancable") });
    const panneau = await onglet(utilisateur, "Imputations en reprise");

    // Act
    await utilisateur.click(await within(panneau).findByRole("button", { name: "Relancer CR-2026-0001" }));

    // Assert
    expect(await within(panneau).findByText(/Seule une imputation abandonnée peut être relancée/u)).toBeInTheDocument();
    await utilisateur.selectOptions(within(panneau).getByLabelText("État"), "Reprise");
    expect(await within(panneau).findByText("Aucune imputation en reprise.")).toBeInTheDocument();
  });

  it("ne propose pas la file de reprise sans la permission de paramétrer", async () => {
    // Act
    rendre(contenuBudgets(), ["finance.budget.lire"]);

    // Assert
    expect(await screen.findByRole("tab", { name: "Journal" })).toBeInTheDocument();
    expect(screen.queryByRole("tab", { name: "Imputations en reprise" })).not.toBeInTheDocument();
  });

  it("montre le montant d'origine et le taux d'une facture en devise étrangère, et rien de plus pour une facture en devise de tenue", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();

    // Act
    const panneau = await onglet(utilisateur, "Comptes à payer");

    // Assert
    const convertie = await within(panneau).findByRole("row", { name: /F-2026-0002/ });
    expect(convertie).toHaveTextContent(/Origine : 184,00\s\$\sUS au taux 1,5 du 28 novembre 2026/u);
    expect(within(panneau).getByRole("row", { name: /F-2026-0001/ })).not.toHaveTextContent("Origine");
  });

  it("affiche la devise de tenue, liste les taux, filtre par devise complète et ajoute un taux", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { budgets } = rendre();
    const panneau = await onglet(utilisateur, "Devises");
    expect(await within(panneau).findByText("Devise de tenue : CAD")).toBeInTheDocument();
    expect(await within(panneau).findByRole("row", { name: /^USD/ })).toHaveTextContent("Saisie");
    expect(within(panneau).getByRole("row", { name: /^EUR/ })).toHaveTextContent("Système comptable");
    expect(await violations(panneau)).toEqual([]);
    await utilisateur.type(within(panneau).getByLabelText("Devise"), "eu");
    expect(within(panneau).getByRole("row", { name: /^USD/ })).toBeInTheDocument();
    await utilisateur.type(within(panneau).getByLabelText("Devise"), "r");
    await vi.waitFor(() => expect(within(panneau).queryByRole("row", { name: /^USD/ })).not.toBeInTheDocument());
    await utilisateur.click(within(panneau).getByRole("button", { name: "Ajouter un taux" }));
    const modale = await screen.findByRole("dialog", { name: "Ajouter un taux de change" });
    expect(await violations(modale)).toEqual([]);
    await utilisateur.type(within(modale).getByLabelText("Devise d’origine"), "usd");
    await utilisateur.type(within(modale).getByLabelText("Taux vers la devise de tenue"), "1.3725");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Ajouter le taux" }));

    // Assert
    expect(await screen.findByText("Taux de change ajouté.")).toBeInTheDocument();
    expect(budgets.ajoutsTaux).toEqual([{ devise: "usd", dateEffet: "2026-12-06", taux: "1.3725" }]);
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("nomme sous son champ le refus d'un taux sans date et la devise de tenue figée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { budgets } = rendre({ ...contenuBudgets(), devises: { deviseTenue: "CAD", seuilApprobation: 500, version: 3 },
      refusDeviseTenue: new ErreurApi(400, "commun.validation.invalide", [{ champ: "deviseTenue", code: "finance.devise.tenue-figee" }]) });
    const panneau = await onglet(utilisateur, "Devises");
    await utilisateur.click(within(panneau).getByRole("button", { name: "Ajouter un taux" }));
    const ajout = await screen.findByRole("dialog", { name: "Ajouter un taux de change" });
    await utilisateur.clear(within(ajout).getByLabelText("En vigueur à partir du"));
    await utilisateur.click(within(ajout).getByRole("button", { name: "Ajouter le taux" }));
    expect(await within(ajout).findByText("Saisissez la date à partir de laquelle le taux est en vigueur")).toBeInTheDocument();
    expect(await violations(ajout)).toEqual([]);
    await utilisateur.click(within(ajout).getByRole("button", { name: "Fermer" }));
    await utilisateur.click(await within(panneau).findByRole("button", { name: "Changer la devise de tenue" }));
    const tenue = await screen.findByRole("dialog", { name: "Devise de tenue" });
    const champ = within(tenue).getByLabelText("Code de devise");
    await utilisateur.clear(champ);
    await utilisateur.type(champ, "EUR");

    // Act
    await utilisateur.click(within(tenue).getByRole("button", { name: "Enregistrer la devise" }));

    // Assert
    expect(await within(tenue).findByText("La devise de tenue ne peut plus changer : un budget ou une écriture existe déjà")).toBeInTheDocument();
    expect(budgets.devisesTenue).toEqual([{ devise: "EUR", parametres: { deviseTenue: "CAD", seuilApprobation: 500, version: 3 } }]);
    expect(await violations(tenue)).toEqual([]);
  });

  it("enregistre une nouvelle devise de tenue tant qu'aucune pièce n'existe", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { budgets } = rendre({ ...contenuBudgets(), taux: [] });
    const panneau = await onglet(utilisateur, "Devises");
    expect(await within(panneau).findByText("Aucun taux de change.")).toBeInTheDocument();
    await utilisateur.click(await within(panneau).findByRole("button", { name: "Changer la devise de tenue" }));
    const tenue = await screen.findByRole("dialog", { name: "Devise de tenue" });
    await utilisateur.clear(within(tenue).getByLabelText("Code de devise"));
    await utilisateur.type(within(tenue).getByLabelText("Code de devise"), "EUR");

    // Act
    await utilisateur.click(within(tenue).getByRole("button", { name: "Enregistrer la devise" }));

    // Assert
    expect(await screen.findByText("Devise de tenue enregistrée.")).toBeInTheDocument();
    expect(budgets.devisesTenue.map((changement) => changement.devise)).toEqual(["EUR"]);
  });

  it("ne propose pas les devises sans la permission de paramétrer", async () => {
    // Act
    rendre(contenuBudgets(), ["finance.budget.lire"]);

    // Assert
    expect(await screen.findByRole("tab", { name: "Journal" })).toBeInTheDocument();
    expect(screen.queryByRole("tab", { name: "Devises" })).not.toBeInTheDocument();
  });

  it("annonce la devise de tenue et les taux en panne sans proposer de changer une devise non lue", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ ...contenuBudgets(), panneDevises: PANNE, panneListes: PANNE });

    // Act
    const panneau = await onglet(utilisateur, "Devises");

    // Assert
    await vi.waitFor(() => expect(within(panneau).getAllByRole("alert")).toHaveLength(2));
    expect(within(panneau).queryByRole("button", { name: "Changer la devise de tenue" })).not.toBeInTheDocument();
    expect(within(panneau).queryByRole("table")).not.toBeInTheDocument();
    expect(await violations(panneau)).toEqual([]);
  });
});
