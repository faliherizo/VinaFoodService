import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { rendreRoute } from "../../../test/rendu";
import { REFERENCES_TRAITEUR, TraiteurMemoire, type DonneesTraiteur } from "../../../test/TraiteurMemoire";
import type { DemandeAExaminer, DetailDemande } from "../../domaine/modele/Traiteur";

const SOUMISE: DemandeAExaminer = { id: "d1", typeTraiteurId: "t-pause", date: "2026-12-10", heure: "10:00", personnes: 18,
  demandeur: "Alex Morin", etat: "SOUMISE", demandeeLe: "2026-12-03T14:12:00Z", avisCourriel: false };
const ACCEPTEE: DemandeAExaminer = { ...SOUMISE, id: "d2", typeTraiteurId: "t-bbq", personnes: 60, demandeur: null, etat: "ACCEPTEE" };
const DETAIL_SOUMISE: DetailDemande = { id: "d1", siteId: "s-lac", typeTraiteurId: "t-pause", date: "2026-12-10", heure: "10:00",
  personnes: 18, lieu: "Salle de réunion B", restrictions: "2 sans gluten", remarques: "Muffins aux bleuets", etat: "SOUMISE",
  demandeur: "Alex Morin", demandeeLe: "2026-12-03T14:12:00Z", message: null, proposition: [], coutEstime: null,
  historique: [{ etat: "SOUMISE", le: "2026-12-03T14:12:00Z", message: null }], avisCourriel: false, coutService: null };
const DETAIL_ACCEPTEE: DetailDemande = { ...DETAIL_SOUMISE, id: "d2", typeTraiteurId: "t-bbq", personnes: 60, restrictions: null,
  remarques: null, demandeur: null, etat: "ACCEPTEE", message: "Confirmé", avisCourriel: true,
  proposition: [{ nature: "METS", objetId: "m-burger", nom: "Burgers", quantite: 60, uniteId: null },
    { nature: "DENREE", objetId: "c-cafe", nom: "Café", quantite: 1.5, uniteId: "u-kg" }],
  coutEstime: { montant: 312.4, estPartiel: false },
  historique: [{ etat: "SOUMISE", le: "2026-12-03T14:12:00Z", message: null }, { etat: "ACCEPTEE", le: "2026-12-04T09:00:00Z",
    message: "Confirmé" }] };
const DONNEES: DonneesTraiteur = { demandesSite: [SOUMISE, ACCEPTEE], details: [DETAIL_SOUMISE, DETAIL_ACCEPTEE],
  mets: [{ id: "m-muffin", nom: "Muffins" }, { id: "m-burger", nom: "Burgers" }],
  denrees: [{ id: "c-cafe", nom: "Café moulu", unitePrincipaleId: "u-kg" }, { id: "c-the", nom: "Thé noir", unitePrincipaleId: "u-kg" }],
  parametres: { delaiMinimalHeures: 72, avisCourrielResident: false, version: 3 } };

function rendre(chemin = "/site/traiteur", donnees: DonneesTraiteur = DONNEES, permissions: readonly string[] = ["traiteur.examiner",
  "traiteur.parametrer"]) {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "traiteur.lire", ...permissions];
  const traiteur = new TraiteurMemoire(donnees);
  return { ...rendreRoute(chemin, { traiteur, configuration }), traiteur };
}

const SITE = "/site/traiteur?siteId=s-lac";

