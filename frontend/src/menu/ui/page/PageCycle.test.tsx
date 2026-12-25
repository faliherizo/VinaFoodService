import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import {
  VALIDATION_VIERGE, type Controles, type CoutPrevisionnel, type MetsClasse, type ReferenceMenu, type ReferencesMenu,
} from "../../domaine/modele/Composition";
import { LIGNEE_PREMIERE, type Cycle, type Site } from "../../domaine/modele/Cycle";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { MenuMemoire, type ContenuMenu } from "../../../test/MenuMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/planification/cycles/c-hiver";
const CAMP: Site = { id: "s-camp", code: "CAMP-NORD", nom: "Camp Nord", estActif: true };
const DINER: ReferenceMenu = { id: "t-diner", code: "DINER", libelles: { "fr-CA": "Dîner", "en-CA": "Lunch" }, estEnVigueur: true };
const SOUPER: ReferenceMenu = { id: "t-souper", code: "SOUPER", libelles: { "fr-CA": "Souper", "en-CA": "Supper" }, estEnVigueur: true };
const PLAT: ReferenceMenu = { id: "tp-plat", code: "PLAT", libelles: { "fr-CA": "Plat principal" }, estEnVigueur: true };
const REFERENCES: ReferencesMenu = { typesSite: [], typesRepas: [DINER, SOUPER], typesPlat: [PLAT],
  familles: [{ id: "f-volaille", code: "VOLAILLE", libelles: { "fr-CA": "Volaille" }, estEnVigueur: true }] };
const METS: readonly MetsClasse[] = [
  { id: "m-pate", nom: "Pâté chinois", typePlatId: "tp-plat", familles: [], version: 0 },
  { id: "m-soupe", nom: "Soupe aux pois", typePlatId: null, familles: [], version: 0 },
  { id: "m-tarte", nom: "Tarte au sucre", typePlatId: null, familles: ["f-volaille"], version: 1 },
];
const HIVER: Cycle = { id: "c-hiver", lignee: LIGNEE_PREMIERE, siteId: "s-camp", nom: "Cycle hiver", dureeJours: 14, debut: "2027-01-04", etat: "BROUILLON",
  exceptions: [{ jour: 3, journeeThematiqueId: "j-bar" }], version: 2, validation: VALIDATION_VIERGE, repas: [
    { variantes: [], recommandes: [], jour: 1, typeRepasId: "t-diner", choix: [
      { id: "m-pate", nom: "Pâté chinois", typePlatId: "tp-plat", estActif: true },
      { id: "m-soupe", nom: "Soupe aux pois", typePlatId: null, estActif: true }] },
    { variantes: [], recommandes: [], jour: 2, typeRepasId: "t-souper", choix: [{ id: "m-ancien", nom: null, typePlatId: null, estActif: false }] },
    { variantes: [], recommandes: [], jour: 9, typeRepasId: "t-souper", choix: [{ id: "m-tarte", nom: "Tarte au sucre", typePlatId: null, estActif: true }] }] };
const SOUMIS: Cycle = { ...HIVER, etat: "EN_VALIDATION", validation: { ...VALIDATION_VIERGE, soumisPar: "Alex Morin", soumisLe: "2026-12-04T14:00:00Z" } };
const CONTROLES: Controles = { date: "2026-12-05", reglesFigeesLe: null, estBloquant: false, regles: [
  { regleId: "r1", strategie: "non-redondance", severite: "AVERTISSEMENT", statut: "NON_CONFORME",
    violations: [{ jour: 9, typeRepasId: "t-souper", mets: ["m-tarte"], facteurs: [{ code: "famille", valeur: "f-volaille" }] }], facteurs: [] },
  { regleId: "r2", strategie: "repetition", severite: "BLOQUANTE", statut: "CONFORME", violations: [], facteurs: [] }] };
/** Équilibre de coût conforme qui nomme ses mets non classés ; harmonie dont la stratégie n'est plus offerte, bloquante. */
const CONTROLES_EXPLIQUES: Controles = { date: "2026-12-05", reglesFigeesLe: null, estBloquant: true, regles: [
  { regleId: "r3", strategie: "equilibre-cout", severite: "AVERTISSEMENT", statut: "CONFORME", violations: [],
    facteurs: [{ code: "nonClasses", valeur: "2" }, { code: "metsNonClasse", valeur: "m-tarte" }, { code: "metsNonClasse", valeur: "m-ancien" }] },
  { regleId: "r4", strategie: "harmonie", severite: "BLOQUANTE", statut: "STRATEGIE_INDISPONIBLE", violations: [], facteurs: [] }] };
