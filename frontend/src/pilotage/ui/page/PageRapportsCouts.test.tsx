import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { LIGNE_VIDE, PilotageMemoire, REFERENCES_PILOTAGE, refusParChamp, type DonneesPilotage } from "../../../test/PilotageMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { LigneRapport } from "../../domaine/modele/Rapport";

const COMPARE = "/finances/rapports?rapport=SERVI&periodicite=MENSUELLE&periodeA=2026-10-01&periodeB=2026-11-01&axe=SITE";
const SIMPLE = "/finances/rapports?rapport=SERVI&periodicite=MENSUELLE&periodeA=2026-10-01&axe=SITE";
const CAMP: LigneRapport = { cle: "s-camp", libelle: "Camp Lac-Vert", montantA: 1382, montantB: 1410, ecart: 28, ecartPourcentage: 2.1,
  quantiteA: 100, quantiteB: 100, coutUnitaireA: 13.82, coutUnitaireB: 14.1, ecartMoyenne: -0.5, partielA: false, partielB: false,
  attribution: { prix: 31, recettes: -5, ingredients: 2 } };
const CAF: LigneRapport = { ...CAMP, cle: "s-caf", libelle: "Cafétéria Centre-Nord", montantA: 1355, montantB: 1340, ecart: -15,
  ecartPourcentage: -1.1, coutUnitaireB: 13.4, partielB: true, attribution: { prix: 12, recettes: -30, ingredients: 3 } };
const TOTAL: LigneRapport = { ...CAMP, cle: null, libelle: null, montantA: 2737, montantB: 2750, ecart: 13, ecartPourcentage: 0.5,
  coutUnitaireB: 14.6, attribution: { prix: 43, recettes: -35, ingredients: 5 } };
const CUISINE: LigneRapport = { ...CAMP, cle: "s-cuisine", libelle: "Cuisine centrale", montantB: null, ecart: null, ecartPourcentage: null,
  coutUnitaireB: null, attribution: null };
const SANS_COUT: LigneRapport = { ...LIGNE_VIDE, cle: "s-sans", libelle: "Site sans coût", montantA: 5, quantiteA: 1 };
const DONNEES: DonneesPilotage = { lignes: [CAMP, CAF, CUISINE, SANS_COUT], total: TOTAL, evolution: [
  { debut: "2026-10-01", fin: "2026-10-31", montant: 2737, quantite: 200, coutUnitaire: 13.69, partiel: false },
  { debut: "2026-11-01", fin: "2026-11-30", montant: 2750, quantite: 200, coutUnitaire: null, partiel: true }] };

function rendre(chemin: string, donnees: DonneesPilotage = DONNEES, langue?: string) {
  const pilotage = new PilotageMemoire(donnees);
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "pilotage.lire"];
  const rendu = rendreRoute(chemin, { pilotage, configuration, ...(langue === undefined ? {} : { langue }) });
  return { ...rendu, pilotage };
}

