import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { VALIDATION_VIERGE } from "../../domaine/modele/Composition";
import { LIGNEE_PREMIERE, type Calage, type Cycle, type JourCalendrier, type JourneeThematique, type Site } from "../../domaine/modele/Cycle";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { MenuMemoire, type ContenuMenu } from "../../../test/MenuMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/planification/cycles";
const CAMP: Site = { id: "s-camp", code: "CAMP-NORD", nom: "Camp Nord", estActif: true };
const CAF: Site = { id: "s-caf", code: "CAF-SUD", nom: "Cafétéria Sud", estActif: false };
const BAR: JourneeThematique = { id: "j-bar", code: "BAR_A_PATES", libelles: { "fr-CA": "Bar à pâtes" }, estEnVigueur: true };
const BBQ: JourneeThematique = { id: "j-bbq", code: "BBQ", libelles: { "fr-CA": "BBQ" }, estEnVigueur: true };
const RETIREE: JourneeThematique = { id: "j-old", code: "VIEILLE", libelles: { "fr-CA": "Ancienne" }, estEnVigueur: false };
const HIVER: Cycle = { id: "c-hiver", lignee: LIGNEE_PREMIERE, siteId: "s-camp", nom: "Cycle hiver", dureeJours: 14, debut: "2027-01-04", etat: "BROUILLON",
  exceptions: [{ jour: 5, journeeThematiqueId: "j-bar" }], version: 0, repas: [], validation: VALIDATION_VIERGE };
const ETE: Cycle = { id: "c-ete", lignee: LIGNEE_PREMIERE, siteId: "s-caf", nom: "Cycle été", dureeJours: 1, debut: "2026-06-01", etat: "APPROUVE", exceptions: [],
  version: 3, repas: [], validation: VALIDATION_VIERGE };
const CALAGE: Calage = { sejourLePlusLong: 10, dureeProposee: 14,
  rotations: [{ contingentId: "a", nom: "Équipe A", joursPresents: 10, joursAbsents: 4 }] };
const JOURS: readonly JourCalendrier[] = [
  { date: "2027-01-03", jourCycle: null, journeeThematiqueId: null, contingents: [], effectifPrevu: 0 },
  { date: "2027-01-08", jourCycle: 5, journeeThematiqueId: "j-bar",
    contingents: [{ id: "a", nom: "Équipe A", effectif: 120 }, { id: "b", nom: "Équipe B", effectif: 40 }], effectifPrevu: 160 },
];

function redacteur(): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "menu.ecrire"];
  return configuration;
}

function menu(cycles: readonly Cycle[] = [HIVER, ETE], contenu: ContenuMenu = {}): MenuMemoire {
  return new MenuMemoire(cycles, { sites: [CAMP, CAF], journees: [BAR, BBQ, RETIREE], ...contenu });
}

/** Doublure dont les écritures et le calendrier échouent : états d'erreur des modales. */
class MenuEnPanne extends MenuMemoire {
  override prevoirException(): Promise<void> {
    return Promise.reject(new ErreurApi(409, "menu.cycle.non-modifiable"));
  }

  override retirerException(): Promise<void> {
    return Promise.reject(new ErreurApi(409, "menu.cycle.non-modifiable"));
  }

  override lireCalendrier(): Promise<readonly JourCalendrier[]> {
    return Promise.reject(new ErreurApi(400, "menu.calendrier.periode-invalide"));
  }

  override lireCalage(): Promise<Calage> {
    return Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
  }
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

async function ouvrirCreation(utilisateur: ReturnType<typeof userEvent.setup>): Promise<void> {
  await utilisateur.click(await screen.findByRole("button", { name: "Nouveau cycle" }));
  const site = within(modale()).getByLabelText("Site");
  await within(site).findByRole("option", { name: "CAMP-NORD — Camp Nord" });
  await utilisateur.selectOptions(site, "CAMP-NORD — Camp Nord");
  await utilisateur.type(within(modale()).getByLabelText("Nom"), "Cycle printemps");
  await utilisateur.type(within(modale()).getByLabelText("Premier jour"), "2027-04-05");
}

describe("PageCycles", () => {
  it("liste les cycles avec leur site, leur durée, leur premier jour et leur état", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { menu: menu(), configuration: redacteur() });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Cycles de menus" })).toBeInTheDocument();
    const [, hiver, ete] = within(await screen.findByRole("table")).getAllByRole("row");
    expect(hiver).toHaveTextContent("Cycle hiverCAMP-NORD — Camp Nord14 jours4 janvier 2027Brouillon");
    expect(ete).toHaveTextContent("Cycle étéCAF-SUD — Cafétéria Sud1 jour1 juin 2026Approuvé");
    expect(await violations(container)).toEqual([]);
  });