const COUT: CoutPrevisionnel = { facteurs: { strategie: "parts-egales", repasParPopularite: 0, repasPartsEgales: 2 }, date: "2026-12-05", regle: "parts-egales", cout: 15.5, estPartiel: true, moyenneParJour: 7.75,
  jours: [{ jour: 1, cout: 8, estPartiel: false, repas: [] }, { jour: 9, cout: 7.5, estPartiel: true, repas: [] }], metsIncomplets: ["m-tarte", "m-ancien"] };
const CONFLIT = new ErreurApi(409, "commun.conflit.modification-concurrente", [], { auteur: "Camille Roy", modifieLe: "2026-12-04T15:30:00Z" });

function avec(...permissions: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, ...permissions];
  return configuration;
}

function menu(cycle: Cycle = HIVER, contenu: ContenuMenu = {}): MenuMemoire {
  return new MenuMemoire([cycle], { sites: [CAMP], references: REFERENCES, mets: METS, controles: CONTROLES, cout: COUT, ...contenu });
}

/** Doublure dont les écritures sur le cycle répondent par un conflit de version. */
class MenuEnConflit extends MenuMemoire {
  override composerRepas(): Promise<void> {
    return Promise.reject(CONFLIT);
  }

  override soumettreCycle(): Promise<void> {
    return Promise.reject(CONFLIT);
  }
}

/** Doublure dont les lectures des référentiels et des contrôles échouent. */
class MenuEnPanne extends MenuMemoire {
  override lireReferences(): Promise<ReferencesMenu> {
    return Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
  }