describe("PageDemandesTraiteur — liste", () => {
  it("fait d'abord choisir le site, puis affiche les demandes à examiner ; conforme", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, traiteur } = rendre();
    const choix = await screen.findByRole("form", { name: "Site examiné" });
    expect(screen.getByText("Choisissez un site pour afficher ses demandes.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.selectOptions(within(choix).getByLabelText("Site (obligatoire)"), "s-lac");

    // Act
    await utilisateur.click(within(choix).getByRole("button", { name: "Afficher" }));

    // Assert
    const tableau = await screen.findByRole("table", { name: "Demandes du site" });
    expect(within(tableau).getByRole("button", { name: "Examiner : Pause-café, 18 pers." })).toBeInTheDocument();
    expect(tableau).toHaveTextContent("Alex Morin");
    expect(await screen.findByRole("tab", { name: "À examiner (1)", selected: true })).toBeInTheDocument();
    expect(traiteur.lectures[0]).toEqual({ siteId: "s-lac", etats: ["SOUMISE", "PRECISION_DEMANDEE"], page: 1 });
    expect(await violations(container)).toEqual([]);
  });

  it("change d'onglet au clavier et nomme le demandeur inconnu", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(SITE);
    await screen.findByRole("table", { name: "Demandes du site" });
    screen.getByRole("tab", { name: /À examiner/ }).focus();

    // Act
    await utilisateur.keyboard("{ArrowRight}");

    // Assert
    expect(await screen.findByRole("tab", { name: "Acceptées", selected: true })).toHaveFocus();
    expect(await screen.findByRole("button", { name: "Examiner : BBQ, 60 pers." })).toBeInTheDocument();
    expect(screen.getByRole("table")).toHaveTextContent("Demandeur inconnu");
    await utilisateur.keyboard("{End}");
    expect(await screen.findByText("Aucune demande dans cet onglet.")).toBeInTheDocument();
    await utilisateur.keyboard("{Home}{ArrowLeft}{Enter}");
    expect(screen.getByRole("tab", { name: "Refusées ou annulées", selected: true })).toHaveFocus();
  });

  it("ouvre un onglet au clic et pagine ses demandes", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const nombreuses = Array.from({ length: 11 }, (_valeur, rang) => ({ ...ACCEPTEE, id: `a${String(rang)}`, personnes: rang + 1 }));
    rendre(SITE, { ...DONNEES, demandesSite: nombreuses });
    await utilisateur.click(await screen.findByRole("tab", { name: "Acceptées" }));
    await screen.findByRole("button", { name: "Examiner : BBQ, 1 pers." });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await screen.findByRole("button", { name: "Examiner : BBQ, 11 pers." })).toBeInTheDocument();
  });

  it("signale une panne de lecture des demandes du site", async () => {
    // Act
    rendre(SITE, { ...DONNEES, pannes: { demandes: new ErreurApi(500, "commun.erreur-interne") } });

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Une erreur inattendue s'est produite.");
  });

  it("signale une panne des références et cache les paramètres sans permission", async () => {
    // Act
    rendre(SITE, { pannes: { references: new ErreurApi(500, "commun.erreur-interne") } }, []);

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Une erreur inattendue s'est produite.");
    expect(screen.queryByRole("button", { name: "Paramètres" })).toBeNull();
  });
});

