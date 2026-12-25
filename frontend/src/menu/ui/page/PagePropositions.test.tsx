import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { MenuMemoire, type ContenuMenu } from "../../../test/MenuMemoire";
import { rendreRoute } from "../../../test/rendu";
import { VALIDATION_VIERGE, type ReferenceMenu } from "../../domaine/modele/Composition";
import { LIGNEE_PREMIERE, type Cycle } from "../../domaine/modele/Cycle";
import type { DecisionAPrendre, Proposition } from "../../domaine/modele/Recommandation";

const CHEMIN = "/planification/recommandations";
const SOUPER: ReferenceMenu = { id: "t-souper", code: "SOUPER", libelles: { "fr-CA": "Souper", "en-CA": "Supper" }, estEnVigueur: true };
const HIVER: Cycle = { id: "c-hiver", lignee: LIGNEE_PREMIERE, siteId: "s-camp", nom: "Cycle hiver", dureeJours: 14, debut: "2026-12-06", etat: "BROUILLON",
  exceptions: [], version: 3, validation: VALIDATION_VIERGE, repas: [{ variantes: [], recommandes: [], jour: 3, typeRepasId: "t-souper",
    choix: [{ id: "m-saute", nom: "Sauté", typePlatId: null, estActif: true }] }] };
const COMMUNS: Proposition = { cle: "k-communs", strategie: "ingredients-communs", jour: 3, typeRepasId: "t-souper", date: "2026-12-08",
  remplace: { recetteId: "m-saute", nom: "Sauté" }, propose: { recetteId: "m-poulet", nom: "Poulet à la crème" }, surplusId: null,
  datee: false, gain: 2, facteurs: [{ code: "denreesPartagees", valeur: "3" }, { code: "coutPropose", valeur: "4.25" }] };
const AJOUT: Proposition = { ...COMMUNS, cle: "k-ajout", jour: 4, date: "2026-12-09", remplace: null,
  propose: { recetteId: "m-salade", nom: "Salade" }, facteurs: [{ code: "codeInconnu", valeur: "7" }] };
const REEMPLOI: Proposition = { ...COMMUNS, cle: "k-riz", strategie: "reemploi-surplus", propose: { recetteId: "m-riz", nom: "Riz pilaf" },
  surplusId: "su-riz", datee: true, facteurs: [{ code: "utiliserAuPlusTard", valeur: "2026-12-09" }] };
const TITRE_COMMUNS = "Jour 3 (8 décembre 2026), Souper : « Poulet à la crème » au lieu de « Sauté »";
const TITRE_REEMPLOI = "Jour 3 (8 décembre 2026), Souper : servir le surplus « Riz pilaf » au lieu de « Sauté »";

function avec(...permissions: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, ...permissions];
  return configuration;
}

function menu(contenu: ContenuMenu = {}, cycle: Cycle = HIVER): MenuMemoire {
  return new MenuMemoire([cycle], { references: { typesSite: [], typesRepas: [SOUPER], familles: [], typesPlat: [] }, propositions: [COMMUNS, AJOUT, REEMPLOI],
    introuvables: [{ surplusId: "su-puree", recetteId: "m-puree", nom: "Purée", portions: 12, congelerAvant: "2026-12-09",
      facteurs: [{ code: "repasExamines", valeur: "4" }] }, { surplusId: "su-pain", recetteId: "m-pain", nom: "Pain", portions: 3,
      congelerAvant: null, facteurs: [] }],
    facteursRecommandation: [{ code: "horizonJours", valeur: "14" }], ...contenu });
}

function rendre(memoire: MenuMemoire = menu(), requete = "?cycle=c-hiver", permissions: readonly string[] = ["menu.ecrire"]) {
  return { ...rendreRoute(`${CHEMIN}${requete}`, { menu: memoire, configuration: avec(...permissions) }), memoire };
}

function propositions(): HTMLElement {
  return screen.getByRole("region", { name: "Propositions de changement" });
}

/** Doublure dont chaque décision est refusée comme périmée (la proposition a été décidée ailleurs). */
class MenuPerime extends MenuMemoire {
  override deciderRecommandation(): Promise<number> {
    return Promise.reject(new ErreurApi(409, "menu.recommandation.perimee"));
  }
}

