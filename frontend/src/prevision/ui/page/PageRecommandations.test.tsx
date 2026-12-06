import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { PresencesMemoire, type DonneesPresences } from "../../../test/PresencesMemoire";
import { PrevisionMemoire } from "../../../test/PrevisionMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { Site } from "../../domaine/modele/Contingent";
import type { DemandePopularite, Popularite, PopulariteSite } from "../../domaine/modele/Popularite";
import type { TypesPrevision } from "../../domaine/modele/Prevision";

const CHEMIN = "/planification/recommandations";
const CAMP: Site = { id: "s-camp", code: "CAMP-NORD", nom: "Camp Nord", estActif: true };
const TYPES: TypesPrevision = {
  repas: [{ id: "r-diner", code: "DINER", libelles: { "fr-CA": "Dîner", "en-CA": "Lunch" }, estEnVigueur: true }],
  travaux: [], evenements: [],
};
const PLATS = [{ id: "p-grill", code: "GRILLADE", libelles: { "fr-CA": "Grillade", "en-CA": "Grill" }, estEnVigueur: true },
  { id: "p-sante", code: "SANTE", libelles: { "fr-CA": "Santé", "en-CA": "Healthy" }, estEnVigueur: true },
  { id: "p-cass", code: "CASSEROLE", libelles: { "fr-CA": "Casserole" }, estEnVigueur: true }];
const ESTIMEE: Popularite = { jour: "2026-12-05", typeRepasId: "r-diner", typesPlat: ["p-grill", "p-sante"], strategie: "parts-observees",
  estimee: true, repli: false, observations: 24,
  parts: [{ typePlatId: "p-grill", pourcentage: 61.8, minimum: 55.2, maximum: 68.4 },
    { typePlatId: "p-sante", pourcentage: 38.2, minimum: 31.6, maximum: 44.8 }],
  facteurs: [{ source: "AUTRES_CHOIX", retenu: true, valeurs: ["p-grill", "p-sante"] }, { source: "SITE", retenu: true, valeurs: ["s-camp"] },
    { source: "SAISON", retenu: true, valeurs: ["10-21", "01-19"] }, { source: "CONTINGENT", retenu: true, valeurs: ["Équipe A"] },
    { source: "CEDULE", retenu: true, valeurs: ["14-7"] }, { source: "HISTORIQUE", retenu: true, valeurs: ["2025-12-05", "2026-12-04"] },
    { source: "OBSERVATIONS", retenu: true, valeurs: ["24"] }] };
const CONFIGURATIONS = [{ typesPlat: ["p-grill", "p-sante"], observations: 24 }, { typesPlat: ["p-cass"], observations: 1 }];

function reponse(popularite: Popularite | null, autres: Partial<PopulariteSite> = {}): PopulariteSite {
  return { strategie: "parts-observees", version: 2, typesPlatDesignes: true, typesPlat: PLATS, configurations: CONFIGURATIONS, popularite,
    ...autres };
}

/** Rend l'estimation pour la configuration la plus observée, une non estimée pour la casserole seule. */
function selon(demande: DemandePopularite): PopulariteSite {
  if (demande.typesPlat.join() === "p-cass") {
    return reponse({ ...ESTIMEE, typesPlat: ["p-cass"], estimee: false, repli: true, observations: 1, parts: [],
      facteurs: [{ source: "CONTINGENT", retenu: false, valeurs: ["Équipe A"] }, { source: "SAISON", retenu: false, valeurs: ["10-21", "01-19"] },
        { source: "OBSERVATIONS", retenu: true, valeurs: ["1"] }] });
  }
  return reponse(ESTIMEE);
}

function configuration(...permissions: readonly string[]): ConfigurationMemoire {
  const memoire = new ConfigurationMemoire();
  memoire.permissions = [...TOUTES_PERMISSIONS, "prevision.lire", ...permissions];
  return memoire;
}

function rendre(donnees: DonneesPresences = { types: TYPES, popularite: selon }, permissions: readonly string[] = ["prevision.parametrer"],
  langue?: string) {
  const presences = new PresencesMemoire(donnees);
  const rendu = rendreRoute(CHEMIN, { presences, prevision: new PrevisionMemoire([], [CAMP]), configuration: configuration(...permissions),
    ...(langue === undefined ? {} : { langue }) });
  return { ...rendu, presences };
}

