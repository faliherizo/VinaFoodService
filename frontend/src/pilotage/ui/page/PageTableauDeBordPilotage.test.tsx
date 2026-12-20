import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { indicateurTableau, PilotageMemoire, TABLEAU_GESTIONNAIRE, type DonneesPilotage } from "../../../test/PilotageMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { TableauDeBordPilotage } from "../../domaine/modele/TableauDeBord";

const MOIS = { debut: "2026-12-01", fin: "2026-12-31" };
const NOVEMBRE = { debut: "2026-11-01", fin: "2026-11-30" };
const DIRECTION: TableauDeBordPilotage = { ...TABLEAU_GESTIONNAIRE, profil: "DIRECTION", periode: MOIS, periodeComparee: NOVEMBRE,
  indicateurs: [indicateurTableau("PERTES", { unite: "MONTANT", horizon: "PERIODE", periode: MOIS, periodeComparee: NOVEMBRE, valeur: 12,
    valeurComparee: 8, facteurs: [{ code: "PERTES_NON_VALORISEES", valeur: 0 }] }),
  indicateurTableau("COUTS_SERVIS", { unite: "MONTANT", horizon: "PERIODE", periode: MOIS, periodeComparee: NOVEMBRE, valeur: null,
    valeurComparee: 0 }),
  indicateurTableau("VALEUR_INVENTAIRE", { unite: "MONTANT", disponible: false, motif: "pilotage.indicateur.indisponible", valeur: null }),
  indicateurTableau("DENREES_A_SURVEILLER", { disponible: false, motif: "pilotage.rapport.trop-vaste", valeur: null })] };

function rendre(chemin: string, donnees: DonneesPilotage = {}) {
  const pilotage = new PilotageMemoire(donnees);
  return { ...rendreRoute(chemin, { pilotage }), pilotage };
}

function carte(nom: RegExp) {
  return screen.getByRole("listitem", { name: nom });
}

const BUDGET: TableauDeBordPilotage = { ...TABLEAU_GESTIONNAIRE, composition: "Direction",
  indicateurs: [indicateurTableau("BUDGET", { unite: "POURCENTAGE", valeur: 87.5, devise: "EUR",
    facteurs: [{ code: "BUDGET_AU_JOUR", valeur: 1000 }, { code: "SITES_AVEC_BUDGET", valeur: 2 }] }),
  indicateurTableau("COUTS_SERVIS", { unite: "MONTANT", horizon: "PERIODE", periode: TABLEAU_GESTIONNAIRE.periode, valeur: 4,
    facteurs: [{ code: "MONTANT", valeur: 40 }] }),
  indicateurTableau("PERTES", { unite: "POURCENTAGE", disponible: false, motif: "pilotage.indicateur.non-permis", valeur: null })] };