describe("PageDemandesTraiteur — détail et décisions", () => {
  it("ouvre le détail d'une demande à examiner : demandeur, restrictions, remarques, proposition vide ; conforme", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(SITE);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Examiner : Pause-café, 18 pers." }));

    // Assert
    const detail = await screen.findByRole("region", { name: "Détail de la demande" });
    expect(await within(detail).findByRole("heading", { level: 2, name: "Pause-café · 18 pers." })).toBeInTheDocument();
    expect(detail).toHaveTextContent("Alex Morin · demandée le");
    expect(detail).toHaveTextContent("Restrictions : 2 sans gluten");
    expect(detail).toHaveTextContent("Remarques : Muffins aux bleuets");
    expect(within(detail).getByText("Aucun article proposé pour l'instant.")).toBeInTheDocument();
    expect(within(detail).getByRole("button", { name: "Estimer le coût" })).toBeDisabled();
    expect(detail).toHaveTextContent("Avis au résident par courriel : non");
    expect(screen.getByRole("row", { current: true })).toHaveTextContent("Alex Morin");
    expect(await violations(container)).toEqual([]);
  });

  it("compose une proposition (mets, denrée), en change et en retire une ligne, puis l'estime et l'accepte", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, traiteur } = rendre(`${SITE}&demande=d1`, { ...DONNEES, estimation: { montant: 45.5, estPartiel: true } });
    const detail = await screen.findByRole("region", { name: "Détail de la demande" });
    await within(detail).findByRole("option", { name: "Muffins" });
    await utilisateur.selectOptions(within(detail).getByLabelText("Mets"), "m-muffin");
    await utilisateur.click(within(detail).getByRole("button", { name: "Ajouter le mets" }));
    await utilisateur.type(within(detail).getByLabelText("Rechercher une denrée"), "ca");
    await within(detail).findByRole("option", { name: "Café moulu" });
    await utilisateur.selectOptions(within(detail).getByLabelText("Denrée"), "c-cafe");
    await utilisateur.click(within(detail).getByRole("button", { name: "Ajouter la denrée" }));
    await utilisateur.clear(within(detail).getByLabelText("Quantité, Café moulu (kg)"));
    await utilisateur.type(within(detail).getByLabelText("Quantité, Café moulu (kg)"), "2");
    await utilisateur.click(within(detail).getByRole("button", { name: "Estimer le coût" }));
    expect(await within(detail).findByText(/Coût estimé partiel : 45,50\s\$/)).toBeInTheDocument();
    expect(traiteur.estimations[0]).toMatchObject({ siteId: "s-lac", date: "2026-12-10" });
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(within(detail).getByLabelText("Message au résident"), "Livraison à 9 h 45");

    // Act
    await utilisateur.click(within(detail).getByRole("button", { name: "Accepter" }));

    // Assert
    expect(await screen.findByText("Demande acceptée. Le résident en est avisé dans ses demandes.")).toBeInTheDocument();
    expect(traiteur.decisions[0]).toEqual({ demandeId: "d1", decision: "ACCEPTER", message: "Livraison à 9 h 45", proposition: [
      { nature: "METS", objetId: "m-muffin", nom: "Muffins", quantite: "18", uniteId: null },
      { nature: "DENREE", objetId: "c-cafe", nom: "Café moulu", quantite: "2", uniteId: "u-kg" }] });
    expect(await within(detail).findByText("Acceptée")).toBeInTheDocument();
  });

  it("retire une ligne, ce qui efface l'estimation, et refuse une acceptation sans proposition", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(`${SITE}&demande=d1`);
    const detail = await screen.findByRole("region", { name: "Détail de la demande" });
    await within(detail).findByRole("option", { name: "Muffins" });
    await utilisateur.selectOptions(within(detail).getByLabelText("Mets"), "m-muffin");
    await utilisateur.click(within(detail).getByRole("button", { name: "Ajouter le mets" }));
    await utilisateur.click(within(detail).getByRole("button", { name: "Estimer le coût" }));
    await within(detail).findByText(/Coût estimé : 61,20/);
    await utilisateur.click(within(detail).getByRole("button", { name: "Retirer Muffins" }));

    // Act
    await utilisateur.click(within(detail).getByRole("button", { name: "Accepter" }));

    // Assert
    expect(within(detail).queryByText(/Coût estimé/)).toBeNull();
    expect(await within(detail).findByText("Proposez au moins un mets ou une denrée avant d'accepter.")).toBeInTheDocument();
  });

  it("reprend la proposition déjà saisie et n'offre plus d'ajout à trente articles", async () => {
    // Arrange
    const pleine = Array.from({ length: 30 }, (_valeur, rang) => ({ nature: "METS" as const, objetId: `m${String(rang)}`,
      nom: `Mets ${String(rang + 1)}`, quantite: 18, uniteId: null }));

    // Act
    rendre(`${SITE}&demande=d1`, { ...DONNEES, details: [{ ...DETAIL_SOUMISE, proposition: pleine }] });

    // Assert
    const detail = await screen.findByRole("region", { name: "Détail de la demande" });
    expect(await within(detail).findByText("Une proposition compte au plus 30 articles.")).toBeInTheDocument();
    expect(within(detail).getByLabelText("Quantité, Mets 30 (portions)")).toHaveValue(18);
    expect(within(detail).queryByRole("button", { name: "Ajouter le mets" })).toBeNull();
  });

  it("parcourt les pages du bottin des mets", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const mets = Array.from({ length: 11 }, (_valeur, rang) => ({ id: `m${String(rang)}`, nom: `Mets ${String(rang + 1)}` }));
    rendre(`${SITE}&demande=d1`, { ...DONNEES, mets });
    const detail = await screen.findByRole("region", { name: "Détail de la demande" });
    await within(detail).findByRole("option", { name: "Mets 1" });

    // Act
    await utilisateur.click(within(detail).getByRole("button", { name: "Mets suivants" }));

    // Assert
    expect(await within(detail).findByRole("option", { name: "Mets 11" })).toBeInTheDocument();
    await utilisateur.click(within(detail).getByRole("button", { name: "Mets précédents" }));
    expect(await within(detail).findByRole("option", { name: "Mets 1" })).toBeInTheDocument();
  });

  it("nomme l'erreur d'une ligne de la proposition et signale une panne d'estimation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(`${SITE}&demande=d1`, { ...DONNEES, pannes: { estimation: new ErreurApi(500, "commun.erreur-interne"),
      decision: new ErreurApi(400, "commun.validation.invalide", [{ champ: "proposition[0].quantite",
        code: "traiteur.proposition.quantite-invalide" }]) } });
    const detail = await screen.findByRole("region", { name: "Détail de la demande" });
    await within(detail).findByRole("option", { name: "Muffins" });
    await utilisateur.selectOptions(within(detail).getByLabelText("Mets"), "m-muffin");
    await utilisateur.click(within(detail).getByRole("button", { name: "Ajouter le mets" }));
    await utilisateur.click(within(detail).getByRole("button", { name: "Estimer le coût" }));
    expect(await within(detail).findByRole("alert")).toHaveTextContent("Une erreur inattendue s'est produite.");

    // Act
    await utilisateur.click(within(detail).getByRole("button", { name: "Accepter" }));

    // Assert
    const quantite = within(detail).getByLabelText("Quantité, Muffins (portions)");
    await waitFor(() => { expect(quantite).toHaveAttribute("aria-invalid", "true"); });
    expect(quantite).toHaveAccessibleDescription("Indiquez une quantité supérieure à 0 et d'au plus 100 000.");
  });

  it("demande une précision : le message est exigé, puis l'état change", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { traiteur } = rendre(`${SITE}&demande=d1`);
    const detail = await screen.findByRole("region", { name: "Détail de la demande" });
    await utilisateur.click(await within(detail).findByRole("button", { name: "Demander une précision" }));
    const message = within(detail).getByLabelText("Message au résident");
    await waitFor(() => { expect(message).toHaveAttribute("aria-invalid", "true"); });
    expect(message).toHaveAccessibleDescription(/Écrivez un message au résident\./);
    await utilisateur.type(message, "Quel local exactement ?");

    // Act
    await utilisateur.click(within(detail).getByRole("button", { name: "Demander une précision" }));

    // Assert
    expect(await screen.findByText("Précision demandée au résident.")).toBeInTheDocument();
    expect(traiteur.decisions[0]).toMatchObject({ decision: "DEMANDER_PRECISION", message: "Quel local exactement ?" });
    expect(await within(detail).findByText("Précision demandée : Quel local exactement ?")).toBeInTheDocument();
    expect(within(detail).queryByRole("button", { name: "Accepter" })).toBeNull();
    expect(within(detail).getByRole("button", { name: "Refuser avec un motif" })).toBeInTheDocument();
  });

  it("refuse avec un motif dans une modale conforme, puis porte le focus sur le détail, la commande ayant disparu", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, traiteur } = rendre(`${SITE}&demande=d1`);
    const detail = await screen.findByRole("region", { name: "Détail de la demande" });
    await utilisateur.click(await within(detail).findByRole("button", { name: "Refuser avec un motif" }));
    const modale = await screen.findByRole("dialog", { name: "Refuser la demande" });
    await utilisateur.click(within(modale).getByRole("button", { name: "Refuser la demande" }));
    expect(await within(modale).findByText("Écrivez un message au résident.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(within(modale).getByLabelText("Motif du refus (obligatoire)"), "Délai trop court");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Refuser la demande" }));

    // Assert
    expect(await screen.findByText("Demande refusée. Le résident lira le motif dans ses demandes.")).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).toBeNull();
    expect(traiteur.decisions[0]).toMatchObject({ demandeId: "d1", decision: "REFUSER", message: "Délai trop court", proposition: [] });
    expect(within(detail).queryByRole("button", { name: "Refuser avec un motif" })).toBeNull();
    expect(screen.getByRole("region", { name: "Détail de la demande" })).toHaveFocus();
  });

  it("ferme la modale de refus sans rien décider", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { traiteur } = rendre(`${SITE}&demande=d1`);
    await utilisateur.click(await screen.findByRole("button", { name: "Refuser avec un motif" }));
    const modale = await screen.findByRole("dialog", { name: "Refuser la demande" });

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Fermer" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).toBeNull(); });
    expect(traiteur.decisions).toEqual([]);
    expect(screen.getByRole("button", { name: "Refuser avec un motif" })).toHaveFocus();
  });

  it("montre la proposition retenue et son coût figé d'une demande acceptée, puis la marque servie", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, traiteur } = rendre(`${SITE}&onglet=acceptees&demande=d2`);
    const detail = await screen.findByRole("region", { name: "Détail de la demande" });
    const retenue = await within(detail).findByRole("region", { name: "Proposition retenue" });
    expect(retenue).toHaveTextContent("Burgers : 60 portions");
    expect(retenue).toHaveTextContent("Café : 1.5 kg");
    expect(retenue).toHaveTextContent(/Coût estimé : 312,40\s\$/);
    expect(detail).toHaveTextContent("Demandeur inconnu");
    expect(detail).toHaveTextContent("Restrictions : aucune");
    expect(detail).toHaveTextContent("Message du chef : Confirmé");
    expect(detail).toHaveTextContent("Avis au résident par courriel : oui");
    expect(within(detail).getByText("Historique de la demande")).toBeInTheDocument();
    expect(detail).toHaveTextContent("Acceptée, le");
    expect(detail).toHaveTextContent("— Confirmé");
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(detail).getByRole("button", { name: "Marquer comme servie" }));

    // Assert
    expect(await screen.findByText("Demande servie : la sortie d'inventaire est enregistrée.")).toBeInTheDocument();
    expect(traiteur.services).toEqual(["d2"]);
  });

  it.each([[{ montant: null, estPartiel: false }, "Le coût n'est pas affiché : vous n'avez pas accès aux coûts de ce site."],
    [{ montant: 10, estPartiel: true }, "Coût estimé partiel"]])("écrit le coût figé %j", async (coutEstime, attendu) => {
    // Act
    rendre(`${SITE}&onglet=acceptees&demande=d2`, { ...DONNEES, details: [{ ...DETAIL_ACCEPTEE, coutEstime }] });

    // Assert
    expect(await screen.findByText(new RegExp(attendu))).toBeInTheDocument();
  });

  it("montre le coût de revient d'une demande servie et la référence de son imputation ; conforme", async () => {
    // Arrange
    const servie: DetailDemande = { ...DETAIL_ACCEPTEE, etat: "SERVIE", coutService: { reference: "TRAITEUR-1A2B3C4D",
      categorie: "CONSOMMATION", etabliLe: "2026-12-10T15:00:00Z", valeurSorties: 9, forfaitParPersonne: 2.5, personnes: 60,
      montant: 159 } };

    // Act
    const { container } = rendre(`${SITE}&onglet=acceptees&demande=d2`, { ...DONNEES, details: [servie] });

    // Assert
    const cout = await screen.findByRole("region", { name: "Coût du service" });
    expect(cout).toHaveTextContent(/Sorties d'inventaire\s*9,00\s\$/);
    expect(cout).toHaveTextContent(/2,50\s\$ × 60 personnes/);
    expect(cout).toHaveTextContent(/Coût de revient\s*159,00\s\$/);
    expect(cout).toHaveTextContent("Imputé au budget du site en charge interne, référence TRAITEUR-1A2B3C4D.");
    expect(cout).toHaveTextContent("Établi le");
    expect(screen.queryByRole("button", { name: "Marquer comme servie" })).toBeNull();
    expect(await violations(container)).toEqual([]);
  });

  it.each([
    [{ montant: null, valeurSorties: null, forfaitParPersonne: null, personnes: null, categorie: "ENGAGEMENT" as const },
      /Les montants ne sont pas affichés.*en engagement, référence TRAITEUR-1A2B3C4D\./],
    [{ montant: 120, valeurSorties: 120, forfaitParPersonne: 0, personnes: 60, categorie: "AUCUNE" as const },
      /Non imputé au budget \(référence TRAITEUR-1A2B3C4D\)\./],
    [{ montant: 0, valeurSorties: 0, forfaitParPersonne: 0, personnes: 60, categorie: "CONSOMMATION" as const },
      /Coût nul : rien n'est imputé au budget \(référence TRAITEUR-1A2B3C4D\)\./],
  ])("écrit le coût du service %j", async (partiel, attendu) => {
    // Arrange
    const servie: DetailDemande = { ...DETAIL_ACCEPTEE, etat: "SERVIE", coutService: { reference: "TRAITEUR-1A2B3C4D",
      etabliLe: "2026-12-10T15:00:00Z", ...partiel } };

    // Act
    rendre(`${SITE}&onglet=acceptees&demande=d2`, { ...DONNEES, details: [servie] });

    // Assert
    const cout = await screen.findByRole("region", { name: "Coût du service" });
    expect(cout).toHaveTextContent(attendu);
  });

  it("signale une panne du service", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(`${SITE}&onglet=acceptees&demande=d2`, { ...DONNEES, pannes: { service: new ErreurApi(409,
      "traiteur.demande.transition-invalide") } });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Marquer comme servie" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Cette demande a changé d'état entre-temps");
  });

  it("en simple lecture, ne propose ni décision ni service", async () => {
    // Act
    rendre(`${SITE}&onglet=acceptees&demande=d2`, DONNEES, []);

    // Assert
    expect(await screen.findByRole("region", { name: "Proposition retenue" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Marquer comme servie" })).toBeNull();
    expect(screen.queryByRole("button", { name: "Refuser avec un motif" })).toBeNull();
  });

  it("dit qu'une demande est introuvable, puis ferme le détail", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(`${SITE}&demande=inconnue&page=x`);
    expect(await screen.findByText("Cette demande est introuvable.")).toBeInTheDocument();

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Fermer le détail" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("region", { name: "Détail de la demande" })).toBeNull(); });
  });
});