type Utilisateur = ReturnType<typeof userEvent.setup>;

interface Libelles {
  readonly site: string;
  readonly repas: string;
  readonly diner: string;
  readonly afficher: string;
}

const FRANCAIS: Libelles = { site: "Site", repas: "Repas", diner: "Dîner", afficher: "Afficher la popularité" };

async function choisirLeDinerDuCamp(utilisateur: Utilisateur, libelles: Libelles = FRANCAIS): Promise<void> {
  await screen.findByRole("option", { name: "CAMP-NORD — Camp Nord" });
  await screen.findByRole("option", { name: libelles.diner });
  await utilisateur.selectOptions(screen.getByLabelText(libelles.site), "s-camp");
  await utilisateur.selectOptions(screen.getByLabelText(libelles.repas), "r-diner");
  await utilisateur.click(screen.getByRole("button", { name: libelles.afficher }));
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

describe("PageRecommandations", () => {
  it("invite à choisir un site et un repas, sans rien demander", async () => {
    // Act
    const { container, presences } = rendre();

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Recommandations" })).toBeInTheDocument();
    expect(screen.getByText("Choisissez un site et un repas pour afficher la popularité relative de ses plats.")).toBeInTheDocument();
    expect(presences.demandesPopularite).toEqual([]);
    expect(await violations(container)).toEqual([]);
  });

  it("affiche la popularité relative : parts et intervalles écrits, stratégie, facteurs retenus", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, presences } = rendre();

    // Act
    await choisirLeDinerDuCamp(utilisateur);

    // Assert
    const carte = await screen.findByRole("region", { name: "Popularité relative — Dîner" });
    expect(carte).toHaveTextContent("Stratégie : Parts observées · 24 services observés retenus · version 2 des paramètres");
    expect(within(carte).getByRole("figure")).toHaveTextContent(
      /Part prévue de chaque type de plat\s*Grillade\s*61,8\s%\s\(de 55,2\s%\sà 68,4\s%\)Santé\s*38,2\s%/);
    expect(carte).toHaveTextContent("Autres choix offerts au même repas : Grillade et Santé");
    expect(carte).toHaveTextContent("Saison : du 21 octobre au 19 janvier, chaque année de l'historique");
    expect(carte).toHaveTextContent("Contingents présents : Équipe A");
    expect(carte).toHaveTextContent("Cédules en vigueur : 14-7");
    expect(carte).toHaveTextContent("Services observés retenus : 24");
    expect(presences.demandesPopularite.at(-1)).toEqual({ siteId: "s-camp", typeRepasId: "r-diner", jour: expect.any(String) as string,
      typesPlat: [] });
    expect(await violations(container)).toEqual([]);
  });

  it("compare une autre configuration observée, non estimée : le repli et les critères relâchés sont écrits", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, presences } = rendre();
    await choisirLeDinerDuCamp(utilisateur);
    await screen.findByRole("option", { name: "Casserole (1 service observé)" });
    await utilisateur.selectOptions(screen.getByLabelText("Choix offerts ensemble"), "p-cass");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Afficher la popularité" }));

    // Assert
    const carte = await screen.findByText(/Trop peu d'observations pour estimer/);
    expect(carte).toBeInTheDocument();
    expect(screen.getByText("Contingents non retenus faute d'observations : Équipe A")).toBeInTheDocument();
    expect(screen.getByText(/Saison non retenue faute d'observations/)).toBeInTheDocument();
    expect(screen.queryByRole("figure")).not.toBeInTheDocument();
    expect(presences.demandesPopularite.at(-1)?.typesPlat).toEqual(["p-cass"]);
    expect(await violations(container)).toEqual([]);
  });

  it("annonce un repli estimé, et revient à la configuration la plus observée quand le repas change", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { presences } = rendre({ types: TYPES, popularite: () => reponse({ ...ESTIMEE, repli: true }) });
    await choisirLeDinerDuCamp(utilisateur);
    await screen.findByText(/la stratégie en a relâché/);
    await utilisateur.selectOptions(screen.getByLabelText("Choix offerts ensemble"), "p-cass");
    await utilisateur.selectOptions(screen.getByLabelText("Repas"), "");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Afficher la popularité" }));

    // Assert
    expect(await screen.findByText("Choisissez un site et un repas pour afficher la popularité relative de ses plats.")).toBeInTheDocument();
    expect(presences.demandesPopularite.every((demande) => demande.typesPlat.length === 0)).toBe(true);
  });

  it("dit qu'aucun service n'est observé et que les types de plat ne sont pas désignés", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre({ types: TYPES, popularite: () => reponse(null, { typesPlatDesignes: false, configurations: [] }) });

    // Act
    await choisirLeDinerDuCamp(utilisateur);

    // Assert
    expect(await screen.findByText(/Aucun service de ce repas n'est observé sur ce site/)).toBeInTheDocument();
    expect(screen.getByText(/Aucun catalogue de types de plat n'est désigné/)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("annonce un site introuvable", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { presences } = rendre();
    presences.pannePopularite = new ErreurApi(404, "prevision.site.introuvable");

    // Act
    await choisirLeDinerDuCamp(utilisateur);

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });

  it("cache les paramètres sans la permission de paramétrer", async () => {
    // Act
    rendre({ types: TYPES }, []);

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Recommandations" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Paramètres de la popularité" })).not.toBeInTheDocument();
  });

  it("remplace les paramètres de la popularité sur la version lue", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, presences } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres de la popularité" }));
    const saison = await within(modale()).findByLabelText("Saison : jours de part et d'autre du jour de référence");
    await utilisateur.clear(saison);
    await utilisateur.type(saison, "30");
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(await presences.lireParametresPopularite()).toEqual({ strategie: "parts-observees", fenetreJours: 365, ecartSaisonJours: 30,
      minimumObservations: 5, version: 1 });
  });

  it("nomme l'auteur d'une version plus récente, recharge sans effacer la saisie, puis enregistre", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, presences } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres de la popularité" }));
    const fenetre = await within(modale()).findByLabelText("Historique (jours)");
    await utilisateur.clear(fenetre);
    await utilisateur.type(fenetre, "180");
    presences.remplacerPopulariteAilleurs({ strategie: "parts-observees", fenetreJours: 90, ecartSaisonJours: 20, minimumObservations: 3,
      version: 1 });
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Bruno Gagnon");
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Recharger la version courante" }));

    // Assert
    expect(await within(modale()).findByText(
      "Version courante : Parts observées, 90 jours d'historique, saison de ±20 jours, 3 services.")).toBeInTheDocument();
    expect(within(modale()).getByLabelText("Historique (jours)")).toHaveValue(180);
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect((await presences.lireParametresPopularite()).fenetreJours).toBe(180);
  });

  it("nomme les réglages invalides, et annonce l'échec du rechargement sans perdre la saisie", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, presences } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres de la popularité" }));
    const minimum = await within(modale()).findByLabelText("Minimum de services observés");
    await utilisateur.clear(minimum);
    await utilisateur.type(minimum, "0");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));
    expect(await within(modale()).findByText("Le minimum va de 1 à 60 services.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.clear(minimum);
    await utilisateur.type(minimum, "4");
    presences.remplacerPopulariteAilleurs({ strategie: "parts-observees", fenetreJours: 90, ecartSaisonJours: 20, minimumObservations: 3,
      version: 1 });
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));
    await within(modale()).findByRole("button", { name: "Recharger la version courante" });
    presences.panneParametres = new ErreurApi(503, "commun.indisponible");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Recharger la version courante" }));

    // Assert
    await waitFor(() => expect(within(modale()).getAllByRole("alert")).toHaveLength(2));
    expect(within(modale()).getByLabelText("Minimum de services observés")).toHaveValue(4);
  });

  it("annonce l'échec de la lecture des paramètres", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { presences } = rendre();
    presences.panneParametres = new ErreurApi(403, "commun.securite.acces-refuse");

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres de la popularité" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("parle anglais en en-CA", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ types: TYPES, popularite: selon }, [], "en-CA");

    // Act
    await choisirLeDinerDuCamp(utilisateur, { site: "Site", repas: "Meal", diner: "Lunch", afficher: "Show popularity" });

    // Assert
    expect(await screen.findByRole("region", { name: "Relative popularity — Lunch" })).toHaveTextContent(
      "Other choices offered at the same meal: Grill and Healthy");
  });
});
