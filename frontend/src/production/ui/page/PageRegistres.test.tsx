import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { ProductionMemoire, type DonneesProduction } from "../../../test/ProductionMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { JourneeProduction, Mets, Perte, ReferencesProduction, ReemploiSurplus, Site, Surplus } from "../../domaine/modele/Production";

const JOUR = "2026-12-03";
const CAMP: Site = { id: "s-camp", code: "CAMP-NORD", nom: "Camp Nord", estActif: true };
const CONTEXTE = `siteId=s-camp&jour=${JOUR}&repas=r-diner`;
const REFERENCES: ReferencesProduction = {
  typesRepas: [{ id: "r-diner", code: "DINER", libelles: { "fr-CA": "Dîner" }, estEnVigueur: true }],
  categoriesPerte: [{ id: "c-prod", code: "PRODUCTION", libelles: { "fr-CA": "Production" }, estEnVigueur: true }],
  causesPerte: [{ id: "k-surprod", code: "SURPRODUCTION", libelles: { "fr-CA": "Surproduction" }, estEnVigueur: true },
    { id: "k-refus", code: "REFUS", libelles: { "fr-CA": "Refus" }, estEnVigueur: true }],
  unites: [{ id: "u-l", code: "L", libelles: { "fr-CA": "L" }, estEnVigueur: true }],
  lieux: [{ id: "l-cf1", code: "CF-1", nom: "Chambre froide", typeId: "t-refrigere" }],
  cataloguesManquants: [],
};
const METS: readonly Mets[] = Array.from({ length: 11 }, (_valeur, rang) => ({ id: `m${String(rang)}`, nom: `Mets ${String(rang)}` }));
const PATE: Mets = { id: "pate", nom: "Pâté chinois" };
const JOURNEE: JourneeProduction = { siteId: "s-camp", jour: JOUR, seuilEcartPourcentage: 10, productions: [
  { id: "p1", typeRepasId: "r-diner", recetteId: "pate", nomMets: "Pâté chinois", planifiee: 62, produite: 60, servie: null,
    ecartPourcentage: -3, motifEcart: null, etat: "PRODUIT", saisiePar: "chef", saisieLe: "2026-12-03T17:00:00Z" }] };
const SURPLUS: Surplus = { id: "su", jour: JOUR, typeRepasId: "r-diner", recetteId: "riz", nomMets: "Riz pilaf", portions: 12,
  utiliserAuPlusTard: "2026-12-05", lieuId: "l-cf1", nomLieu: "Chambre froide", reemploi: "AUCUN_PROPOSE" };
const PERTE: Perte = { id: "pe1", jour: JOUR, typeRepasId: "r-diner", objet: { nature: "METS", id: "pate", nom: "Pâté chinois" },
  quantite: 4.5, uniteId: null, categorieId: "c-prod", causeId: "k-surprod", lieuId: null, commentaire: null, valeur: 18.25,
  valeurPartielle: false, depassementConfirme: false, correction: null, saisieLe: "2026-12-03T13:42:00" };
const LAIT: Perte = { ...PERTE, id: "pe2", objet: { nature: "DENREE", id: "lait", nom: "Lait 2 %" }, quantite: 4, uniteId: "u-l",
  causeId: "k-refus", valeur: 6, valeurPartielle: true, correction: { perteId: "pe0", motif: "Erreur de saisie" } };
const DONNEES: DonneesProduction = { sites: [CAMP], references: REFERENCES, journee: JOURNEE, surplus: [SURPLUS], pertes: [PERTE, LAIT],
  mets: [PATE, ...METS], denrees: [{ id: "lait", nom: "Lait 2 %", unitePrincipaleId: "u-l" }] };

function configuration(permissions: readonly string[]): ConfigurationMemoire {
  const memoire = new ConfigurationMemoire();
  memoire.permissions = [...TOUTES_PERMISSIONS, "production.lire", ...permissions];
  return memoire;
}

function rendre(registre: string, donnees: DonneesProduction = DONNEES, permissions: readonly string[] = ["production.enregistrer"]) {
  const production = new ProductionMemoire(donnees);
  const rendu = rendreRoute(`/site/registres?registre=${registre}&${CONTEXTE}`, { production, configuration: configuration(permissions) });
  return { ...rendu, production };
}

