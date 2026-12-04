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
import type { Facteur, LignePrevision, PrevisionPresences, TypesPrevision } from "../../domaine/modele/Prevision";

const CHEMIN = "/planification/previsions";
const CAMP: Site = { id: "s-camp", code: "CAMP-NORD", nom: "Camp Nord", estActif: true };
const FERME: Site = { id: "s-ferme", code: "CAF-SUD", nom: "Cafétéria Sud", estActif: false };
const TYPES: TypesPrevision = {
  repas: [{ id: "r-diner", code: "DINER", libelles: { "fr-CA": "Dîner", "en-CA": "Lunch" }, estEnVigueur: true },
    { id: "r-retire", code: "COLLATION", libelles: { "fr-CA": "Collation" }, estEnVigueur: false }],
  travaux: [{ id: "t-arret", code: "ARRET", libelles: { "fr-CA": "Arrêt planifié" }, estEnVigueur: true }],
  evenements: [{ id: "e-feu", code: "FEU", libelles: { "fr-CA": "Feu de forêt" }, estEnVigueur: true }],
};
const CORRIGEE: LignePrevision = { jour: "2026-11-16", typeRepasId: "r-diner", prevu: 120, prevision: 96, minimum: 90, maximum: 102,
  reel: 100, ecart: 4, strategie: "correction-ecarts", repli: false,
  facteurs: [{ source: "CEDULES", typeId: null, detail: "effectif", valeur: 120, effet: 120 },
    { source: "HISTORIQUE", typeId: null, detail: "ratio", valeur: 0.8, effet: -24 },
    { source: "TRAVAUX", typeId: "t-arret", detail: "effet", valeur: -40, effet: -48 }] };
const REPLI: LignePrevision = { jour: "2026-11-17", typeRepasId: "r-diner", prevu: 120, prevision: 120, minimum: 120, maximum: 120,
  reel: null, ecart: null, strategie: "contingents", repli: true,
  facteurs: [{ source: "CEDULES", typeId: null, detail: "effectif", valeur: 120, effet: 120 }] };
const FACTEUR: Facteur = { id: "f-arret", siteId: "s-camp", nature: "TRAVAUX", typeId: "t-arret", du: "2020-01-01", au: "2099-12-31",
  effetPourcentage: -40, description: "Arrêt de l'usine" };
const PREVISION: PrevisionPresences = { strategie: "correction-ecarts", version: 3, typesRepasDesignes: true, lignes: [CORRIGEE, REPLI] };

function configuration(...permissions: readonly string[]): ConfigurationMemoire {
  const memoire = new ConfigurationMemoire();
  memoire.permissions = [...TOUTES_PERMISSIONS, "prevision.lire", ...permissions];
  return memoire;
}

const TOUS_LES_DROITS = ["prevision.ecrire", "prevision.presences.saisir", "prevision.parametrer"];

function rendre(donnees: DonneesPresences = { prevision: PREVISION, types: TYPES }, permissions: readonly string[] = TOUS_LES_DROITS) {
  const presences = new PresencesMemoire(donnees);
  const rendu = rendreRoute(CHEMIN, { presences, prevision: new PrevisionMemoire([], [CAMP, FERME]),
    configuration: configuration(...permissions) });
  return { ...rendu, presences };
}

