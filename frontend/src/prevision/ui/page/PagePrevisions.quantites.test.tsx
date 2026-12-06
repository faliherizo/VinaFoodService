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
import type { LignePrevision, PrevisionPresences, TypesPrevision } from "../../domaine/modele/Prevision";
import type { QuantitesRepas } from "../../domaine/modele/Quantites";

const CHEMIN = "/planification/previsions";
const CAMP: Site = { id: "s-camp", code: "CAMP-NORD", nom: "Camp Nord", estActif: true };
const TYPES: TypesPrevision = {
  repas: [{ id: "r-souper", code: "SOUPER", libelles: { "fr-CA": "Souper", "en-CA": "Supper" }, estEnVigueur: true }],
  travaux: [], evenements: [],
};
const LIGNE: LignePrevision = { jour: "2026-11-16", typeRepasId: "r-souper", prevu: 150, prevision: 148, minimum: 130, maximum: 165,
  reel: null, ecart: null, strategie: "correction-ecarts", repli: false,
  facteurs: [{ source: "CEDULES", typeId: null, detail: "effectif", valeur: 150, effet: 150 }] };
const PREVISION: PrevisionPresences = { strategie: "correction-ecarts", version: 3, typesRepasDesignes: true, lignes: [LIGNE] };
const QUANTITES: QuantitesRepas = { strategie: "consommation-observee", version: 2, deduireSurplus: true, jour: "2026-11-16",
  typeRepasId: "r-souper", menuPublie: true,
  frequentation: { prevision: 148, minimum: 130, maximum: 165, strategie: "correction-ecarts", repli: false, facteurs: [] },
  mets: [
    { recetteId: "rc-pate", nom: "Pâté chinois", typePlatId: "tp-principal", auMenu: true,
      quantite: { portions: 43, minimum: 30, maximum: 58, part: 30, strategie: "consommation-observee", repli: false, facteurs: [
        { source: "FREQUENTATION", retenu: true, valeur: 148, effet: 148, observations: 0 },
        { source: "POPULARITE", retenu: true, valeur: 30, effet: -104, observations: 12 },
        { source: "CONSOMMATION", retenu: true, valeur: 1.1, effet: 5, observations: 10 },
        { source: "SURPLUS", retenu: true, valeur: 6, effet: -6, observations: 0 }] } },
    { recetteId: "rc-tarte", nom: "Tarte au sucre", typePlatId: "tp-dessert", auMenu: false,
      quantite: { portions: 1, minimum: 1, maximum: 1, part: 0.5, strategie: "parts-prevues", repli: true, facteurs: [
        { source: "CONSOMMATION", retenu: false, valeur: 1, effet: 0, observations: 1 }] } },
    { recetteId: "rc-retiree", nom: null, typePlatId: null, auMenu: true, quantite: null },
  ] };

function configuration(...permissions: readonly string[]): ConfigurationMemoire {
  const memoire = new ConfigurationMemoire();
  memoire.permissions = [...TOUTES_PERMISSIONS, "prevision.lire", ...permissions];
  return memoire;
}

function rendre(donnees: DonneesPresences = { prevision: PREVISION, types: TYPES, quantites: () => QUANTITES },
  permissions: readonly string[] = ["prevision.parametrer"], langue: "fr-CA" | "en-CA" = "fr-CA") {
  const presences = new PresencesMemoire(donnees);
  const rendu = rendreRoute(CHEMIN, { presences, prevision: new PrevisionMemoire([], [CAMP]), configuration: configuration(...permissions),
    langue });
  return { ...rendu, presences };
}

async function afficherLeCamp(utilisateur: ReturnType<typeof userEvent.setup>, afficher = "Afficher la prévision"): Promise<void> {
  await screen.findByRole("option", { name: "CAMP-NORD — Camp Nord" });
  await utilisateur.selectOptions(screen.getByRole("combobox"), "s-camp");
  await utilisateur.click(screen.getByRole("button", { name: afficher }));
}