describe("PageTableauDeBordPilotage", () => {
  it("nomme le profil de composition et écrit le budget consommé en pour cent, ses montants dans la devise de tenue (VF-52)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre("/", { tableau: BUDGET });
    const budget = await screen.findByRole("listitem", { name: /^Budget consommé 87,5\s%/u }, { timeout: 5000 });

    // Act
    await utilisateur.click(within(budget).getByText("Définition"));

    // Assert
    expect(screen.getByText("Composition du profil « Direction »")).toBeInTheDocument();
    expect(within(budget).getByText("Budget au jour").nextElementSibling).toHaveTextContent("1 000,00 €");
    expect(within(budget).getByText("Sites avec budget").nextElementSibling).toHaveTextContent("2");
    expect(screen.getByText("Vous n'avez pas la permission de lire cet indicateur.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("écrit les montants en dollars canadiens quand l'indicateur ne publie pas de devise", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre("/", { tableau: BUDGET });
    const couts = await screen.findByRole("listitem", { name: /^Coût moyen par portion servie/u });

    // Act
    await utilisateur.click(within(couts).getByText("Définition"));

    // Assert
    expect(within(couts).getByText("Montant servi").nextElementSibling).toHaveTextContent("40,00 $");
  });

  it("affiche le profil offert, ses indicateurs nommés avec valeur et période, et la ventilation par site, sans violation", async () => {
    // Act
    const { container, pilotage } = rendre("/");

    // Assert
    expect(await screen.findByRole("tab", { name: "Gestionnaire", selected: true })).toBeInTheDocument();
    expect(screen.getAllByRole("tab").map((onglet) => onglet.textContent)).toEqual(["Terrain", "Gestionnaire", "Direction"]);
    expect(pilotage.choixTableau[0]).toEqual({ profil: null, siteId: null });
    const indicateurs = screen.getByRole("list", { name: "Indicateurs de la portée" });
    expect(within(indicateurs).getAllByRole("listitem")).toHaveLength(3);
    expect(carte(/^Coût moyen par portion servie au moins 14,82\s\$ semaine du 30 novembre 2026 · 2 sites$/u)).toBeInTheDocument();
    expect(carte(/^Présences prévues 612 personnes Aujourd'hui/u)).toBeInTheDocument();
    expect(carte(/^Commandes à valider 3 Au 5 décembre 2026/u)).toBeInTheDocument();
    expect(screen.getByText("Montant minimal : un coût manque.")).toBeInTheDocument();
    expect(screen.getByRole("figure", { name: /Coût moyen par portion, par site/u })).toBeInTheDocument();
    const ventilation = screen.getByRole("table", { name: "Valeur de chaque indicateur, site par site" });
    expect(within(ventilation).getAllByRole("row")).toHaveLength(3);
    expect(within(ventilation).getAllByText("Non compté pour ce site")).toHaveLength(1);
    expect(screen.getByRole("link", { name: "Afficher les données du graphique en tableau" })).toHaveAttribute("href", "#ventilation-sites");
    expect(await violations(container)).toEqual([]);
  });

  it("explique un indicateur par sa définition et ses facteurs publiés", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre("/");
    const couts = await screen.findByRole("listitem", { name: /^Coût moyen par portion servie/u });

    // Act
    await utilisateur.click(within(couts).getByText("Définition"));

    // Assert
    expect(within(couts).getByText(/Coût des portions servies dans la période/u)).toBeVisible();
    expect(within(couts).getByText("Portions servies").nextElementSibling).toHaveTextContent("612");
    expect(within(couts).getByText("Montant servi").nextElementSibling).toHaveTextContent("9 070,50 $");
  });

  it("change de profil par les flèches et l'écrit dans l'adresse", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { pilotage } = rendre("/");
    const actif = await screen.findByRole("tab", { name: "Gestionnaire", selected: true });
    actif.focus();

    // Act
    await utilisateur.keyboard("{ArrowRight}");

    // Assert
    await waitFor(() => { expect(pilotage.choixTableau.at(-1)).toEqual({ profil: "DIRECTION", siteId: null }); });
    expect(screen.getByRole("tab", { name: "Direction" })).toHaveFocus();
  });

  it("choisit un profil d'un clic et ignore les touches sans effet", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { pilotage } = rendre("/");
    const terrain = await screen.findByRole("tab", { name: "Terrain" });

    // Act
    await utilisateur.click(terrain);

    // Assert
    await waitFor(() => { expect(pilotage.choixTableau.at(-1)).toEqual({ profil: "TERRAIN", siteId: null }); });
    await utilisateur.keyboard("a");
    expect(pilotage.choixTableau.at(-1)).toEqual({ profil: "TERRAIN", siteId: null });
  });

  it("restreint le terrain au site choisi, sans « tous les sites »", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { pilotage } = rendre("/?profil=TERRAIN");
    const site = await screen.findByRole("combobox", { name: "Site" });

    // Act
    await utilisateur.selectOptions(site, "Cafétéria");

    // Assert
    await waitFor(() => { expect(pilotage.choixTableau.at(-1)).toEqual({ profil: "TERRAIN", siteId: "s-caf" }); });
    expect(within(site).queryByRole("option", { name: "Tous les sites de ma portée" })).not.toBeInTheDocument();
  });

  it("revient à tous les sites de la portée du gestionnaire", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { pilotage } = rendre("/?profil=GESTIONNAIRE&site=s-camp");
    const site = await screen.findByRole("combobox", { name: "Site" });

    // Act
    await utilisateur.selectOptions(site, "Tous les sites de ma portée");

    // Assert
    await waitFor(() => { expect(pilotage.choixTableau.at(-1)).toEqual({ profil: "GESTIONNAIRE", siteId: null }); });
  });

  it("compare la direction au mois précédent et annonce les indicateurs indisponibles sans éteindre les autres", async () => {
    // Act
    const { container } = rendre("/?profil=DIRECTION", { tableau: DIRECTION });

    // Assert
    expect(await screen.findByText("novembre 2026 : 8,00 $ (+50 %)")).toBeInTheDocument();
    expect(carte(/^Coût moyen par portion servie Aucune mesure/u)).toBeInTheDocument();
    expect(screen.getByText("novembre 2026 : 0,00 $")).toBeInTheDocument();
    expect(carte(/^Valeur de l'inventaire Indisponible/u)).toBeInTheDocument();
    const annonces = screen.getAllByRole("status").map((annonce) => annonce.textContent);
    expect(annonces).toContain("La lecture de cet indicateur a échoué ; les autres restent à jour. Réessayez plus tard.");
    expect(annonces).toContain("Le rapport est trop vaste : choisissez une période plus courte, un site ou une autre consolidation.");
    expect(screen.queryByRole("figure")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("n'offre ni site ni ventilation à la vue de l'organisation sans valeur par site", async () => {
    // Act
    rendre("/?profil=ORGANISATION", { tableau: { ...DIRECTION, profil: "ORGANISATION", profils: ["ORGANISATION"],
      indicateurs: [indicateurTableau("CYCLES_EN_VALIDATION", { valeurComparee: 2, periodeComparee: NOVEMBRE, valeur: 3 })] } });

    // Assert
    expect(await screen.findByRole("tab", { name: "Organisation", selected: true })).toBeInTheDocument();
    expect(screen.queryByRole("combobox", { name: "Site" })).not.toBeInTheDocument();
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
    expect(screen.getByText("novembre 2026 : 2 (+50 %)")).toBeInTheDocument();
  });

  it("ventile sans graphique quand le coût servi ne compte aucun site", async () => {
    // Act
    rendre("/", { tableau: { ...TABLEAU_GESTIONNAIRE, indicateurs: TABLEAU_GESTIONNAIRE.indicateurs.map((indicateur) =>
      (indicateur.code === "COUTS_SERVIS" ? { ...indicateur, parSite: [] } : indicateur)) } });

    // Assert
    expect(await screen.findByRole("table", { name: "Valeur de chaque indicateur, site par site" })).toBeInTheDocument();
    expect(screen.queryByRole("figure")).not.toBeInTheDocument();
  });

  it("annonce l'absence d'indicateur pour un site, et pour toute la portée", async () => {
    // Act
    rendre("/?profil=TERRAIN", { tableau: { ...TABLEAU_GESTIONNAIRE, indicateurs: [] } });

    // Assert
    expect(await screen.findByText("Aucun indicateur n'est lisible pour ce site : choisissez-en un autre.")).toBeInTheDocument();
  });

  it("annonce qu'aucun indicateur n'est offert sans aucune lecture", async () => {
    // Act
    rendre("/", { tableau: { ...TABLEAU_GESTIONNAIRE, profil: null, profils: [], sites: [], indicateurs: [] } });

    // Assert
    expect(await screen.findByText(/Aucun indicateur n'est offert dans votre portée/u)).toBeInTheDocument();
    expect(screen.queryByRole("tablist")).not.toBeInTheDocument();
  });

  it("annonce une erreur du serveur", async () => {
    // Act
    rendre("/?profil=DIRECTION", { panneTableau: new ErreurApi(400, "commun.validation.invalide",
      [{ champ: "profil", code: "pilotage.tableau.profil-non-offert" }]) });

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });

  it("parle anglais, personnes au singulier comprises", async () => {
    // Act
    rendreRoute("/", { langue: "en-CA", pilotage: new PilotageMemoire({ tableau: { ...TABLEAU_GESTIONNAIRE, indicateurs: [
      indicateurTableau("PRESENCES_PREVUES", { unite: "PERSONNES", horizon: "JOUR", valeur: 1, nombreSites: 1 })] } }) });

    // Assert
    expect(await screen.findByRole("listitem", { name: /^Expected attendance 1 person Today · 1 site$/u })).toBeInTheDocument();
  });
});