describe("PageRegistres — surplus", () => {
  it("présente les onglets, la congélation indisponible, et les surplus disponibles sans réemploi proposé", async () => {
    // Act
    const { container } = rendre("surplus");

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Registres du site" })).toBeInTheDocument();
    expect(await screen.findByRole("tab", { name: "Congélation" })).toHaveAttribute("aria-disabled", "true");
    expect(screen.getByRole("tab", { name: "Surplus" })).toHaveAttribute("aria-selected", "true");
    const lignes = within(await screen.findByRole("table", { name: "Surplus disponibles" })).getAllByRole("row");
    expect(lignes[1]).toHaveTextContent("Riz pilaf12 portionsDînerChambre froide5 décembre 2026Aucun réemploi proposé");
    expect(await screen.findByText("5 décembre 2026", { selector: "output" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("enregistre un surplus et l'annonce", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { production } = rendre("surplus");
    const saisie = await screen.findByRole("form", { name: "Enregistrer un surplus" });
    await within(saisie).findByRole("option", { name: "Pâté chinois" });
    await utilisateur.selectOptions(within(saisie).getByLabelText("Mets (obligatoire)"), "pate");
    await utilisateur.type(within(saisie).getByLabelText("Portions (obligatoire)"), "8");
    await utilisateur.selectOptions(within(saisie).getByLabelText(/Lieu de stockage/), "l-cf1");

    // Act
    await utilisateur.click(within(saisie).getByRole("button", { name: "Enregistrer le surplus" }));

    // Assert
    expect(await screen.findByText("Surplus enregistré.")).toBeInTheDocument();
    expect(production.surplusEnregistres[0]).toEqual({ siteId: "s-camp", jour: JOUR, typeRepasId: "r-diner", recetteId: "pate",
      portions: "8", utiliserAuPlusTard: "", lieuId: "l-cf1" });
    expect(within(saisie).getByLabelText("Mets (obligatoire)")).toHaveValue("");
  });

  it("nomme chaque champ refusé et reste conforme dans cet état", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre("surplus");
    const saisie = await screen.findByRole("form", { name: "Enregistrer un surplus" });

    // Act
    await utilisateur.click(within(saisie).getByRole("button", { name: "Enregistrer le surplus" }));

    // Assert
    expect(await within(saisie).findByText("Choisissez un mets actif du bottin.")).toBeInTheDocument();
    expect(within(saisie).getByLabelText("Mets (obligatoire)")).toHaveAttribute("aria-invalid", "true");
    expect(within(saisie).getByText("Choisissez un lieu de stockage de ce site.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("garde le mets choisi en changeant de page du bottin", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre("surplus");
    const saisie = await screen.findByRole("form", { name: "Enregistrer un surplus" });
    await within(saisie).findByRole("option", { name: "Pâté chinois" });
    await utilisateur.selectOptions(within(saisie).getByLabelText("Mets (obligatoire)"), "pate");

    // Act
    await utilisateur.click(within(saisie).getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await within(saisie).findByRole("option", { name: "Mets 10" })).toBeInTheDocument();
    expect(within(saisie).getByLabelText("Mets (obligatoire)")).toHaveValue("pate");
  });

  it("dit qu'aucun surplus n'est disponible et cache la saisie sans permission", async () => {
    // Act
    rendre("surplus", { ...DONNEES, surplus: [] }, []);

    // Assert
    expect(await screen.findByText("Aucun surplus disponible.")).toBeInTheDocument();
    expect(screen.queryByRole("form", { name: "Enregistrer un surplus" })).not.toBeInTheDocument();
  });

  it("passe aux pertes par les onglets, sans jamais sélectionner la congélation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendre("surplus");
    await utilisateur.click(await screen.findByRole("tab", { name: "Congélation" }));
    screen.getByRole("tab", { name: "Surplus" }).focus();

    // Act
    await utilisateur.keyboard("{ArrowLeft}");

    // Assert
    await waitFor(() => expect(routeur.state.location.search).toContain("registre=pertes"));
    expect(screen.getByRole("tab", { name: "Pertes" })).toHaveFocus();
  });

  it.each<[string, DonneesProduction]>([
    ["des surplus", { ...DONNEES, pannes: { surplus: new ErreurApi(500, "inconnu") } }],
    ["des références", { ...DONNEES, panneReferences: new ErreurApi(404, "production.site.introuvable") }],
    ["du bottin", { ...DONNEES, pannes: { mets: new ErreurApi(500, "inconnu") } }],
  ])("annonce l'échec de lecture %s", async (_lecture, donnees) => {
    // Act
    rendre("surplus", donnees);

    // Assert
    await waitFor(() => expect(screen.getAllByRole("alert")).toHaveLength(1));
  });

  it("montre le lieu par son identifiant quand son nom manque, et refuse un mets désélectionné", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre("surplus", { ...DONNEES, surplus: [{ ...SURPLUS, nomLieu: null }] });
    const saisie = await screen.findByRole("form", { name: "Enregistrer un surplus" });
    await within(saisie).findByRole("option", { name: "Pâté chinois" });
    await utilisateur.selectOptions(within(saisie).getByLabelText("Mets (obligatoire)"), "pate");
    await utilisateur.selectOptions(within(saisie).getByLabelText("Mets (obligatoire)"), "");

    // Act
    await utilisateur.click(within(saisie).getByRole("button", { name: "Enregistrer le surplus" }));

    // Assert
    expect(await within(saisie).findByRole("alert")).toBeInTheDocument();
    expect(within(saisie).getByLabelText("Mets (obligatoire)")).toHaveAttribute("aria-invalid", "true");
    expect(within(screen.getByRole("table", { name: "Surplus disponibles" })).getAllByRole("row")[1]).toHaveTextContent("l-cf1");
  });

  it("affiche les registres du site choisi", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendreRoute("/site/registres", { production: new ProductionMemoire(DONNEES), configuration: configuration([]) });
    await screen.findByRole("option", { name: "CAMP-NORD — Camp Nord" });
    await utilisateur.selectOptions(screen.getByLabelText("Site"), "s-camp");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Afficher" }));

    // Assert
    await waitFor(() => expect(routeur.state.location.search).toContain("siteId=s-camp"));
    expect(await screen.findByRole("table", { name: "Surplus disponibles" })).toBeInTheDocument();
  });

  it("invite à choisir un site", async () => {
    // Act
    rendreRoute("/site/registres", { production: new ProductionMemoire(DONNEES), configuration: configuration([]) });

    // Assert
    expect(await screen.findByText("Choisissez un site pour afficher sa journée.")).toBeInTheDocument();
  });
});

const REEMPLOIS: readonly ReemploiSurplus[] = [
  { surplusId: "su", etat: "PROPOSE", date: "2026-12-04", jourCycle: 2, typeRepasId: "r-diner", congelerAvant: null },
  { surplusId: "su-puree", etat: "ACCEPTE", date: null, jourCycle: null, typeRepasId: null, congelerAvant: null },
  { surplusId: "su-poulet", etat: "AUCUN", date: null, jourCycle: null, typeRepasId: null, congelerAvant: "2026-12-04" },
  { surplusId: "su-pain", etat: "REFUSE", date: null, jourCycle: null, typeRepasId: null, congelerAvant: null },
];
const SURPLUS_DU_JOUR: readonly Surplus[] = [SURPLUS, { ...SURPLUS, id: "su-puree", nomMets: "Purée" },
  { ...SURPLUS, id: "su-poulet", nomMets: "Poulet rôti" }, { ...SURPLUS, id: "su-pain", nomMets: "Pain" },
  { ...SURPLUS, id: "su-autre", nomMets: "Soupe" }];

function colonneReemploi(): readonly (string | null)[] {
  const tableau = screen.getByRole("table", { name: "Surplus disponibles" });
  return within(tableau).getAllByRole("row").slice(1).map((ligne) => ligne.querySelectorAll("td")[4]?.textContent ?? null);
}

describe("PageRegistres — réemploi proposé par le menu (VF-19, EF-48)", () => {
  it("lit le réemploi du menu : proposé daté, accepté, aucun avec la date avant laquelle congeler, refusé ; sinon l'état tenu", async () => {
    // Act
    const { container } = rendre("surplus", { ...DONNEES, surplus: SURPLUS_DU_JOUR, reemplois: REEMPLOIS });

    // Assert
    await screen.findByText("Proposé : 4 décembre 2026 · Dîner");
    expect(colonneReemploi()).toEqual(["Proposé : 4 décembre 2026 · Dîner", "Accepté par le conseiller",
      "Aucun réemploi trouvé — congeler avant le 4 décembre 2026", "Refusé", "Aucun réemploi proposé"]);
    expect(await violations(container)).toEqual([]);
  });

  it("garde l'affichage tenu par la production sans `menu.lire`", async () => {
    // Arrange
    const configurationSansMenu = new ConfigurationMemoire();
    configurationSansMenu.permissions = [...TOUTES_PERMISSIONS.filter((permission) => permission !== "menu.lire"), "production.lire"];
    const production = new ProductionMemoire({ ...DONNEES, reemplois: REEMPLOIS });

    // Act
    rendreRoute(`/site/registres?registre=surplus&${CONTEXTE}`, { production, configuration: configurationSansMenu });

    // Assert
    await screen.findByRole("table", { name: "Surplus disponibles" });
    expect(colonneReemploi()).toEqual(["Aucun réemploi proposé"]);
  });

  it("garde l'affichage tenu par la production quand la lecture du menu échoue", async () => {
    // Act
    rendre("surplus", { ...DONNEES, reemplois: REEMPLOIS, pannes: { reemplois: new ErreurApi(404, "organisation.installation.introuvable") } });

    // Assert
    await screen.findByRole("table", { name: "Surplus disponibles" });
    expect(colonneReemploi()).toEqual(["Aucun réemploi proposé"]);
  });
});

describe("PageRegistres — pertes", () => {
  it("liste les pertes du jour : heure, objet, quantité et unité, catégorie, cause, valeur, correction", async () => {
    // Act
    const { container } = rendre("pertes");

    // Assert
    const lignes = within(await screen.findByRole("table", { name: "Pertes du jour" })).getAllByRole("row");
    expect(lignes[1]).toHaveTextContent(/13\D{0,3}42.*Pâté chinois4,5 portionsProductionSurproduction18,25/);
    expect(lignes[2]).toHaveTextContent("Corrigée : Erreur de saisie");
    expect(lignes[2]).toHaveTextContent("4 LProductionRefusau moins 6,00");
    expect(await violations(container)).toEqual([]);
  });

  it("demande la confirmation quand la perte dépasse la production enregistrée, puis l'enregistre (EF-63)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { production, container } = rendre("pertes");
    const saisie = await screen.findByRole("form", { name: "Enregistrer une perte" });
    await within(saisie).findByRole("option", { name: "Pâté chinois" });
    await utilisateur.selectOptions(within(saisie).getByLabelText("Mets (obligatoire)"), "pate");
    await utilisateur.type(within(saisie).getByLabelText("Quantité en portions (obligatoire)"), "70");
    await utilisateur.selectOptions(within(saisie).getByLabelText("Catégorie de perte (obligatoire)"), "c-prod");
    await utilisateur.selectOptions(within(saisie).getByLabelText("Cause (obligatoire)"), "k-surprod");
    await utilisateur.click(within(saisie).getByRole("button", { name: "Enregistrer la perte" }));
    expect(await within(saisie).findByText("Attention : la perte dépasse la production enregistrée (60 portions). Confirmer ?"))
      .toBeInTheDocument();
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(saisie).getByRole("button", { name: "Confirmer la perte" }));

    // Assert
    expect(await screen.findByText("Perte enregistrée.")).toBeInTheDocument();
    expect(production.pertesEnregistrees).toEqual([{ siteId: "s-camp", jour: JOUR, nature: "METS", objetId: "pate", quantite: "70",
      typeRepasId: "r-diner", categorieId: "c-prod", causeId: "k-surprod", lieuId: "", commentaire: "", confirmerDepassement: true }]);
  });

  it("revient corriger la quantité au lieu de confirmer", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre("pertes", { ...DONNEES, journee: { ...JOURNEE, productions: [] } });
    const saisie = await screen.findByRole("form", { name: "Enregistrer une perte" });
    await within(saisie).findByRole("option", { name: "Pâté chinois" });
    await utilisateur.selectOptions(within(saisie).getByLabelText("Mets (obligatoire)"), "pate");
    await utilisateur.type(within(saisie).getByLabelText("Quantité en portions (obligatoire)"), "5");
    await utilisateur.selectOptions(within(saisie).getByLabelText("Catégorie de perte (obligatoire)"), "c-prod");
    await utilisateur.selectOptions(within(saisie).getByLabelText("Cause (obligatoire)"), "k-surprod");
    await utilisateur.click(within(saisie).getByRole("button", { name: "Enregistrer la perte" }));
    await within(saisie).findByText("Attention : la perte dépasse la production enregistrée de ce mets. Confirmer ?");

    // Act
    await utilisateur.click(within(saisie).getByRole("button", { name: "Corriger la quantité" }));

    // Assert
    expect(within(saisie).queryByText(/Attention/)).not.toBeInTheDocument();
  });

  it("enregistre la perte d'une denrée dans son unité principale", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { production } = rendre("pertes");
    const saisie = await screen.findByRole("form", { name: "Enregistrer une perte" });
    await utilisateur.click(within(saisie).getByRole("radio", { name: "Denrée" }));
    await utilisateur.type(within(saisie).getByLabelText("Rechercher une denrée"), "lait");
    await within(saisie).findByRole("option", { name: "Lait 2 %" });
    await utilisateur.selectOptions(within(saisie).getByRole("combobox", { name: "Denrée" }), "lait");
    await utilisateur.type(within(saisie).getByLabelText("Quantité en L (obligatoire)"), "4");
    await utilisateur.selectOptions(within(saisie).getByLabelText("Catégorie de perte (obligatoire)"), "c-prod");
    await utilisateur.selectOptions(within(saisie).getByLabelText("Cause (obligatoire)"), "k-refus");

    // Act
    await utilisateur.click(within(saisie).getByRole("button", { name: "Enregistrer la perte" }));

    // Assert
    expect(await screen.findByText("Perte enregistrée.")).toBeInTheDocument();
    expect(production.pertesEnregistrees[0]).toMatchObject({ nature: "DENREE", objetId: "lait", quantite: "4",
      confirmerDepassement: false });
    expect(production.recherches).toContain("lait");
  });

  it("nomme les champs refusés d'une perte", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre("pertes");
    const saisie = await screen.findByRole("form", { name: "Enregistrer une perte" });

    // Act
    await utilisateur.click(within(saisie).getByRole("button", { name: "Enregistrer la perte" }));

    // Assert
    expect(await within(saisie).findByText(/Choisissez un mets actif du bottin ou une denrée active/)).toBeInTheDocument();
    expect(within(saisie).getByText("Choisissez une catégorie de perte en vigueur.")).toBeInTheDocument();
    expect(within(saisie).getByRole("alert")).toHaveTextContent("Certaines valeurs sont invalides.");
    expect(await violations(container)).toEqual([]);
  });

  it("corrige une perte par une écriture motivée et rend le focus", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { production, container } = rendre("pertes");
    const corriger = await screen.findByRole("button", { name: "Corriger : Pâté chinois" });
    await utilisateur.click(corriger);
    const modale = screen.getByRole("dialog", { name: "Corriger la perte : Pâté chinois" });
    expect(await violations(container)).toEqual([]);
    const quantite = within(modale).getByLabelText("Quantité corrigée (obligatoire)");
    await utilisateur.clear(quantite);
    await utilisateur.type(quantite, "3");
    await utilisateur.type(within(modale).getByLabelText("Motif de la correction (obligatoire)"), "Pesée refaite");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer la correction" }));

    // Assert
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(production.corrections).toEqual([{ perteId: "pe1", quantite: "3", categorieId: "c-prod", causeId: "k-surprod",
      motif: "Pesée refaite", confirmerDepassement: false }]);
    expect(corriger).toHaveFocus();
  });

  it("confirme une correction qui dépasse la production, et annonce un motif refusé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { production } = rendre("pertes");
    await utilisateur.click(await screen.findByRole("button", { name: "Corriger : Pâté chinois" }));
    const modale = screen.getByRole("dialog");
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer la correction" }));
    expect(await within(modale).findByText("Saisissez un motif de 2 à 200 caractères.")).toBeInTheDocument();
    const quantite = within(modale).getByLabelText("Quantité corrigée (obligatoire)");
    await utilisateur.clear(quantite);
    await utilisateur.type(quantite, "80");
    await utilisateur.type(within(modale).getByLabelText("Motif de la correction (obligatoire)"), "Recompte");
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer la correction" }));
    await within(modale).findByText("Attention : la perte dépasse la production enregistrée de ce mets. Confirmer ?");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Confirmer la perte" }));

    // Assert
    await waitFor(() => expect(production.corrections[0]?.confirmerDepassement).toBe(true));
  });

  it.each<[string, DonneesProduction]>([
    ["des pertes", { ...DONNEES, pannes: { pertes: new ErreurApi(500, "inconnu") } }],
    ["des denrées", { ...DONNEES, pannes: { denrees: new ErreurApi(500, "inconnu") } }],
  ])("annonce l'échec de lecture %s", async (_lecture, donnees) => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre("pertes", donnees);
    const saisie = await screen.findByRole("form", { name: "Enregistrer une perte" });
    await utilisateur.click(within(saisie).getByRole("radio", { name: "Denrée" }));

    // Act
    await utilisateur.type(within(saisie).getByLabelText("Rechercher une denrée"), "la");

    // Assert
    await waitFor(() => expect(screen.getAllByRole("alert")).toHaveLength(1));
  });

  it("nomme le refus de la denrée absente sur son choix", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre("pertes");
    const saisie = await screen.findByRole("form", { name: "Enregistrer une perte" });
    await utilisateur.click(within(saisie).getByRole("radio", { name: "Denrée" }));

    // Act
    await utilisateur.click(within(saisie).getByRole("button", { name: "Enregistrer la perte" }));

    // Assert
    expect(await within(saisie).findByText(/Choisissez un mets actif du bottin ou une denrée active/)).toBeInTheDocument();
    expect(within(saisie).getByRole("combobox", { name: "Denrée" })).toHaveAttribute("aria-invalid", "true");
  });

  it("garde la denrée choisie quand la recherche change, puis la retire au choix vide", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre("pertes");
    const saisie = await screen.findByRole("form", { name: "Enregistrer une perte" });
    await utilisateur.click(within(saisie).getByRole("radio", { name: "Denrée" }));
    const recherche = within(saisie).getByLabelText("Rechercher une denrée");
    await utilisateur.type(recherche, "lait");
    await within(saisie).findByRole("option", { name: "Lait 2 %" });
    const denree = within(saisie).getByRole("combobox", { name: "Denrée" });
    await utilisateur.selectOptions(denree, "lait");

    // Act
    await utilisateur.type(recherche, "xyz");

    // Assert
    await waitFor(() => expect(within(saisie).getByRole("option", { name: "Choisir parmi 0 denrées…" })).toBeInTheDocument());
    expect(denree).toHaveValue("lait");
    await utilisateur.selectOptions(denree, "");
    expect(denree).toHaveValue("");
  });

  it("revient corriger la quantité d'une correction qui dépasse la production", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { production } = rendre("pertes");
    await utilisateur.click(await screen.findByRole("button", { name: "Corriger : Pâté chinois" }));
    const modale = screen.getByRole("dialog");
    const quantite = within(modale).getByLabelText("Quantité corrigée (obligatoire)");
    await utilisateur.clear(quantite);
    await utilisateur.type(quantite, "80");
    await utilisateur.type(within(modale).getByLabelText("Motif de la correction (obligatoire)"), "Recompte");
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer la correction" }));

    // Act
    await utilisateur.click(await within(modale).findByRole("button", { name: "Corriger la quantité" }));

    // Assert
    expect(within(modale).queryByRole("button", { name: "Confirmer la perte" })).not.toBeInTheDocument();
    expect(production.corrections).toEqual([]);
  });

  it("dit qu'aucune perte n'est enregistrée et masque la saisie sans permission", async () => {
    // Act
    rendre("pertes", { ...DONNEES, pertes: [] }, []);

    // Assert
    expect(await screen.findByText("Aucune perte enregistrée ce jour-là.")).toBeInTheDocument();
    expect(screen.queryByRole("form", { name: "Enregistrer une perte" })).not.toBeInTheDocument();
  });

  it("présente les pertes sans commande de correction en lecture seule, valeur inconnue en tiret", async () => {
    // Act
    rendre("pertes", { ...DONNEES, pertes: [{ ...PERTE, valeur: null }] }, []);

    // Assert
    const lignes = within(await screen.findByRole("table", { name: "Pertes du jour" })).getAllByRole("row");
    expect(lignes[1]).toHaveTextContent("Surproduction—");
    expect(screen.queryByRole("button", { name: /Corriger :/ })).not.toBeInTheDocument();
  });
});