  override lireControles(): Promise<Controles> {
    return Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
  }
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

function largeur(pixels: number): void {
  Object.defineProperty(window, "innerWidth", { configurable: true, value: pixels });
}

afterEach(() => largeur(1024));

type Utilisateur = ReturnType<typeof userEvent.setup>;

/** Compose le dîner du jour 2 (Pâté chinois, puis Soupe aux pois montée en tête) avec un motif, sans l'enregistrer. */
async function composerDinerDuJour2(utilisateur: Utilisateur): Promise<void> {
  await utilisateur.click(await screen.findByRole("button", { name: "Composer : Dîner, jour 2" }));
  await utilisateur.click(await within(modale()).findByRole("button", { name: "Ajouter Pâté chinois" }));
  await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter Soupe aux pois" }));
  await utilisateur.click(within(modale()).getByRole("button", { name: "Monter Soupe aux pois" }));
  await utilisateur.type(within(modale()).getByLabelText("Motif de la modification"), "Livraison manquée");
}

describe("PageCycle", () => {
  it("affiche la grille de la semaine, l'exception, l'état, les contrôles expliqués et le coût partiel", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.ecrire", "cout.lire") });

    // Assert
    const grille = await screen.findByRole("table", { name: "Jours 1 à 7 sur 14" });
    expect(screen.getByRole("heading", { level: 1, name: "Cycle hiver" })).toBeInTheDocument();
    expect(screen.getByText(/Camp Nord · 14 jours · premier jour : .* · version 2/)).toBeInTheDocument();
    expect(screen.getByText("Brouillon")).toBeInTheDocument();
    expect(within(grille).getByRole("columnheader", { name: /^Jour 3\s*Exception$/ })).toBeInTheDocument();
    expect(within(grille).getByRole("row", { name: /^Dîner/ })).toHaveTextContent("Pâté chinoisSoupe aux pois");
    expect(within(grille).getByRole("row", { name: /^Souper/ })).toHaveTextContent("Mets sans version active");
    const controles = await screen.findByRole("region", { name: "Contrôles du cycle" });
    expect(controles).toHaveTextContent("Non-redondanceAvertissement");
    expect(controles).toHaveTextContent("RépétitionConforme");
    expect(controles).toHaveTextContent("Jour 9, SouperMets en cause : Tarte au sucreFamille partagée : Volaille");
    expect(controles).toHaveTextContent("Aucune règle bloquante n'est violée.");
    const cout = await screen.findByRole("region", { name: "Coût prévisionnel" });
    expect(cout).toHaveTextContent(/Coût du cycle par convive\s*au moins 15,50\s\$/);
    expect(cout).toHaveTextContent("Mets sans coût complet : Tarte au sucre et Mets sans version active");
    expect(within(cout).getByRole("row", { name: /Jour 1/ })).toHaveTextContent(/8,00\s\$/);
    expect(await violations(container)).toEqual([]);
  });

  it("dit d'une règle conforme ses mets non classés et d'une règle dont la stratégie n'est plus offerte qu'elle n'est pas évaluée", async () => {
    // Arrange
    const doublure = menu(HIVER, { controles: CONTROLES_EXPLIQUES });

    // Act
    const { container } = rendreRoute(CHEMIN, { menu: doublure, configuration: avec("menu.ecrire") });

    // Assert
    const controles = await screen.findByRole("region", { name: "Contrôles du cycle" });
    expect(await within(controles).findByText("Mets sans intervalle de coût (non comptés) : 2")).toBeInTheDocument();
    expect(within(controles).getByText("Mets sans intervalle de coût : Tarte au sucre")).toBeInTheDocument();
    expect(within(controles).getByText("Mets sans intervalle de coût : Mets sans version active")).toBeInTheDocument();
    expect(controles).toHaveTextContent("HarmonieStratégie indisponible : règle non évaluée");
    expect(await violations(container)).toEqual([]);
  });

  it("mène d'une violation au repas en cause : la fenêtre change et la cellule reçoit le focus", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.ecrire") });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Aller au jour 9, Souper" }));

    // Assert
    expect(await screen.findByRole("table", { name: "Jours 8 à 14 sur 14" })).toBeInTheDocument();
    expect(document.activeElement?.id).toBe("repas-9-t-souper");
    expect(document.activeElement).toHaveTextContent("Non conformeTarte au sucre");
  });

  it("désactive « Jours précédents » sur la première semaine du cycle", async () => {
    // Act
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec() });

    // Assert
    expect(await screen.findByRole("button", { name: "Jours précédents" })).toBeDisabled();
  });

  it("passe aux jours suivants et désactive « Jours suivants » à la borne du cycle", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec() });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Jours suivants" }));

    // Assert
    expect(await screen.findByRole("table", { name: "Jours 8 à 14 sur 14" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Jours suivants" })).toBeDisabled();
  });

  it("revient aux jours précédents", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec() });
    await utilisateur.click(await screen.findByRole("button", { name: "Jours suivants" }));
    await screen.findByRole("table", { name: "Jours 8 à 14 sur 14" });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Jours précédents" }));

    // Assert
    expect(await screen.findByRole("table", { name: "Jours 1 à 7 sur 14" })).toBeInTheDocument();
  });

  it("n'affiche qu'un jour à la fois sur téléphone", async () => {
    // Arrange
    largeur(390);

    // Act
    const { container } = rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.ecrire") });

    // Assert
    expect(await screen.findByRole("table", { name: "Jours 1 à 1 sur 14" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Jour suivant" })).toBeEnabled();
    expect(await violations(container)).toEqual([]);
  });

  it("dit qu'enregistrer un repas sans mets l'efface", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.ecrire") });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Composer : Dîner, jour 2" }));

    // Assert
    expect(within(modale()).getByText("Aucun mets n'est choisi : enregistrer efface ce repas.")).toBeInTheDocument();
  });

  it("ne propose plus d'ajouter un mets déjà choisi", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.ecrire") });
    await utilisateur.click(await screen.findByRole("button", { name: "Composer : Dîner, jour 2" }));
    const ajout = await within(modale()).findByRole("button", { name: "Ajouter Pâté chinois" });

    // Act
    await utilisateur.click(ajout);

    // Assert
    expect(within(modale()).getByRole("button", { name: "Ajouter Pâté chinois" })).toBeDisabled();
  });

  it("monte un choix dans l'ordre servi, sans violation d'accessibilité dans la modale", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.ecrire") });
    await utilisateur.click(await screen.findByRole("button", { name: "Composer : Dîner, jour 2" }));
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Ajouter Pâté chinois" }));
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter Soupe aux pois" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Monter Soupe aux pois" }));

    // Assert
    expect(within(modale()).getByRole("list", { name: "Mets du repas" })).toHaveTextContent(/^Soupe aux pois.*Pâté chinois/);
    expect(await violations(container)).toEqual([]);
  });

  it("enregistre le repas composé dans l'ordre servi et ferme la modale", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const doublure = menu();
    rendreRoute(CHEMIN, { menu: doublure, configuration: avec("menu.ecrire") });
    await composerDinerDuJour2(utilisateur);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le repas" }));

    // Assert
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(doublure.cycle("c-hiver")?.repas.find((repas) => repas.jour === 2 && repas.typeRepasId === "t-diner")?.choix.map((mets) => mets.id)).toEqual(["m-soupe", "m-pate"]);
  });

  it("trace dans l'historique le motif, l'avant et l'après d'un repas composé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.ecrire") });
    await composerDinerDuJour2(utilisateur);
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le repas" }));
    await screen.findByText(/version 3$/);

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Historique des modifications" }));

    // Assert
    expect(await within(modale()).findByText("Motif : Livraison manquée")).toBeInTheDocument();
    expect(within(modale()).getByText("Avant : aucun mets")).toBeInTheDocument();
    expect(within(modale()).getByText("Après : Soupe aux pois et Pâté chinois")).toBeInTheDocument();
  });

  it("descend un choix et filtre le bottin par type de plat", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.ecrire") });
    await utilisateur.click(await screen.findByRole("button", { name: "Composer : Dîner, jour 1" }));

    await utilisateur.click(within(modale()).getByRole("button", { name: "Descendre Pâté chinois" }));

    // Act
    await utilisateur.selectOptions(within(modale()).getByLabelText("Type de plat"), "Plat principal");

    // Assert
    expect(within(modale()).getByRole("list", { name: "Mets du repas" })).toHaveTextContent(/^Soupe aux pois.*Pâté chinois/);
    expect(await within(modale()).findByRole("button", { name: "Ajouter Pâté chinois" })).toBeDisabled();
    expect(within(modale()).queryByRole("button", { name: "Ajouter Tarte au sucre" })).not.toBeInTheDocument();
  });

  it("ne propose plus de mets au-delà de 8 choix", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const huit = Array.from({ length: 8 }, (_, rang) => ({ id: `m-${String(rang)}`, nom: `Mets ${String(rang)}`, typePlatId: null, estActif: true }));
    rendreRoute(CHEMIN, { menu: menu({ ...HIVER, repas: [{ variantes: [], recommandes: [], jour: 4, typeRepasId: "t-diner", choix: huit }] }), configuration: avec("menu.ecrire") });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Composer : Dîner, jour 4" }));

    // Assert
    expect(within(modale()).getByText("Ce repas offre déjà 8 mets : retirez-en un pour en ajouter un autre.")).toBeInTheDocument();
    expect(await within(modale()).findByRole("button", { name: "Ajouter Tarte au sucre" })).toBeDisabled();
  });

  it("nomme sous le choix un mets sans version active, sans violation d'accessibilité", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.ecrire") });
    await utilisateur.click(await screen.findByRole("button", { name: "Composer : Souper, jour 2" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le repas" }));

    // Assert
    expect(await within(modale()).findByText("Ce mets n'a plus de version active au bottin : retirez-le.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("enregistre le repas une fois le mets sans version active retiré", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const doublure = menu();
    rendreRoute(CHEMIN, { menu: doublure, configuration: avec("menu.ecrire") });
    await utilisateur.click(await screen.findByRole("button", { name: "Composer : Souper, jour 2" }));
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le repas" }));
    await within(modale()).findByText("Ce mets n'a plus de version active au bottin : retirez-le.");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retirer Mets sans version active" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le repas" }));

    // Assert
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(doublure.cycle("c-hiver")?.repas.some((repas) => repas.jour === 2)).toBe(false);
  });

  it("annonce un conflit de version au choix du repas sans fermer la modale", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { menu: new MenuEnConflit([HIVER], { sites: [CAMP], references: REFERENCES, mets: METS }),
      configuration: avec("menu.ecrire") });
    await utilisateur.click(await screen.findByRole("button", { name: "Composer : Dîner, jour 1" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le repas" }));

    // Assert
    expect(await within(modale()).findByText(/Camille Roy a enregistré une autre version/)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("recharge la version courante du repas après un conflit", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: new MenuEnConflit([HIVER], { sites: [CAMP], references: REFERENCES, mets: METS }), configuration: avec("menu.ecrire") });
    await utilisateur.click(await screen.findByRole("button", { name: "Composer : Dîner, jour 1" }));
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le repas" }));
    await within(modale()).findByText(/Camille Roy a enregistré une autre version/);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Recharger la version courante" }));

    // Assert
    expect(within(modale()).queryByText(/Camille Roy/)).not.toBeInTheDocument();
    expect(within(modale()).getByRole("list", { name: "Mets du repas" })).toHaveTextContent("Pâté chinois");
  });

  it("soumet le brouillon : l'état passe en validation et la grille se fige", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.ecrire") });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Soumettre à la validation" }));

    // Assert
    expect(await screen.findByText("En validation")).toBeInTheDocument();
    expect(screen.getByText("Soumis par moi.")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /^Composer/ })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Soumettre à la validation" })).not.toBeInTheDocument();
  });

  it.each([
    ["une règle bloquante violée", { ...HIVER }, { controles: { ...CONTROLES, estBloquant: true } },
      "Le cycle viole au moins une règle bloquante : corrigez les repas signalés dans les contrôles."],
    ["aucun repas composé", { ...HIVER, repas: [] }, {}, "Composez au moins un repas avant de soumettre le cycle."],
  ])("refuse la soumission avec %s", async (_cas, cycle, contenu, message) => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { menu: menu(cycle, contenu), configuration: avec("menu.ecrire") });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Soumettre à la validation" }));

    // Assert
    expect(await screen.findByText(message)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("annonce un conflit de version à la soumission, puis relit le cycle", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: new MenuEnConflit([HIVER], { sites: [CAMP], references: REFERENCES }), configuration: avec("menu.ecrire") });
    await utilisateur.click(await screen.findByRole("button", { name: "Soumettre à la validation" }));

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Recharger la version courante" }));

    // Assert
    expect(screen.queryByText(/Camille Roy/)).not.toBeInTheDocument();
  });

  it("nomme la personne qui a soumis le cycle", async () => {
    // Act
    rendreRoute(CHEMIN, { menu: menu(SOUMIS), configuration: avec("menu.valider") });

    // Assert
    expect(await screen.findByText("Soumis par Alex Morin.")).toBeInTheDocument();
  });

  it("approuve un cycle soumis par une autre personne", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(SOUMIS), configuration: avec("menu.valider") });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Approuver le cycle" }));

    // Assert
    expect(await screen.findByText("Approuvé")).toBeInTheDocument();
    expect(screen.getByText("Décidé par moi.")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Approuver le cycle" })).not.toBeInTheDocument();
  });

  it("refuse que la personne qui a soumis le cycle le décide", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const parMoi: Cycle = { ...SOUMIS, validation: { ...SOUMIS.validation, soumisPar: "moi" } };
    rendreRoute(CHEMIN, { menu: menu(parMoi), configuration: avec("menu.valider") });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Approuver le cycle" }));

    // Assert
    expect(await screen.findByText("Une autre personne que celle qui a soumis le cycle doit l'approuver ou le retourner.")).toBeInTheDocument();
  });

  it("exige un commentaire pour retourner le cycle, en nommant le champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { menu: menu(SOUMIS), configuration: avec("menu.valider") });
    await utilisateur.click(await screen.findByRole("button", { name: "Retourner avec commentaires" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retourner le cycle" }));

    // Assert
    expect(await within(modale()).findByText("Saisissez un commentaire de 1 à 2 000 caractères.")).toBeInTheDocument();
    expect(within(modale()).getByLabelText("Commentaire")).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
  });

  it("retourne le cycle avec un commentaire et affiche celui-ci", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(SOUMIS), configuration: avec("menu.valider") });
    await utilisateur.click(await screen.findByRole("button", { name: "Retourner avec commentaires" }));
    await utilisateur.type(within(modale()).getByLabelText("Commentaire"), "Trop de porc au souper du jour 9.");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retourner le cycle" }));

    // Assert
    expect(await screen.findByText("Retourné")).toBeInTheDocument();
    expect(screen.getByText("Commentaire de la gestion de contrats")).toBeInTheDocument();
    expect(screen.getByText("Trop de porc au souper du jour 9.")).toBeInTheDocument();
  });

  it("annonce hors du champ un retour refusé pour une autre raison", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu({ ...SOUMIS, validation: { ...SOUMIS.validation, soumisPar: "moi" } }), configuration: avec("menu.valider") });
    await utilisateur.click(await screen.findByRole("button", { name: "Retourner avec commentaires" }));
    await utilisateur.type(within(modale()).getByLabelText("Commentaire"), "À revoir.");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retourner le cycle" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Une autre personne que celle qui a soumis le cycle");
  });

  it("lit l'historique : un mets qui n'est plus servi est dit retiré du cycle", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const contenu: ContenuMenu = { modifications: [{ variantesAvant: [], variantesApres: [], recommandesEcartes: [], auteurNom: null, jour: 1, typeRepasId: "t-diner", avant: ["m-disparu"], apres: ["m-pate", "m-soupe"],
      motif: null, auteur: "Alex Morin", le: "2026-12-04T14:00:00Z" }] };
    const { container } = rendreRoute(CHEMIN, { menu: menu(HIVER, contenu), configuration: avec() });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Historique des modifications" }));

    // Assert
    expect(await within(modale()).findByText("Jour 1, Dîner")).toBeInTheDocument();
    expect(within(modale()).getByText("Avant : mets retiré du cycle")).toBeInTheDocument();
    expect(within(modale()).getByText("Après : Pâté chinois et Soupe aux pois")).toBeInTheDocument();
    expect(within(modale()).getByText(/^Par Alex Morin, le /)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("dit dans l'historique qu'aucun repas n'a été modifié", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec() });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Historique des modifications" }));

    // Assert
    expect(await within(modale()).findByText("Aucun repas n'a encore été modifié.")).toBeInTheDocument();
  });

  it("ferme l'historique", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec() });
    await utilisateur.click(await screen.findByRole("button", { name: "Historique des modifications" }));
    await within(modale()).findByText("Aucun repas n'a encore été modifié.");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("présente la grille en lecture, sans coût, à qui ne peut ni écrire ni lire les coûts", async () => {
    // Act
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec() });

    // Assert
    expect(await screen.findByRole("table", { name: "Jours 1 à 7 sur 14" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /^Composer/ })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Soumettre à la validation" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Approuver le cycle" })).not.toBeInTheDocument();
    expect(screen.queryByRole("region", { name: "Coût prévisionnel" })).not.toBeInTheDocument();
  });

  it("annonce le refus du coût prévisionnel d'un site hors de la portée", async () => {
    // Act
    rendreRoute(CHEMIN, { menu: new MenuMemoire([HIVER], { sites: [CAMP], references: REFERENCES }), configuration: avec("cout.lire") });

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Ce cycle de menus est introuvable.");
    expect(await screen.findByText("Aucune règle active : rien n'est contrôlé.")).toBeInTheDocument();
  });

  it("annonce l'échec de la lecture des référentiels et des contrôles", async () => {
    // Act
    rendreRoute(CHEMIN, { menu: new MenuEnPanne([HIVER], { sites: [CAMP] }), configuration: avec() });

    // Assert
    expect(await screen.findAllByText("Vous n'avez pas la permission pour cette action.")).toHaveLength(2);
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
  });

  it("explique l'absence de type de repas désigné", async () => {
    // Act
    rendreRoute(CHEMIN, { menu: menu(HIVER, { references: { typesSite: [], typesRepas: [], familles: [], typesPlat: [] } }), configuration: avec() });

    // Assert
    expect(await screen.findByText(/Aucun type de repas n'est disponible/)).toBeInTheDocument();
  });

  it("annonce un cycle introuvable", async () => {
    // Act
    rendreRoute("/planification/cycles/inconnu", { menu: menu(), configuration: avec() });

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Ce cycle de menus est introuvable.");
    expect(screen.getByRole("heading", { level: 1, name: "Cycle de menus" })).toBeInTheDocument();
  });

  it("s'affiche en anglais", async () => {
    // Act
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.ecrire"), langue: "en-CA" });

    // Assert
    expect(await screen.findByRole("button", { name: "Submit for approval" })).toBeInTheDocument();
    expect(await screen.findByRole("heading", { name: "Cycle checks" })).toBeInTheDocument();
    expect(await screen.findByRole("button", { name: "Compose: Lunch, day 2" })).toBeInTheDocument();
  });
});