describe("PageRapportsCouts", () => {
  it("invite à produire un rapport, paramètres proposés, sans rien demander ni offrir d'export", async () => {
    // Act
    const { pilotage, container } = rendre("/finances/rapports");

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Rapports de coûts" })).toBeInTheDocument();
    expect(await screen.findByText("Choisissez les paramètres, puis produisez le rapport.")).toBeInTheDocument();
    expect(screen.getByLabelText("Consolider par")).toHaveValue("SITE");
    expect(screen.getByLabelText("Périodicité")).toHaveValue("MENSUELLE");
    expect(screen.queryByRole("button", { name: "Exporter en CSV" })).not.toBeInTheDocument();
    expect(pilotage.demandes).toEqual([]);
    expect(await violations(container)).toEqual([]);
  });

  it("produit le rapport choisi, écrit ses paramètres dans l'adresse et revient à la première page", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { pilotage, routeur } = rendre("/finances/rapports");
    const formulaire = await screen.findByRole("form", { name: "Paramètres du rapport" });
    await utilisateur.selectOptions(within(formulaire).getByLabelText("Rapport"), "PERTES");
    await utilisateur.selectOptions(within(formulaire).getByLabelText("Consolider par"), "MENU");
    await utilisateur.selectOptions(within(formulaire).getByLabelText("Site"), "s-camp");
    await utilisateur.clear(within(formulaire).getByLabelText("Période B"));

    // Act
    await utilisateur.click(within(formulaire).getByRole("button", { name: "Produire le rapport" }));

    // Assert
    await waitFor(() => expect(pilotage.demandes).toHaveLength(1));
    expect(pilotage.demandes[0]?.parametres).toMatchObject({ rapport: "PERTES", axe: "MENU", siteId: "s-camp", periodeB: "" });
    expect(routeur.state.location.search).toContain("rapport=PERTES");
    expect(routeur.state.location.search).not.toContain("page=");
  });

  it("refuse sans la demander une période A vide, nommée sous son champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { pilotage } = rendre("/finances/rapports");
    const formulaire = await screen.findByRole("form", { name: "Paramètres du rapport" });
    await utilisateur.clear(within(formulaire).getByLabelText("Période A (obligatoire)"));

    // Act
    await utilisateur.click(within(formulaire).getByRole("button", { name: "Produire le rapport" }));

    // Assert
    expect(within(formulaire).getByLabelText("Période A (obligatoire)")).toHaveAttribute("aria-invalid", "true");
    expect(within(formulaire).getByText("Ce champ est requis.")).toBeInTheDocument();
    expect(pilotage.demandes).toEqual([]);
  });

  it("compare deux périodes : graphique doublé de valeurs, attribution des variations, total en pied, facteurs publiés", async () => {
    // Act
    const { container } = rendre(COMPARE);

    // Assert
    expect(await screen.findByRole("heading", { level: 2, name: "Coût des portions servies, novembre 2026" })).toBeInTheDocument();
    const graphique = screen.getByRole("figure", { name: /Coût par portion servie, novembre 2026/ });
    expect(graphique).toHaveTextContent("moyenne de l'ensemble du rapport : 14,60 $");
    expect(within(graphique).getAllByRole("listitem")[0]).toHaveTextContent("Camp Lac-Vert14,10 $");
    expect(within(graphique).getAllByRole("listitem")[1]).toHaveTextContent("Cafétéria Centre-Nord≥ au moins 13,40 $");
    const tableau = screen.getByRole("table", { name: "Attribution des variations (octobre 2026 → novembre 2026)" });
    const entetes = within(tableau).getAllByRole("columnheader").map((entete) => entete.textContent);
    expect(entetes).toEqual(["Site", "octobre 2026", "novembre 2026", "Écart", "Dû aux prix", "Dû aux recettes", "Dû aux ingrédients"]);
    const camp = within(tableau).getByRole("row", { name: /Camp Lac-Vert/ });
    expect(camp).toHaveTextContent("plus 28,00 $");
    expect(camp).toHaveTextContent("moins 5,00 $");
    expect(within(tableau).getByRole("row", { name: /Cafétéria/ })).toHaveTextContent("moins 15,00 $");
    const total = within(tableau).getAllByRole("rowgroup")[2];
    expect(total).toHaveTextContent(/Total.*plus 13,00 \$.*plus 43,00 \$/);
    expect(screen.getByText(/Jours de référence des prix et des versions : 31 octobre 2026 \(période A\) et 30 novembre 2026/))
      .toBeInTheDocument();
    expect(within(tableau).getByRole("row", { name: /Cuisine centrale/ })).toHaveTextContent("non disponible");
    expect(screen.getByText(/Attribution séquentielle/)).toBeInTheDocument();
    expect(screen.getByText("1 mets sans coût : les montants marqués « ≥ » sont des minimums.")).toBeInTheDocument();
    expect(await screen.findByRole("table", { name: "Coût des portions servies, 2 dernières périodes" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("présente une seule période : montant, portions, coût par portion, écart à la moyenne", async () => {
    // Act
    rendre(SIMPLE);

    // Assert
    const tableau = await screen.findByRole("table", { name: "Résultats, octobre 2026" });
    const entetes = within(tableau).getAllByRole("columnheader").map((entete) => entete.textContent);
    expect(entetes).toEqual(["Site", "Montant", "Portions", "Coût par portion", "Écart à la moyenne"]);
    expect(within(tableau).getByRole("row", { name: /Camp Lac-Vert/ })).toHaveTextContent(/1 382,00 \$.*100.*13,82 \$.*moins 0,50 \$/);
    expect(within(tableau).getByRole("row", { name: /Site sans coût/ })).toHaveTextContent("non disponible");
    expect(screen.getByText("Jour de référence des prix et des versions : 31 octobre 2026.")).toBeInTheDocument();
    expect(screen.queryByText(/repas écarté/u)).not.toBeInTheDocument();
  });

  it("annonce les repas écartés des calculs par le traitement d'une anomalie, et n'en dit rien sans eux", async () => {
    // Act
    rendre(SIMPLE, { ...DONNEES, repasExclus: 2 });

    // Assert
    expect(await screen.findByText("2 repas écartés : leur production est exclue des calculs par le traitement d'une anomalie."))
      .toBeInTheDocument();
  });

  it("compare la valeur des pertes sans attribution, et nomme les lignes sans libellé selon l'axe", async () => {
    // Arrange
    const sansRepas: LigneRapport = { ...LIGNE_VIDE, montantA: 12, montantB: 3, ecart: -9 };

    // Act
    rendre("/finances/rapports?rapport=PERTES&periodicite=TRIMESTRIELLE&periodeA=2026-07-01&periodeB=2026-10-01&axe=MENU",
      { lignes: [sansRepas], total: sansRepas });

    // Assert
    const tableau = await screen.findByRole("table", { name: /^Comparaison/ });
    expect(within(tableau).getAllByRole("columnheader")).toHaveLength(4);
    expect(within(tableau).getByRole("row", { name: /Sans repas/ })).toHaveTextContent("Sans repas12,00 $3,00 $");
    expect(screen.getByRole("figure", { name: /Valeur des pertes/ })).toHaveTextContent("total du rapport : 3,00 $");
    expect(screen.getByText("2 pertes non valorisées : les montants marqués « ≥ » sont des minimums.")).toBeInTheDocument();
  });

  it("annonce l'absence de données de la période", async () => {
    // Act
    rendre("/finances/rapports?rapport=SERVI&periodicite=ANNUELLE&periodeA=2021-06-01&axe=SITE", {});

    // Assert
    expect(await screen.findByText("Aucune donnée pour 2021.")).toBeInTheDocument();
    expect(await screen.findByText("Aucune période à présenter.")).toBeInTheDocument();
  });

  it("annonce l'absence de données des deux périodes comparées", async () => {
    // Act
    rendre("/finances/rapports?rapport=SERVI&periodicite=QUOTIDIENNE&periodeA=2021-06-01&periodeB=2021-06-02&axe=SITE", {});

    // Assert
    expect(await screen.findByText("Aucune donnée pour 1 juin 2021 ni pour 2 juin 2021.")).toBeInTheDocument();
  });

  it("affiche sous son champ l'erreur du serveur, et l'alerte d'un refus", async () => {
    // Act
    rendre(COMPARE, { refusRapport: refusParChamp("axe", "pilotage.rapport.axe-hors-portee") });

    // Assert
    expect(await screen.findByText("Cette consolidation n'est offerte qu'à qui lit toute l'organisation.")).toBeInTheDocument();
    expect(screen.getByLabelText("Consolider par")).toHaveAttribute("aria-invalid", "true");
    expect(screen.getByRole("alert")).toHaveTextContent("Certaines valeurs sont invalides.");
  });

  it("n'offre pas la consolidation par organisation à qui ne lit pas toute l'organisation", async () => {
    // Act
    rendre("/finances/rapports", { references: { ...REFERENCES_PILOTAGE, organisationEntiere: false,
      axes: ["RECETTE", "MENU", "SITE", "PRESTATAIRE"] } });

    // Assert
    const axe = await screen.findByLabelText("Consolider par");
    expect(within(axe).queryByRole("option", { name: "Organisation" })).not.toBeInTheDocument();
  });

  it("signale l'échec de la lecture des références", async () => {
    // Act
    rendre("/finances/rapports", { panneReferences: new ErreurApi(403, "commun.securite.acces-refuse") });

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("pagine les lignes par le serveur", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const lignes = Array.from({ length: 21 }, (_valeur, rang) => ({ ...CAMP, cle: `s${String(rang)}`, libelle: `Site ${String(rang)}` }));
    const { pilotage, routeur } = rendre(COMPARE, { lignes, total: TOTAL });
    await screen.findByRole("table", { name: /Attribution/ });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    await waitFor(() => expect(pilotage.demandes.at(-1)?.page).toBe(2));
    expect(routeur.state.location.search).toContain("page=2");
    expect(await screen.findByRole("row", { name: /Site 20/ })).toBeInTheDocument();
  });

  it("exporte le rapport produit entier, avec ses paramètres, par requête authentifiée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const creer = vi.spyOn(URL, "createObjectURL");
    const { pilotage } = rendre(COMPARE);
    await screen.findByRole("table", { name: /Attribution/ });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Exporter en CSV" }));

    // Assert
    await waitFor(() => expect(creer).toHaveBeenCalledTimes(1));
    expect(pilotage.exports.map((demande) => demande.format)).toEqual(["csv"]);
    expect(pilotage.exports[0]?.parametres).toMatchObject({ periodeA: "2026-10-01", periodeB: "2026-11-01" });
    creer.mockRestore();
  });

  it("annonce un export refusé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(COMPARE, { ...DONNEES, refusExport: new ErreurApi(422, "pilotage.rapport.trop-vaste") });
    await screen.findByRole("table", { name: /Attribution/ });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Exporter en CSV" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Le rapport est trop vaste");
  });

  it("annonce l'export en préparation, commandes suspendues", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(COMPARE, { ...DONNEES, exportSuspendu: true });
    await screen.findByRole("table", { name: /Attribution/ });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Exporter en PDF" }));

    // Assert
    expect(await screen.findByText("Export en préparation…")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Exporter en CSV" })).toBeDisabled();
  });

  it("signale l'échec de la lecture de l'évolution", async () => {
    // Act
    rendre(COMPARE, { ...DONNEES, panneEvolution: new ErreurApi(500, "commun.erreur-interne") });

    // Assert
    expect(await screen.findByText("Une erreur inattendue s'est produite. Réessayez plus tard.")).toBeInTheDocument();
  });

  it("parle anglais, semaines comprises", async () => {
    // Act
    rendre("/finances/rapports?rapport=SERVI&periodicite=HEBDOMADAIRE&periodeA=2026-11-30&axe=SITE&page=x", DONNEES, "en-CA");

    // Assert
    expect(await screen.findByRole("table", { name: "Results, week of November 30, 2026" })).toBeInTheDocument();
    expect(screen.getByRole("heading", { level: 1, name: "Cost reports" })).toBeInTheDocument();
  });

  it("n'offre que les axes du rapport choisi, et demande les achats par fournisseur (VF-51)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { pilotage } = rendre("/finances/rapports");
    const formulaire = await screen.findByRole("form", { name: "Paramètres du rapport" });
    expect(within(within(formulaire).getByLabelText("Consolider par")).queryByRole("option", { name: "Fournisseur" }))
      .not.toBeInTheDocument();
    await utilisateur.selectOptions(within(formulaire).getByLabelText("Rapport"), "ACHATS");
    const axe = within(formulaire).getByLabelText("Consolider par");
    await utilisateur.selectOptions(axe, "FOURNISSEUR");

    // Act
    await utilisateur.click(within(formulaire).getByRole("button", { name: "Produire le rapport" }));

    // Assert
    const axeOffert = await screen.findByLabelText("Consolider par");
    expect(within(axeOffert).getByRole("option", { name: "Famille d'aliments" })).toBeInTheDocument();
    expect(within(axeOffert).queryByRole("option", { name: "Menu (repas)" })).not.toBeInTheDocument();
    await waitFor(() => expect(pilotage.demandes).toHaveLength(1));
    expect(pilotage.demandes[0]?.parametres).toMatchObject({ rapport: "ACHATS", axe: "FOURNISSEUR" });
  });

  it("consolide les pertes par cause, nomme les lignes sans cause et annonce les tranches de prestataire (VF-98)", async () => {
    // Arrange
    const sansCause: LigneRapport = { ...LIGNE_VIDE, montantA: 12, quantiteA: 4 };

    // Act
    const { container } = rendre("/finances/rapports?rapport=PERTES&periodicite=MENSUELLE&periodeA=2026-10-01&axe=CAUSE",
      { lignes: [sansCause], total: sansCause, tranches: 3 });

    // Assert
    const tableau = await screen.findByRole("table", { name: "Résultats, octobre 2026" });
    expect(within(tableau).getAllByRole("columnheader")[0]).toHaveTextContent("Cause de perte");
    expect(within(tableau).getByRole("row", { name: /Sans cause/ })).toBeInTheDocument();
    expect(within(screen.getByLabelText("Consolider par")).getByRole("option", { name: "Catégorie de perte" })).toBeInTheDocument();
    expect(screen.getByText("Faits attribués au prestataire en vigueur à leur date : 3 tranches de jours lues.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("parle anglais pour les pertes par catégorie (VF-98)", async () => {
    // Act
    rendre("/finances/rapports?rapport=PERTES&periodicite=MENSUELLE&periodeA=2026-10-01&axe=CATEGORIE",
      { lignes: [{ ...LIGNE_VIDE, montantA: 1 }], total: LIGNE_VIDE, tranches: 1 }, "en-CA");

    // Assert
    const tableau = await screen.findByRole("table", { name: "Results, October 2026" });
    expect(within(tableau).getAllByRole("columnheader")[0]).toHaveTextContent("Loss category");
    expect(within(tableau).getByRole("row", { name: /No category/ })).toBeInTheDocument();
    expect(screen.getByText("Facts attributed to the service provider in effect on their date: 1 slice of days read.")).toBeInTheDocument();
  });

  it("présente les achats d'une période en montant seul, sans portions ni coût unitaire (VF-51)", async () => {
    // Arrange
    const sansFournisseur: LigneRapport = { ...LIGNE_VIDE, montantA: 480 };

    // Act
    const { container } = rendre("/finances/rapports?rapport=ACHATS&periodicite=MENSUELLE&periodeA=2026-10-01&axe=FOURNISSEUR",
      { ...DONNEES, lignes: [sansFournisseur], total: sansFournisseur });

    // Assert
    const tableau = await screen.findByRole("table", { name: "Résultats, octobre 2026" });
    expect(within(tableau).getAllByRole("columnheader").map((entete) => entete.textContent)).toEqual(["Fournisseur", "Montant"]);
    expect(within(tableau).getByRole("row", { name: /Fournisseur sans nom/ })).toHaveTextContent("480,00 $");
    expect(screen.getByRole("heading", { level: 2, name: "Achats reçus, octobre 2026" })).toBeInTheDocument();
    expect(screen.getByText(/^Achats reçus : quantités gardées des réceptions attestées/u)).toBeInTheDocument();
    const evolution = await screen.findByRole("table", { name: "Achats reçus, 2 dernières périodes" });
    expect(within(evolution).getAllByRole("columnheader").map((entete) => entete.textContent)).toEqual(["Période", "Montant"]);
    expect(await violations(container)).toEqual([]);
  });

  it("compare la valeur de l'inventaire en montants, aux jours de référence de la valeur (VF-51)", async () => {
    // Act
    rendre("/finances/rapports?rapport=VALEUR_INVENTAIRE&periodicite=MENSUELLE&periodeA=2026-10-01&periodeB=2026-11-01&axe=SITE");

    // Assert
    const tableau = await screen.findByRole("table", { name: /^Comparaison/ });
    expect(within(tableau).getAllByRole("columnheader")).toHaveLength(4);
    expect(screen.getByRole("figure", { name: /Valeur de l'inventaire/ })).toHaveTextContent("total du rapport : 2 750,00 $");
    expect(screen.getByText("Jours de référence de la valeur : 31 octobre 2026 (période A) et 30 novembre 2026 (période B)."))
      .toBeInTheDocument();
    expect(screen.queryByText(/Jour de référence des prix/u)).not.toBeInTheDocument();
  });

  it("présente le coût par convive en présences et annonce les jours estimés sur présences prévues (VF-51)", async () => {
    // Act
    const { container } = rendre("/finances/rapports?rapport=COUT_CONVIVE&periodicite=MENSUELLE&periodeA=2026-10-01&axe=SITE",
      { ...DONNEES, joursPresencesPrevues: 3 });

    // Assert
    const tableau = await screen.findByRole("table", { name: "Résultats, octobre 2026" });
    expect(within(tableau).getAllByRole("columnheader").map((entete) => entete.textContent))
      .toEqual(["Site", "Montant", "Présences", "Coût par convive", "Écart à la moyenne"]);
    expect(screen.getByText(/^Coût par convive : valeur des denrées consommées/u)).toBeInTheDocument();
    expect(screen.getByText("3 jours de site sans présence réelle comptent les présences prévues par les cédules : les coûts marqués « ≥ » "
      + "sont estimés.")).toBeInTheDocument();
    const evolution = await screen.findByRole("table", { name: "Coût par convive, 2 dernières périodes" });
    expect(within(evolution).getAllByRole("columnheader").map((entete) => entete.textContent))
      .toEqual(["Période", "Montant", "Présences", "Coût par convive"]);
    expect(await violations(container)).toEqual([]);
  });

  it("parle anglais pour le coût par convive", async () => {
    // Act
    rendre("/finances/rapports?rapport=COUT_CONVIVE&periodicite=MENSUELLE&periodeA=2026-10-01&axe=SITE",
      { ...DONNEES, joursPresencesPrevues: 1 }, "en-CA");

    // Assert
    const tableau = await screen.findByRole("table", { name: "Results, October 2026" });
    expect(within(tableau).getAllByRole("columnheader").map((entete) => entete.textContent))
      .toEqual(["Site", "Amount", "Attendance", "Cost per diner", "Variance from average"]);
    expect(screen.getByText(/^1 site day without actual attendance/u)).toBeInTheDocument();
  });
});