async function afficherLeCamp(utilisateur: ReturnType<typeof userEvent.setup>): Promise<void> {
  await screen.findByRole("option", { name: "CAMP-NORD — Camp Nord" });
  await utilisateur.selectOptions(screen.getByLabelText("Site"), "s-camp");
  await utilisateur.click(screen.getByRole("button", { name: "Afficher la prévision" }));
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

describe("PagePrevisions", () => {
  it("invite à choisir un site, sans proposer les sites fermés", async () => {
    // Act
    const { container } = rendre();

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Prévisions de présence" })).toBeInTheDocument();
    expect(screen.getByText("Choisissez un site pour afficher sa prévision.")).toBeInTheDocument();
    expect(await screen.findByRole("option", { name: "CAMP-NORD — Camp Nord" })).toBeInTheDocument();
    expect(screen.queryByRole("option", { name: "CAF-SUD — Cafétéria Sud" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Saisir le réel" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("affiche la prévision expliquée du site : stratégie, prévu, prévision, intervalle, réel et écart", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, presences } = rendre();

    // Act
    await afficherLeCamp(utilisateur);

    // Assert
    const [, premiere, seconde] = within(await screen.findByRole("table")).getAllByRole("row");
    expect(screen.getByText("Stratégie : Correction des écarts · version 3 des paramètres")).toBeInTheDocument();
    expect(premiere).toHaveTextContent("16 novembre 2026Dîner1209690 à 102100+4Pourquoi ce chiffre ?");
    expect(seconde).toHaveTextContent("Dîner120120 (contingents)120 à 120——");
    expect(presences.periodes.at(-1)?.siteId).toBe("s-camp");
    expect(await violations(container)).toEqual([]);
  });

  it("explique un chiffre par ses facteurs et rend le focus au bouton d'origine", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre();
    await afficherLeCamp(utilisateur);
    const bouton = await screen.findByRole("button", { name: "Pourquoi ce chiffre ? Dîner, 16 novembre 2026" });

    // Act
    await utilisateur.click(bouton);

    // Assert
    expect(within(modale()).getByRole("heading", { name: "Pourquoi ce chiffre ?" })).toBeInTheDocument();
    expect(within(modale()).getByText("Dîner, 16 novembre 2026 : 96 personnes prévues, entre 90 et 102.")).toBeInTheDocument();
    const [, cedules, historique, travaux] = within(modale()).getAllByRole("row");
    expect(cedules).toHaveTextContent("Cédules des contingents120+120Cédules des contingents");
    expect(historique).toHaveTextContent("Écarts historiques80 %−24Écarts historiques");
    expect(travaux).toHaveTextContent("Arrêt planifié−40 %−48Type de travaux");
    expect(await violations(container)).toEqual([]);
    await utilisateur.click(within(modale()).getByRole("button", { name: "Fermer" }));
    await waitFor(() => expect(bouton).toHaveFocus());
  });

  it("dit qu'une prévision s'est repliée sur les contingents faute d'historique", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await afficherLeCamp(utilisateur);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Pourquoi ce chiffre ? Dîner, 17 novembre 2026" }));

    // Assert
    expect(within(modale()).getByRole("note")).toHaveTextContent("Historique insuffisant : prévision égale aux contingents.");
    expect(within(modale()).getByText("Stratégie appliquée : Contingents.")).toBeInTheDocument();
  });

  it("signale qu'aucun type de repas n'est désigné", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ prevision: { ...PREVISION, typesRepasDesignes: false, lignes: [] }, types: TYPES });

    // Act
    await afficherLeCamp(utilisateur);

    // Assert
    expect(await screen.findByText(/Aucun catalogue de types de repas n'est désigné/)).toBeInTheDocument();
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
  });

  it("annonce l'échec de la prévision", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ panne: new ErreurApi(403, "commun.securite.acces-refuse"), types: TYPES });

    // Act
    await afficherLeCamp(utilisateur);

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("enregistre le réel d'un repas en vigueur, puis ferme la saisie", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, presences } = rendre();
    await afficherLeCamp(utilisateur);
    await utilisateur.click(screen.getByRole("button", { name: "Saisir le réel" }));
    expect(within(modale()).queryByRole("option", { name: "Collation" })).not.toBeInTheDocument();
    await utilisateur.selectOptions(within(modale()).getByLabelText("Repas"), "r-diner");
    await utilisateur.type(within(modale()).getByLabelText("Personnes servies"), "118");
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le réel" }));

    // Assert
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(presences.presences).toEqual([expect.objectContaining({ siteId: "s-camp", typeRepasId: "r-diner", nombre: "118" })]);
  });

  it("nomme chaque champ à corriger dans la saisie du réel", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre();
    await afficherLeCamp(utilisateur);
    await utilisateur.click(screen.getByRole("button", { name: "Saisir le réel" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le réel" }));

    // Assert
    expect(await within(modale()).findByText("Choisissez un type de repas en vigueur")).toBeInTheDocument();
    expect(within(modale()).getByText("Saisissez un nombre entier de personnes de 0 à 100 000")).toBeInTheDocument();
    expect(within(modale()).getByLabelText("Personnes servies")).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
  });

  it("n'offre ni saisie, ni déclaration, ni paramètres sans les permissions", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ prevision: PREVISION, types: TYPES, facteurs: [] }, []);
    await afficherLeCamp(utilisateur);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Facteurs" }));

    // Assert
    expect(screen.queryByRole("button", { name: "Saisir le réel" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Paramètres" })).not.toBeInTheDocument();
    expect(within(modale()).queryByRole("heading", { name: "Déclarer un facteur" })).not.toBeInTheDocument();
  });

  it("déclare un facteur de la nature choisie, puis le retire", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre({ prevision: PREVISION, types: TYPES, facteurs: [] });
    await afficherLeCamp(utilisateur);
    await utilisateur.click(screen.getByRole("button", { name: "Facteurs" }));
    expect(await within(modale()).findByText("Aucun facteur déclaré sur cette période.")).toBeInTheDocument();
    await utilisateur.selectOptions(within(modale()).getByLabelText("Nature"), "EVENEMENT");
    await utilisateur.selectOptions(within(modale()).getByLabelText("Type"), "e-feu");
    await utilisateur.type(within(modale()).getByLabelText("Effet (%)"), "-30");
    await utilisateur.type(within(modale()).getByLabelText("Description"), "Évacuation du camp voisin");
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le facteur" }));

    // Assert
    const retrait = await within(modale()).findByRole("button", { name: /^Retirer : Feu de forêt/ });
    expect(retrait.closest("li")).toHaveTextContent("−30 % — Évacuation du camp voisin");
    await utilisateur.click(retrait);
    expect(await within(modale()).findByText("Aucun facteur déclaré sur cette période.")).toBeInTheDocument();
  });

  it("nomme les champs à corriger d'un facteur", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre({ prevision: PREVISION, types: TYPES, facteurs: [] });
    await afficherLeCamp(utilisateur);
    await utilisateur.click(screen.getByRole("button", { name: "Facteurs" }));

    // Act
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Enregistrer le facteur" }));

    // Assert
    expect(await within(modale()).findByText("Choisissez un type en vigueur pour cette nature")).toBeInTheDocument();
    expect(within(modale()).getByText("Saisissez un effet entier de -100 % à +200 %")).toBeInTheDocument();
    expect(within(modale()).getByText("Saisissez une description de 2 à 200 caractères")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("remplace la stratégie sur la version lue", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, presences } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres" }));
    await utilisateur.selectOptions(await within(modale()).findByLabelText("Stratégie"), "contingents");
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(await presences.lireParametres()).toEqual({ strategie: "contingents", fenetreJours: 28, minimumObservations: 5, version: 1 });
  });

  it("nomme l'auteur d'une version plus récente, recharge sans effacer la saisie, puis enregistre", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, presences } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres" }));
    const fenetre = await within(modale()).findByLabelText("Fenêtre d'historique (jours)");
    await utilisateur.clear(fenetre);
    await utilisateur.type(fenetre, "21");
    presences.remplacerAilleurs({ strategie: "contingents", fenetreJours: 14, minimumObservations: 3, version: 1 });
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Bruno Gagnon");
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Recharger la version courante" }));

    // Assert
    expect(await within(modale()).findByText("Version courante : Contingents, 14 jours, 3 observations.")).toBeInTheDocument();
    expect(within(modale()).getByLabelText("Fenêtre d'historique (jours)")).toHaveValue(21);
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect((await presences.lireParametres()).fenetreJours).toBe(21);
  });

  it("nomme les réglages invalides des paramètres", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres" }));
    const minimum = await within(modale()).findByLabelText("Minimum d'observations");
    await utilisateur.clear(minimum);
    await utilisateur.type(minimum, "0");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    expect(await within(modale()).findByText("Saisissez un minimum entier de 1 à 60 observations")).toBeInTheDocument();
  });


  it("annonce un site fermé entre-temps dans la saisie du réel", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ prevision: PREVISION, types: TYPES, siteFerme: true });
    await afficherLeCamp(utilisateur);
    await utilisateur.click(screen.getByRole("button", { name: "Saisir le réel" }));
    await utilisateur.selectOptions(within(modale()).getByLabelText("Repas"), "r-diner");
    await utilisateur.type(within(modale()).getByLabelText("Personnes servies"), "118");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le réel" }));

    // Assert
    expect(await within(modale()).findByText("Choisissez un site ouvert de votre organisation")).toBeInTheDocument();
  });

  it("revient à la période par défaut quand les dates sont effacées", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { presences } = rendre();
    await screen.findByRole("option", { name: "CAMP-NORD — Camp Nord" });
    const du = screen.getByLabelText<HTMLInputElement>("Du").value;
    await utilisateur.clear(screen.getByLabelText("Du"));
    await utilisateur.clear(screen.getByLabelText("Au"));
    await utilisateur.selectOptions(screen.getByLabelText("Site"), "s-camp");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Afficher la prévision" }));

    // Assert
    await waitFor(() => expect(presences.periodes.at(-1)?.du).toBe(du));
  });

  it("liste les facteurs sans proposer de les retirer à qui ne peut écrire", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ prevision: PREVISION, types: TYPES, facteurs: [FACTEUR] }, []);
    await afficherLeCamp(utilisateur);

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Facteurs" }));

    // Assert
    expect(await within(modale()).findByText(/^Arrêt planifié, du/)).toBeInTheDocument();
    expect(within(modale()).queryByRole("button", { name: /^Retirer/ })).not.toBeInTheDocument();
  });

  it("annonce l'échec de la lecture des facteurs", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { presences } = rendre({ prevision: PREVISION, types: TYPES, facteurs: [] });
    presences.panneFacteurs = new ErreurApi(403, "commun.securite.acces-refuse");
    await afficherLeCamp(utilisateur);

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Facteurs" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("annonce le refus de retirer un facteur déjà retiré ailleurs", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { presences } = rendre({ prevision: PREVISION, types: TYPES, facteurs: [FACTEUR] });
    await afficherLeCamp(utilisateur);
    await utilisateur.click(screen.getByRole("button", { name: "Facteurs" }));
    const retrait = await within(modale()).findByRole("button", { name: /^Retirer : Arrêt planifié/ });
    await presences.retirerFacteur(FACTEUR.id);

    // Act
    await utilisateur.click(retrait);

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Facteur introuvable");
  });

  it("annonce l'échec de la lecture des paramètres", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { presences } = rendre();
    presences.panneParametres = new ErreurApi(403, "commun.securite.acces-refuse");

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("annonce l'échec du rechargement après un conflit, sans perdre la saisie", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { presences } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres" }));
    await within(modale()).findByLabelText("Stratégie");
    presences.remplacerAilleurs({ strategie: "contingents", fenetreJours: 14, minimumObservations: 3, version: 1 });
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));
    await within(modale()).findByRole("button", { name: "Recharger la version courante" });
    presences.panneParametres = new ErreurApi(503, "commun.indisponible");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Recharger la version courante" }));

    // Assert
    await waitFor(() => expect(within(modale()).getAllByRole("alert")).toHaveLength(2));
    expect(within(modale()).getByLabelText("Fenêtre d'historique (jours)")).toHaveValue(28);
  });

  it("parle anglais en en-CA", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { presences: new PresencesMemoire({ prevision: PREVISION, types: TYPES }),
      prevision: new PrevisionMemoire([], [CAMP]), configuration: configuration(), langue: "en-CA" });
    await screen.findByRole("option", { name: "CAMP-NORD — Camp Nord" });
    await utilisateur.selectOptions(screen.getByLabelText("Site"), "s-camp");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Show the forecast" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Attendance forecasts" })).toBeInTheDocument();
    expect(await screen.findByRole("button", { name: "Why this number? Lunch, November 16, 2026" })).toBeInTheDocument();
  });
});