describe("PagePropositions — recommandations expliquées (VF-19 ; EF-26, EF-48, EF-49 ; ADR 0104)", () => {
  it("propose de choisir un cycle, puis affiche ses propositions avec leurs facteurs, conformes", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, routeur } = rendre(menu(), "");
    expect(await screen.findByText("Choisissez un cycle pour afficher ses propositions de changement.")).toBeInTheDocument();
    await within(propositions()).findByRole("option", { name: "Cycle hiver (Brouillon)" });
    await utilisateur.selectOptions(screen.getByLabelText("Cycle de menus"), "c-hiver");
    await utilisateur.clear(screen.getByLabelText("Horizon (jours)"));
    await utilisateur.type(screen.getByLabelText("Horizon (jours)"), "7");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Afficher les propositions" }));

    // Assert
    const carte = await screen.findByRole("region", { name: TITRE_COMMUNS });
    expect(routeur.state.location.search).toBe("?cycle=c-hiver&strategie=ingredients-communs&horizon=7");
    expect(within(carte).getByRole("list")).toHaveTextContent(/Denrées partagées avec le reste du cycle : 3Coût par portion du mets proposé : 4,25\s\$/);
    expect(within(carte).getByRole("button", { name: `Accepter : ${TITRE_COMMUNS}` })).toHaveTextContent("Accepter");
    expect(within(carte).getByRole("button", { name: `Refuser : ${TITRE_COMMUNS}` })).toBeInTheDocument();
    const ajout = screen.getByRole("region", { name: "Jour 4 (9 décembre 2026), Souper : ajouter « Salade »" });
    expect(within(ajout).getByRole("listitem")).toHaveTextContent("codeInconnu : 7");
    expect(propositions()).toHaveTextContent("Cycle Brouillon · version 3 · du 6 décembre 2026 au 19 décembre 2026");
    expect(propositions()).toHaveTextContent("Horizon examiné : 14 jours");
    expect(screen.getByText("Aucune décision n'est encore enregistrée pour ce cycle.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("accepte une proposition : le cycle change, la décision est annoncée, tracée, et la carte disparaît", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { memoire } = rendre();
    const accepter = await screen.findByRole("button", { name: `Accepter : ${TITRE_COMMUNS}` });

    // Act
    await utilisateur.click(accepter);

    // Assert
    expect(await screen.findByText(`Proposition acceptée : ${TITRE_COMMUNS}.`)).toHaveAttribute("role", "status");
    await waitFor(() => expect(screen.queryByRole("region", { name: TITRE_COMMUNS })).not.toBeInTheDocument());
    expect(screen.getByRole("heading", { level: 2, name: "Propositions de changement" })).toHaveFocus();
    expect(memoire.cycle("c-hiver")?.version).toBe(4);
    expect(memoire.decisionsRecues[0]).toEqual<DecisionAPrendre>({ demande: { cycleId: "c-hiver", strategie: "ingredients-communs", date: "",
      horizonJours: "" }, cle: "k-communs", decision: "ACCEPTEE", motif: null, version: 3 });
    const ligne = within(await screen.findByRole("table", { name: "Décisions enregistrées" })).getAllByRole("row")[1];
    expect(ligne).toHaveTextContent("Jour 3, Souper (8 décembre 2026)« Poulet à la crème » au lieu de « Sauté »Ingrédients communsAcceptéemoi");
  });

  it("exige le motif d'un refus, nomme l'erreur, reste conforme, puis trace le refus et rend le focus au titre", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: `Refuser : ${TITRE_COMMUNS}` }));
    const modale = screen.getByRole("dialog", { name: `Refuser : ${TITRE_COMMUNS}` });
    await utilisateur.click(within(modale).getByRole("button", { name: "Refuser la proposition" }));
    expect(await within(modale).findByText("Écrivez le motif du refus, de 1 à 500 caractères.")).toBeInTheDocument();
    expect(within(modale).getByLabelText("Motif (obligatoire)")).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(within(modale).getByLabelText("Motif (obligatoire)"), "Déjà servi la veille");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Refuser la proposition" }));

    // Assert
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(screen.getByText(`Proposition refusée : ${TITRE_COMMUNS}.`)).toBeInTheDocument();
    expect(screen.getByRole("heading", { level: 2, name: "Propositions de changement" })).toHaveFocus();
    const ligne = within(await screen.findByRole("table", { name: "Décisions enregistrées" })).getAllByRole("row")[1];
    expect(ligne).toHaveTextContent("Refusée — motif : Déjà servi la veille");
    await waitFor(() => expect(screen.queryByRole("region", { name: TITRE_COMMUNS })).not.toBeInTheDocument());
  });

  it("rend le focus à « Refuser » quand la modale est fermée sans refus", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    const refuser = await screen.findByRole("button", { name: `Refuser : ${TITRE_COMMUNS}` });
    await utilisateur.click(refuser);

    // Act
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(refuser).toHaveFocus();
  });

  it("cycle approuvé : accepter un changement est indisponible et expliqué, un réemploi daté s'accepte sans modifier le cycle", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { memoire } = rendre(menu({}, { ...HIVER, etat: "APPROUVE" }), "?cycle=c-hiver&strategie=reemploi-surplus");
    const carte = await screen.findByRole("region", { name: TITRE_REEMPLOI });
    expect(carte).toHaveTextContent("Réemploi daté : l'accepter enregistre la décision sans modifier le cycle.");
    expect(carte).toHaveTextContent("À utiliser au plus tard le 9 décembre 2026");

    // Act
    await utilisateur.click(within(carte).getByRole("button", { name: `Accepter : ${TITRE_REEMPLOI}` }));

    // Assert
    expect(await screen.findByText(`Proposition acceptée : ${TITRE_REEMPLOI}.`)).toBeInTheDocument();
    expect(memoire.cycle("c-hiver")?.version).toBe(3);
    const ligne = within(await screen.findByRole("table", { name: "Décisions enregistrées" })).getAllByRole("row")[1];
    expect(ligne).toHaveTextContent("Surplus « Riz pilaf » servi");
  });

  it("liste les surplus sans réemploi avec la suite conseillée", async () => {
    // Act
    rendre(menu({ propositions: [] }), "?cycle=c-hiver&strategie=reemploi-surplus");

    // Assert
    const introuvables = await screen.findByRole("region", { name: "Aucun réemploi trouvé" });
    expect(introuvables).toHaveTextContent("Purée · 12 portions — congeler avant le 9 décembre 2026Repas examinés : 4");
    expect(introuvables).toHaveTextContent(/Pain · 3 portions$/);
    expect(screen.getByText("Aucune recommandation pour ce cycle.")).toBeInTheDocument();
  });

  it("cycle non modifiable : la proposition non datée n'offre que le refus, et le dit", async () => {
    // Act
    rendre(menu({}, { ...HIVER, etat: "EN_VALIDATION" }));

    // Assert
    const carte = await screen.findByRole("region", { name: TITRE_COMMUNS });
    expect(carte).toHaveTextContent("Accepter est indisponible : le cycle est En validation, seul un cycle en brouillon ou retourné se modifie.");
    expect(within(carte).queryByRole("button", { name: /^Accepter/ })).not.toBeInTheDocument();
    expect(within(carte).getByRole("button", { name: `Refuser : ${TITRE_COMMUNS}` })).toBeInTheDocument();
  });

  it("proposition périmée : la carte le dit et « Recalculer » relit les propositions", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const perime = new MenuPerime([HIVER], { references: { typesSite: [], typesRepas: [SOUPER], familles: [], typesPlat: [] }, propositions: [COMMUNS] });
    rendre(perime);
    await utilisateur.click(await screen.findByRole("button", { name: `Accepter : ${TITRE_COMMUNS}` }));
    const alerte = await screen.findByRole("alert");
    expect(alerte).toHaveTextContent("Proposition périméeCette proposition n'est plus proposée");

    // Act
    await utilisateur.click(within(alerte).getByRole("button", { name: "Recalculer" }));

    // Assert
    await waitFor(() => expect(screen.queryByRole("alert")).not.toBeInTheDocument());
    expect(screen.getByRole("region", { name: TITRE_COMMUNS })).toBeInTheDocument();
  });

  it("refus périmé : la modale le dit, « Recalculer » la ferme et relit", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new MenuPerime([HIVER], { propositions: [COMMUNS] }));
    await utilisateur.click(await screen.findByRole("button", { name: /^Refuser : Jour 3/ }));
    const modale = screen.getByRole("dialog");
    await utilisateur.type(within(modale).getByLabelText("Motif (obligatoire)"), "Non");
    await utilisateur.click(within(modale).getByRole("button", { name: "Refuser la proposition" }));

    // Act
    await utilisateur.click(await within(modale).findByRole("button", { name: "Recalculer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("annonce une autre erreur de décision telle quelle", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = menu();
    memoire.deciderRecommandation = () => Promise.reject(new ErreurApi(409, "menu.cycle.non-modifiable"));
    rendre(memoire);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: `Accepter : ${TITRE_COMMUNS}` }));

    // Assert
    const alerte = await screen.findByRole("alert");
    expect(within(alerte).queryByRole("button", { name: "Recalculer" })).not.toBeInTheDocument();
  });

  it("n'offre aucune décision sans `menu.ecrire`", async () => {
    // Act
    rendre(menu(), "?cycle=c-hiver", []);

    // Assert
    const carte = await screen.findByRole("region", { name: TITRE_COMMUNS });
    expect(within(carte).queryByRole("button")).not.toBeInTheDocument();
  });

  it("annonce un calcul trop vaste", async () => {
    // Arrange
    const trop = menu({ panneRecommandations: new ErreurApi(422, "menu.recommandation.trop-vaste") });

    // Act
    rendre(trop);

    // Assert
    expect(await screen.findByText(/Le calcul est trop vaste/)).toBeInTheDocument();
  });

  it("nomme l'horizon refusé sous son champ", async () => {
    // Act
    rendre(menu(), "?cycle=c-hiver&horizon=40");

    // Assert
    expect(await screen.findByText("L'horizon doit être un nombre entier de 1 à 28 jours.")).toBeInTheDocument();
    expect(screen.getByLabelText("Horizon (jours)")).toHaveAttribute("aria-invalid", "true");
  });

  it("dit l'absence de recommandation", async () => {
    // Act
    rendre(menu({ propositions: [], facteursRecommandation: [] }));

    // Assert
    expect(await screen.findByText("Aucune recommandation pour ce cycle.")).toBeInTheDocument();
    expect(screen.queryByRole("heading", { name: "Facteurs de l'analyse" })).not.toBeInTheDocument();
  });

  it("annonce l'échec de la lecture des décisions", async () => {
    // Arrange
    const memoire = menu();
    memoire.listerDecisions = () => Promise.reject(new ErreurApi(503, "commun.indisponible"));

    // Act
    rendre(memoire);

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });

  it("pagine les décisions et nomme un mets inconnu du cycle", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const decisions = Array.from({ length: 11 }, (_valeur, rang) => ({ id: `d${String(rang)}`, strategie: "mets-apprecies",
      decision: "REFUSEE" as const, jour: 1, typeRepasId: "t-souper", date: "2026-12-06", remplaceId: null, remplaceNom: null,
      proposeId: `inconnu-${String(rang)}`, proposeNom: null,
      surplusId: null, motif: null, facteurs: [], versionCycle: 3, decidePar: "julie", decideLe: "2026-12-06T14:00:00Z" }));
    rendre(menu({ decisions }));
    await screen.findByRole("table", { name: "Décisions enregistrées" });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    const tableau = await screen.findByRole("table", { name: "Décisions enregistrées" });
    await waitFor(() => expect(within(tableau).getAllByRole("row")).toHaveLength(2));
    expect(within(tableau).getAllByRole("row")[1]).toHaveTextContent("Ajout de « mets non nommé »Mets appréciés");
  });

  it("ne montre aucune proposition sans `menu.lire`", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();
    configuration.permissions = TOUTES_PERMISSIONS.filter((permission) => permission !== "menu.lire");

    // Act
    rendreRoute(`${CHEMIN}?cycle=c-hiver`, { menu: menu(), configuration });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Recommandations" })).toBeInTheDocument();
    expect(screen.queryByRole("region", { name: "Propositions de changement" })).not.toBeInTheDocument();
  });
});