  it("n'offre pas la création sans la permission d'écrire", async () => {
    // Act
    rendreRoute(CHEMIN, { menu: menu() });

    // Assert
    expect(await screen.findByRole("cell", { name: "Cycle hiver" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Nouveau cycle" })).not.toBeInTheDocument();
  });

  it("indique qu'aucun cycle n'est planifié", async () => {
    // Act
    rendreRoute(CHEMIN);

    // Assert
    expect(await screen.findByText("Aucun cycle de menus n'est planifié.")).toBeInTheDocument();
  });

  it("annonce un refus d'accès", async () => {
    // Act
    rendreRoute(CHEMIN, { menu: menu([], { panne: new ErreurApi(403, "commun.securite.acces-refuse") }) });

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("filtre les cycles par site", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu() });
    const filtre = screen.getByLabelText("Site affiché");
    await within(filtre).findByRole("option", { name: "CAF-SUD — Cafétéria Sud" });

    // Act
    await utilisateur.selectOptions(filtre, "CAF-SUD — Cafétéria Sud");

    // Assert
    expect(await screen.findByRole("cell", { name: "Cycle été" })).toBeInTheDocument();
    expect(screen.queryByRole("cell", { name: "Cycle hiver" })).not.toBeInTheDocument();
  });

  it("pagine les cycles côté serveur", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const cycles = Array.from({ length: 11 }, (_v, rang) => ({ ...HIVER, id: `c-${String(rang)}`, nom: `Cycle ${String(rang)}`,
      debut: `2027-01-${String(10 + rang)}` }));
    rendreRoute(CHEMIN, { menu: menu(cycles) });
    await screen.findByRole("cell", { name: "Cycle 10" });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "Cycle 0" })).toBeInTheDocument();
    expect(screen.getByText("Page 2 sur 2")).toBeInTheDocument();
  });

  it("propose une durée calée sur les cédules et l'explique", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { menu: menu([], { calage: CALAGE }), configuration: redacteur() });

    // Act
    await ouvrirCreation(utilisateur);

    // Assert
    const proposition = await within(modale()).findByRole("region", { name: "Durée proposée" });
    expect(proposition).toHaveTextContent("Durée proposée : 14 jours.");
    expect(proposition).toHaveTextContent("Le séjour le plus long est de 10 jours");
    expect(within(proposition).getByRole("list", { name: "Cédules prises en compte" }))
      .toHaveTextContent("Équipe A : 10 jours présents, 4 jours absents");
    expect(await violations(container)).toEqual([]);
  });

  it("applique la durée proposée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu([], { calage: CALAGE }), configuration: redacteur() });
    await ouvrirCreation(utilisateur);
    const proposition = await within(modale()).findByRole("region", { name: "Durée proposée" });

    // Act
    await utilisateur.click(within(proposition).getByRole("button", { name: "Appliquer la durée de 14 jours" }));

    // Assert
    expect(within(modale()).getByLabelText("Durée (jours)")).toHaveValue(14);
  });

  it("crée le cycle avec la durée appliquée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu([], { calage: CALAGE }), configuration: redacteur() });
    await ouvrirCreation(utilisateur);
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Appliquer la durée de 14 jours" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le cycle" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "Cycle printemps" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("refuse une durée qui ne couvre pas le séjour le plus long, en nommant le champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { menu: menu([], { calage: CALAGE }), configuration: redacteur() });
    await ouvrirCreation(utilisateur);
    await utilisateur.type(within(modale()).getByLabelText("Durée (jours)"), "7");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le cycle" }));

    // Assert
    expect(await within(modale()).findByText(/La durée doit couvrir le séjour le plus long/)).toBeInTheDocument();
    expect(within(modale()).getByLabelText("Durée (jours)")).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
  });

  it("invite à choisir le site et le premier jour pour obtenir la durée proposée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: redacteur() });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Nouveau cycle" }));

    // Assert
    expect(within(modale()).getByText("Choisissez le site et le premier jour pour obtenir la durée proposée.")).toBeInTheDocument();
  });

  it("signale l'absence de cédule en vigueur sur le site choisi", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: redacteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Nouveau cycle" }));

    // Act
    await ouvrirCreationSansBouton(utilisateur);

    // Assert
    expect(await within(modale()).findByText(/Aucune cédule n'est en vigueur sur ce site/)).toBeInTheDocument();
  });

  it("annonce l'échec de la lecture du calage", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: new MenuEnPanne([], { sites: [CAMP] }), configuration: redacteur() });

    // Act
    await ouvrirCreation(utilisateur);

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("liste les journées d'exception du cycle sans proposer une journée thématique retirée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { menu: menu(), configuration: redacteur() });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Journées d'exception de Cycle hiver" }));

    // Assert
    expect(await within(modale()).findByRole("list", { name: "Journées d'exception du cycle" })).toHaveTextContent("Jour 5 : Bar à pâtes");
    expect(within(within(modale()).getByLabelText("Journée thématique")).queryByRole("option", { name: "Ancienne" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("choisit le jour et la journée thématique d'une exception, sans violation d'accessibilité", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { menu: menu(), configuration: redacteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Journées d'exception de Cycle hiver" }));
    await within(modale()).findByRole("list", { name: "Journées d'exception du cycle" });
    await utilisateur.selectOptions(within(modale()).getByLabelText("Jour du cycle"), "Jour 12");

    // Act
    await utilisateur.selectOptions(within(modale()).getByLabelText("Journée thématique"), "BBQ");

    // Assert
    expect(within(modale()).getByLabelText("Journée thématique")).toHaveDisplayValue("BBQ");
    expect(await violations(container)).toEqual([]);
  });

  it("prévoit une nouvelle journée d'exception", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: redacteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Journées d'exception de Cycle hiver" }));
    await within(modale()).findByRole("list", { name: "Journées d'exception du cycle" });
    await utilisateur.selectOptions(within(modale()).getByLabelText("Jour du cycle"), "Jour 12");
    await utilisateur.selectOptions(within(modale()).getByLabelText("Journée thématique"), "BBQ");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Prévoir la journée" }));

    // Assert
    expect(await within(modale()).findByText("Jour 12 : BBQ")).toBeInTheDocument();
  });

  it("retire une journée d'exception", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: redacteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Journées d'exception de Cycle hiver" }));

    // Act
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Retirer la journée du jour 5" }));

    // Assert
    expect(await within(modale()).findByText("Aucune journée d'exception n'est prévue.")).toBeInTheDocument();
  });

  it("annonce le refus d'une journée d'exception", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: new MenuEnPanne([HIVER], { sites: [CAMP], journees: [BAR] }), configuration: redacteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Journées d'exception de Cycle hiver" }));
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Retirer la journée du jour 5" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Prévoir la journée" }));

    // Assert
    expect(await within(modale()).findAllByText("Ce cycle est en validation ou approuvé : ses menus et ses journées d'exception ne se modifient plus.")).toHaveLength(2);
  });

  it("explique qu'aucune journée thématique n'est disponible sans catalogue désigné", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu([HIVER], { journees: [] }), configuration: redacteur() });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Journées d'exception de Cycle hiver" }));

    // Assert
    expect(await within(modale()).findByText(/doit désigner son catalogue des journées thématiques/)).toBeInTheDocument();
    expect(within(modale()).getByText("Jour 5 : j-bar")).toBeInTheDocument();
  });

  it("ne modifie pas les journées d'un cycle validé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: redacteur() });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Journées d'exception de Cycle été" }));

    // Assert
    expect(await within(modale()).findByText("Aucune journée d'exception n'est prévue.")).toBeInTheDocument();
    expect(within(modale()).getByText(/journées d'exception ne se modifient plus/)).toBeInTheDocument();
    expect(within(modale()).queryByRole("button", { name: "Prévoir la journée" })).not.toBeInTheDocument();
  });

  it("ne propose ni ajout ni retrait sans la permission d'écrire", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu() });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Journées d'exception de Cycle hiver" }));

    // Assert
    expect(await within(modale()).findByText("Jour 5 : Bar à pâtes")).toBeInTheDocument();
    expect(within(modale()).queryByRole("button", { name: "Retirer la journée du jour 5" })).not.toBeInTheDocument();
    expect(within(modale()).queryByRole("button", { name: "Prévoir la journée" })).not.toBeInTheDocument();
  });

  it("annonce un cycle introuvable dans la modale des journées d'exception", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const doublure = menu();
    rendreRoute(CHEMIN, { menu: doublure });
    await screen.findByRole("cell", { name: "Cycle hiver" });
    doublure.lireCycle = () => Promise.reject(new ErreurApi(404, "menu.cycle.introuvable"));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Journées d'exception de Cycle hiver" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Ce cycle de menus est introuvable.");
  });

  it("affiche le calendrier calé sur les cédules, 28 jours à partir du premier jour", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const doublure = menu([HIVER], { calendrier: JOURS });
    const { container } = rendreRoute(CHEMIN, { menu: doublure, configuration: redacteur() });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Calendrier de Cycle hiver" }));

    // Assert
    const tableau = await within(modale()).findByRole("table", { name: "28 jours à partir du 4 janvier 2027" });
    const [, avant, jour5] = within(tableau).getAllByRole("row");
    expect(avant).toHaveTextContent("3 janvier 2027Avant le cycleAucuneAucun0");
    expect(jour5).toHaveTextContent("8 janvier 2027Jour 5Bar à pâtesÉquipe A (120) et Équipe B (40)160");
    expect(doublure.periodes).toEqual([{ du: "2027-01-04", au: "2027-01-31" }]);
    expect(await violations(container)).toEqual([]);
  });

  it("garde la période affichée quand la date choisie est vide", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const doublure = menu([HIVER], { calendrier: JOURS });
    rendreRoute(CHEMIN, { menu: doublure });
    await utilisateur.click(await screen.findByRole("button", { name: "Calendrier de Cycle hiver" }));
    await within(modale()).findByRole("table", { name: "28 jours à partir du 4 janvier 2027" });
    await utilisateur.clear(within(modale()).getByLabelText("Premier jour affiché"));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Afficher" }));

    // Assert
    expect(doublure.periodes).toEqual([{ du: "2027-01-04", au: "2027-01-31" }]);
  });

  it("déplace le calendrier à la date choisie", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const doublure = menu([HIVER], { calendrier: JOURS });
    rendreRoute(CHEMIN, { menu: doublure });
    await utilisateur.click(await screen.findByRole("button", { name: "Calendrier de Cycle hiver" }));
    const date = within(modale()).getByLabelText("Premier jour affiché");
    await utilisateur.clear(date);
    await utilisateur.type(date, "2027-02-01");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Afficher" }));

    // Assert
    expect(await within(modale()).findByRole("table", { name: "28 jours à partir du 1 février 2027" })).toBeInTheDocument();
    expect(doublure.periodes.at(-1)).toEqual({ du: "2027-02-01", au: "2027-02-28" });
  });

  it("annonce l'échec de la lecture du calendrier", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: new MenuEnPanne([HIVER], { sites: [CAMP] }) });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Calendrier de Cycle hiver" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Choisissez une période de 1 à 62 jours.");
  });

  it("ferme la modale du calendrier", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu([HIVER]) });
    await utilisateur.click(await screen.findByRole("button", { name: "Calendrier de Cycle hiver" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });
});

/** Choisit le site et le premier jour d'une modale déjà ouverte. */
async function ouvrirCreationSansBouton(utilisateur: ReturnType<typeof userEvent.setup>): Promise<void> {
  const site = within(modale()).getByLabelText("Site");
  await within(site).findByRole("option", { name: "CAMP-NORD — Camp Nord" });
  await utilisateur.selectOptions(site, "CAMP-NORD — Camp Nord");
  await utilisateur.type(within(modale()).getByLabelText("Premier jour"), "2027-04-05");
}