describe("PageDemandesTraiteur — paramètres", () => {
  it("enregistre le délai minimal dans une modale conforme", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, traiteur } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres" }));
    const modale = await screen.findByRole("dialog", { name: "Paramètres du service de traiteur" });
    const delai = await within(modale).findByLabelText("Délai minimal en heures (obligatoire)");
    expect(delai).toHaveValue(72);
    expect(await violations(container)).toEqual([]);
    await utilisateur.clear(delai);
    await utilisateur.type(delai, "48");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).toBeNull(); });
    expect(traiteur.remplacements).toEqual([{ saisie: { delaiMinimalHeures: "48", avisCourrielResident: false }, version: 3 }]);
    expect(screen.getByRole("button", { name: "Paramètres" })).toHaveFocus();
  });

  it("active l'avis au résident par courriel, case décrite par son aide", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, traiteur } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres" }));
    const modale = await screen.findByRole("dialog", { name: "Paramètres du service de traiteur" });
    const avis = await within(modale).findByRole("checkbox", { name: "Aviser les résidents par courriel" });
    expect(avis).not.toBeChecked();
    expect(avis).toHaveAccessibleDescription(/Désactivé, aucune adresse n'est recueillie/);
    await utilisateur.click(avis);
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).toBeNull(); });
    expect(traiteur.remplacements).toEqual([{ saisie: { delaiMinimalHeures: "72", avisCourrielResident: true }, version: 3 }]);
  });

  it("nomme un délai invalide", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres" }));
    const modale = await screen.findByRole("dialog", { name: "Paramètres du service de traiteur" });
    const delai = await within(modale).findByLabelText("Délai minimal en heures (obligatoire)");
    await utilisateur.clear(delai);
    await utilisateur.type(delai, "900");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    expect(await within(modale).findByText("Indiquez un délai de 0 à 720 heures.")).toBeInTheDocument();
  });

  it("nomme l'auteur d'un conflit de version, recharge sans effacer la saisie, puis enregistre", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { traiteur } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres" }));
    const modale = await screen.findByRole("dialog", { name: "Paramètres du service de traiteur" });
    const delai = await within(modale).findByLabelText("Délai minimal en heures (obligatoire)");
    traiteur.modifierParAutrui(96);
    await utilisateur.clear(delai);
    await utilisateur.type(delai, "48");
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les paramètres" }));
    expect(await within(modale).findByText(/Autre administratrice/)).toBeInTheDocument();

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: /Recharger/ }));

    // Assert
    expect(await within(modale).findByText("Version courante : délai minimal de 96 h. Votre saisie est conservée.")).toBeInTheDocument();
    expect(delai).toHaveValue(48);
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les paramètres" }));
    await waitFor(() => { expect(screen.queryByRole("dialog")).toBeNull(); });
    expect(traiteur.remplacements).toEqual([{ saisie: { delaiMinimalHeures: "48", avisCourrielResident: false }, version: 4 }]);
  });

  it("signale une panne de lecture des paramètres", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre("/site/traiteur", { pannes: { parametres: new ErreurApi(500, "commun.erreur-interne") } });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres" }));

    // Assert
    expect(await within(await screen.findByRole("dialog")).findByRole("alert")).toHaveTextContent("Une erreur inattendue s'est produite.");
  });
});