async function quantitesDuSouper(utilisateur: ReturnType<typeof userEvent.setup>): Promise<void> {
  await afficherLeCamp(utilisateur);
  await utilisateur.click(await screen.findByRole("button", { name: "Quantités recommandées : Souper, 16 novembre 2026" }));
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

describe("PagePrevisions — quantités recommandées (VF-18)", () => {
  it("recommande les portions de chaque mets du repas choisi, avec la part, l'intervalle et la stratégie", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, presences } = rendre();
    await afficherLeCamp(utilisateur);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Quantités recommandées : Souper, 16 novembre 2026" }));

    // Assert
    const tableau = await screen.findByRole("table", { name: "Quantités recommandées par mets — Souper, 16 novembre 2026" });
    const [, pate, tarte, retiree] = within(tableau).getAllByRole("row");
    expect(pate).toHaveTextContent("Pâté chinois30 %43 portions30 à 58Pourquoi ce chiffre ?");
    expect(tarte).toHaveTextContent("Tarte au sucre (hors menu)0,5 %1 portion (parts égales ou sans historique)1 à 1");
    expect(retiree).toHaveTextContent("Mets inconnu du bottin———Aucune quantité");
    expect(screen.getByText("Stratégie : Consommation observée · version 2 des paramètres")).toBeInTheDocument();
    expect(screen.getByText("Base : 148 personnes prévues, entre 130 et 165.")).toBeInTheDocument();
    expect(screen.getByText("Les surplus utilisables du site sont déduits des quantités.")).toBeInTheDocument();
    expect(presences.demandesQuantites.at(-1)).toEqual({ siteId: "s-camp", typeRepasId: "r-souper", jour: "2026-11-16", recettes: [] });
    expect(await violations(container)).toEqual([]);
  });

  it("explique une quantité par ses facteurs dans l'ordre du calcul et rend le focus au bouton d'origine", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre();
    await quantitesDuSouper(utilisateur);
    const bouton = await screen.findByRole("button", { name: "Pourquoi ce chiffre ? Pâté chinois" });

    // Act
    await utilisateur.click(bouton);

    // Assert
    const dialogue = modale();
    expect(within(dialogue).getByRole("heading", { name: "Pourquoi ce chiffre ? Pâté chinois" })).toBeInTheDocument();
    expect(within(dialogue).getByText("Pâté chinois : 43 portions recommandées, entre 30 et 58.")).toBeInTheDocument();
    expect(within(dialogue).getByText("Stratégie appliquée : Consommation observée.")).toBeInTheDocument();
    const [, presences, popularite, consommation, surplus] = within(dialogue).getAllByRole("row");
    expect(presences).toHaveTextContent("Présences prévues148+148Prévision des présences du repas");
    expect(popularite).toHaveTextContent("Popularité du mets30 %−104Part du type de plat, partagée entre ses mets ; 12 services observés");
    expect(consommation).toHaveTextContent("Portions servies par convive1,10+5Portions servies sur présences réelles ; 10 services observés");
    expect(surplus).toHaveTextContent("Surplus utilisables6−6Surplus du site utilisables ce jour-là");
    expect(await violations(container)).toEqual([]);
    await utilisateur.click(within(dialogue).getByRole("button", { name: "Fermer" }));
    await waitFor(() => expect(bouton).toHaveFocus());
  });

  it("dit qu'un facteur n'est pas retenu et que la quantité s'est repliée faute d'historique", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await quantitesDuSouper(utilisateur);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Pourquoi ce chiffre ? Tarte au sucre" }));

    // Assert
    expect(within(modale()).getByRole("note")).toHaveTextContent("Historique insuffisant");
    expect(within(modale()).getByText("Stratégie appliquée : Parts prévues.")).toBeInTheDocument();
    expect(within(modale()).getAllByRole("row")[1]).toHaveTextContent("Portions servies par convive1,00Non retenu");
  });

  it("dit qu'aucune présence n'est prévue et qu'aucun menu n'est approuvé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre({ prevision: PREVISION, types: TYPES,
      quantites: (demande) => ({ ...QUANTITES, jour: demande.jour, deduireSurplus: false, menuPublie: false, frequentation: null }) });

    // Act
    await quantitesDuSouper(utilisateur);

    // Assert
    expect(await screen.findByText("Aucune présence n'est prévue pour ce repas : aucune quantité ne peut être recommandée."))
      .toBeInTheDocument();
    expect(screen.getByText("Aucun menu approuvé pour ce repas.")).toBeInTheDocument();
    expect(screen.getByText("Les surplus utilisables du site sont signalés sans être déduits.")).toBeInTheDocument();
    expect(screen.queryByRole("table", { name: /par mets/ })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("dit qu'aucun mets n'est à recommander", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ prevision: PREVISION, types: TYPES, quantites: () => ({ ...QUANTITES, mets: [] }) });

    // Act
    await quantitesDuSouper(utilisateur);

    // Assert
    expect(await screen.findByText("Aucun mets à recommander pour ce repas.")).toBeInTheDocument();
  });

  it("annonce l'échec de la lecture des quantités", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { presences } = rendre();
    presences.panneQuantites = new ErreurApi(403, "commun.securite.acces-refuse");

    // Act
    await quantitesDuSouper(utilisateur);

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("referme les quantités quand une autre période est affichée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await quantitesDuSouper(utilisateur);
    await screen.findByRole("table", { name: /par mets/ });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Afficher la prévision" }));

    // Assert
    expect(screen.queryByRole("heading", { name: /Quantités recommandées/ })).not.toBeInTheDocument();
  });

  it("remplace les paramètres des quantités sur la version lue", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, presences } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres des quantités" }));
    await utilisateur.selectOptions(await within(modale()).findByLabelText("Stratégie"), "parts-prevues");
    await utilisateur.selectOptions(within(modale()).getByLabelText("Surplus utilisables"), "oui");
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(await presences.lireParametresQuantites()).toEqual({ strategie: "parts-prevues", fenetreJours: 56, minimumObservations: 5,
      deduireSurplus: true, version: 1 });
  });

  it("nomme l'auteur d'une version plus récente, recharge sans effacer la saisie, puis enregistre", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { presences } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres des quantités" }));
    const fenetre = await within(modale()).findByLabelText("Historique (jours)");
    await utilisateur.clear(fenetre);
    await utilisateur.type(fenetre, "28");
    presences.remplacerQuantitesAilleurs({ strategie: "parts-prevues", fenetreJours: 14, minimumObservations: 3, deduireSurplus: true,
      version: 1 });
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Bruno Gagnon");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Recharger la version courante" }));

    // Assert
    expect(await within(modale()).findByText("Version courante : Parts prévues, 14 jours d'historique, 3 services, surplus : "
      + "Déduire des quantités.")).toBeInTheDocument();
    expect(within(modale()).getByLabelText("Historique (jours)")).toHaveValue(28);
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect((await presences.lireParametresQuantites()).fenetreJours).toBe(28);
  });

  it("rappelle une version courante qui signale les surplus sans les déduire", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { presences } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres des quantités" }));
    await within(modale()).findByLabelText("Historique (jours)");
    presences.remplacerQuantitesAilleurs({ strategie: "consommation-observee", fenetreJours: 56, minimumObservations: 5,
      deduireSurplus: false, version: 4 });
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));
    await within(modale()).findByRole("button", { name: "Recharger la version courante" });

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Recharger la version courante" }));

    // Assert
    expect(await within(modale()).findByText(/surplus : Signaler sans déduire\.$/)).toBeInTheDocument();
  });

  it("nomme les réglages invalides des quantités", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres des quantités" }));
    const minimum = await within(modale()).findByLabelText("Minimum de services observés");
    await utilisateur.clear(minimum);
    await utilisateur.type(minimum, "0");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    expect(await within(modale()).findByText("Le minimum va de 1 à 60 services.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("annonce l'échec de la lecture des paramètres des quantités", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { presences } = rendre();
    presences.panneParametres = new ErreurApi(403, "commun.securite.acces-refuse");

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres des quantités" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("annonce l'échec du rechargement après un conflit, sans perdre la saisie", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { presences } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres des quantités" }));
    await within(modale()).findByLabelText("Historique (jours)");
    presences.remplacerQuantitesAilleurs({ strategie: "parts-prevues", fenetreJours: 14, minimumObservations: 3, deduireSurplus: true,
      version: 1 });
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));
    await within(modale()).findByRole("button", { name: "Recharger la version courante" });
    presences.panneParametres = new ErreurApi(503, "commun.indisponible");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Recharger la version courante" }));

    // Assert
    await waitFor(() => expect(within(modale()).getAllByRole("alert")).toHaveLength(2));
    expect(within(modale()).getByLabelText("Historique (jours)")).toHaveValue(56);
  });

  it("n'offre pas les paramètres des quantités sans la permission", async () => {
    // Act
    rendre(undefined, []);

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Prévisions de présence" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Paramètres des quantités" })).not.toBeInTheDocument();
  });

  it("parle anglais en en-CA", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(undefined, [], "en-CA");
    await afficherLeCamp(utilisateur, "Show the forecast");

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Recommended quantities: Supper, November 16, 2026" }));

    // Assert
    expect(await screen.findByRole("button", { name: "Why this number? Pâté chinois" })).toBeInTheDocument();
  });
});