describe("PageDemandesTraiteur — imputation au budget", () => {
  const IMPUTATION = { categorie: "CONSOMMATION" as const, forfaits: [{ typeTraiteurId: "t-bbq", montantParPersonne: 4.25 },
    { typeTraiteurId: "t-retire", montantParPersonne: 9 }], version: 2 };

  async function ouvrirOnglet(utilisateur: ReturnType<typeof userEvent.setup>) {
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres" }));
    const modale = await screen.findByRole("dialog", { name: "Paramètres du service de traiteur" });
    await utilisateur.click(within(modale).getByRole("tab", { name: "Imputation au budget" }));
    return modale;
  }

  it("enregistre la catégorie et un forfait par type en vigueur dans un onglet conforme", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, traiteur } = rendre("/site/traiteur", { ...DONNEES, imputation: IMPUTATION });
    const modale = await ouvrirOnglet(utilisateur);
    const pause = await within(modale).findByLabelText("Forfait par personne : Pause-café");
    expect(within(modale).getByRole("tab", { name: "Imputation au budget", selected: true })).toBeInTheDocument();
    expect(pause).toHaveValue(null);
    expect(within(modale).getByLabelText("Forfait par personne : BBQ")).toHaveValue(4.25);
    expect(within(modale).queryByLabelText("Forfait par personne : Type retiré")).toBeNull();
    expect(within(modale).getByLabelText("Catégorie budgétaire (obligatoire)")).toHaveAccessibleDescription(/Engagement : montant réservé/);
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(pause, "12.5");
    await utilisateur.selectOptions(within(modale).getByLabelText("Catégorie budgétaire (obligatoire)"), "ENGAGEMENT");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer l'imputation" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).toBeNull(); });
    expect(traiteur.remplacementsImputation).toEqual([{ version: 2, saisie: { categorie: "ENGAGEMENT", forfaits: [
      { typeTraiteurId: "t-pause", montantParPersonne: "12.5" }, { typeTraiteurId: "t-bbq", montantParPersonne: "4.25" }] } }]);
  });

  it("nomme le forfait invalide sur son champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre();
    const modale = await ouvrirOnglet(utilisateur);
    await utilisateur.type(await within(modale).findByLabelText("Forfait par personne : BBQ"), "1000.5");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer l'imputation" }));

    // Assert
    const champ = within(modale).getByLabelText("Forfait par personne : BBQ");
    expect(await within(modale).findByText("Indiquez un forfait de 0 à 1 000 $, deux décimales au plus.")).toBeInTheDocument();
    expect(champ).toHaveAttribute("aria-invalid", "true");
    expect(champ).toHaveAccessibleDescription("Indiquez un forfait de 0 à 1 000 $, deux décimales au plus.");
    expect(within(modale).getByLabelText("Forfait par personne : Pause-café")).toHaveAttribute("aria-invalid", "false");
    expect(await violations(container)).toEqual([]);
  });

  it("nomme l'auteur d'un conflit, recharge sans effacer la saisie, puis enregistre sur la version relue", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { traiteur } = rendre("/site/traiteur", { ...DONNEES, imputation: IMPUTATION });
    const modale = await ouvrirOnglet(utilisateur);
    const pause = await within(modale).findByLabelText("Forfait par personne : Pause-café");
    traiteur.modifierImputationParAutrui();
    await utilisateur.type(pause, "3");
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer l'imputation" }));
    expect(await within(modale).findByText(/Autre administratrice/)).toBeInTheDocument();

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: /Recharger/ }));

    // Assert
    expect(await within(modale).findByText("Version courante relue. Votre saisie est conservée.")).toBeInTheDocument();
    expect(pause).toHaveValue(3);
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer l'imputation" }));
    await waitFor(() => { expect(screen.queryByRole("dialog")).toBeNull(); });
    expect(traiteur.remplacementsImputation.map((remplacement) => remplacement.version)).toEqual([3]);
  });

  it("dit qu'aucun type n'est en vigueur : seule la catégorie s'applique", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const references = { ...REFERENCES_TRAITEUR, typesTraiteur: REFERENCES_TRAITEUR.typesTraiteur.filter((type) => !type.estEnVigueur) };
    const { traiteur } = rendre("/site/traiteur", { ...DONNEES, references });
    const modale = await ouvrirOnglet(utilisateur);
    expect(await within(modale).findByText("Aucun type de service n'est en vigueur : seule la catégorie s'applique.")).toBeInTheDocument();

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer l'imputation" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).toBeNull(); });
    expect(traiteur.remplacementsImputation).toEqual([{ version: 0, saisie: { categorie: "CONSOMMATION", forfaits: [] } }]);
  });

  it("revient à l'onglet du délai et signale une panne de lecture de l'imputation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre("/site/traiteur", { ...DONNEES, pannes: { imputation: new ErreurApi(500, "commun.erreur-interne") } });
    const modale = await ouvrirOnglet(utilisateur);
    expect(await within(modale).findByRole("alert")).toHaveTextContent("Une erreur inattendue s'est produite.");

    // Act
    await utilisateur.click(within(modale).getByRole("tab", { name: "Délai et avis" }));

    // Assert
    expect(await within(modale).findByLabelText("Délai minimal en heures (obligatoire)")).toHaveValue(72);
    expect(within(modale).queryByRole("alert")).toBeNull();
  });
});
