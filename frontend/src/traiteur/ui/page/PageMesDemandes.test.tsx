import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { rendreRoute } from "../../../test/rendu";
import { REFERENCES_TRAITEUR, TraiteurMemoire, type DonneesTraiteur } from "../../../test/TraiteurMemoire";
import type { MaDemande } from "../../domaine/modele/Traiteur";

const EN_EXAMEN: MaDemande = { id: "d1", siteId: "s-lac", nomSite: "Camp Lac-Vert", typeTraiteurId: "t-pause", date: "2026-12-10",
  heure: "10:00", personnes: 18, lieu: "Salle de réunion B", restrictions: "2 sans gluten", remarques: null, etat: "SOUMISE", message: null,
  demandeeLe: "2026-12-03T14:12:00Z", courrielAvis: null };
const AVISEE: MaDemande = { ...EN_EXAMEN, id: "d4", personnes: 12, courrielAvis: "alex@exemple.test" };
const REFUSEE: MaDemande = { ...EN_EXAMEN, id: "d2", typeTraiteurId: "t-bbq", personnes: 60, lieu: "Terrain du camp", etat: "REFUSEE",
  message: "Délai trop court (72 h)" };
const ACCEPTEE: MaDemande = { ...EN_EXAMEN, id: "d3", personnes: 30, etat: "ACCEPTEE", message: "Confirmé ; livraison à 9 h 45." };

function configuration(): ConfigurationMemoire {
  const memoire = new ConfigurationMemoire();
  memoire.permissions = [...TOUTES_PERMISSIONS, "traiteur.demander"];
  return memoire;
}

function rendre(donnees: DonneesTraiteur = { mesDemandes: [EN_EXAMEN, REFUSEE, ACCEPTEE] }, chemin = "/resident/traiteur") {
  const traiteur = new TraiteurMemoire(donnees);
  const rendu = rendreRoute(chemin, { traiteur, configuration: configuration() });
  return { ...rendu, traiteur };
}

describe("PageMesDemandes", () => {
  it("présente une carte par demande : objet, moment et lieu, état et motif écrits ; conforme", async () => {
    // Act
    const { container } = rendre();

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Mes demandes" })).toBeInTheDocument();
    const carte = await screen.findByRole("article", { name: "BBQ · 60 pers." });
    expect(carte).toHaveTextContent("Terrain du camp · Camp Lac-Vert");
    expect(carte).toHaveTextContent("Refusée");
    expect(carte).toHaveTextContent("Motif : Délai trop court (72 h)");
    expect(within(carte).queryByRole("button")).toBeNull();
    expect(screen.getByRole("article", { name: "Pause-café · 30 pers." })).toHaveTextContent("Message du chef : Confirmé ; livraison à 9 h 45.");
    expect(screen.getByRole("link", { name: "Nouvelle demande" })).toHaveAttribute("href", "/resident/traiteur/nouvelle");
    expect(screen.getByRole("navigation", { name: "Fil d'Ariane" })).toHaveTextContent("Espace résident");
    expect(await violations(container)).toEqual([]);
  });

  it("dit qu'aucune demande n'a encore été faite", async () => {
    // Act
    rendre({ mesDemandes: [] });

    // Assert
    expect(await screen.findByText("Vous n'avez encore fait aucune demande de traiteur.")).toBeInTheDocument();
  });

  it("modifie une demande en examen dans une modale conforme, qui se ferme une fois enregistrée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, traiteur } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier la demande Pause-café · 18 pers." }));
    const modale = await screen.findByRole("dialog", { name: "Modifier la demande" });
    expect(within(modale).queryByLabelText("Site (obligatoire)")).toBeNull();
    expect(within(modale).getByLabelText("Restrictions alimentaires", { exact: false })).toHaveValue("2 sans gluten");
    expect(await violations(container)).toEqual([]);
    await utilisateur.clear(within(modale).getByLabelText("Nombre de personnes (obligatoire)"));
    await utilisateur.type(within(modale).getByLabelText("Nombre de personnes (obligatoire)"), "20");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les modifications" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).toBeNull(); });
    expect(traiteur.modifications[0]).toMatchObject({ demandeId: "d1", saisie: { personnes: "20", heure: "10:00", lieu: "Salle de réunion B",
      restrictions: "2 sans gluten", remarques: "" } });
    expect(screen.getByRole("button", { name: "Modifier la demande Pause-café · 18 pers." })).toHaveFocus();
  });

  it("nomme le champ refusé d'une modification", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ mesDemandes: [{ ...EN_EXAMEN, restrictions: null, remarques: "Muffins" }] });
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier la demande Pause-café · 18 pers." }));
    const modale = await screen.findByRole("dialog", { name: "Modifier la demande" });
    expect(within(modale).getByLabelText("Restrictions alimentaires")).toHaveValue("");
    expect(within(modale).getByLabelText("Mets souhaités ou remarques")).toHaveValue("Muffins");
    await utilisateur.clear(within(modale).getByLabelText("Lieu (obligatoire)"));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les modifications" }));

    // Assert
    expect(await within(modale).findByText("Indiquez le lieu, en 120 caractères au plus.")).toBeInTheDocument();
    expect(within(modale).getByLabelText("Lieu (obligatoire)")).toHaveAttribute("aria-invalid", "true");
  });

  it("montre l'adresse d'avis d'une demande en cours et la retire, ce qu'il annonce ; conforme", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, traiteur } = rendre({ mesDemandes: [AVISEE, { ...REFUSEE, courrielAvis: null }] });
    const carte = await screen.findByRole("article", { name: "Pause-café · 12 pers." });
    expect(carte).toHaveTextContent("Avis par courriel à alex@exemple.test");
    expect(screen.queryAllByRole("button", { name: /Retirer l'adresse d'avis/ })).toHaveLength(1);
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(carte).getByRole("button", { name: "Retirer l'adresse d'avis de la demande Pause-café · 12 pers." }));

    // Assert
    expect(await screen.findByText("Adresse retirée : vous ne recevrez plus d'avis par courriel pour cette demande.")).toBeInTheDocument();
    expect(traiteur.retraitsAvis).toEqual(["d4"]);
  });

  it("dit pourquoi le retrait de l'adresse d'avis est refusé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ mesDemandes: [AVISEE], pannes: { retraitAvis: new ErreurApi(409, "traiteur.demande.transition-invalide") } });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Retirer l'adresse d'avis de la demande Pause-café · 12 pers." }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Cette demande a changé d'état entre-temps");
  });

  it("garde l'adresse déjà donnée à la modification et exige de nouveau le consentement", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, traiteur } = rendre({ mesDemandes: [AVISEE] });
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier la demande Pause-café · 12 pers." }));
    const modale = await screen.findByRole("dialog", { name: "Modifier la demande" });
    const groupe = within(modale).getByRole("group", { name: "Avis par courriel (facultatif)" });
    expect(within(groupe).getByLabelText("Courriel pour être avisé")).toHaveValue("alex@exemple.test");
    const consentement = within(groupe).getByRole("checkbox", { name: "J'accepte de recevoir ces avis à cette adresse" });
    expect(consentement).not.toBeChecked();
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les modifications" }));
    expect(await within(groupe).findByText("Cochez la case pour consentir à recevoir les avis, ou retirez l'adresse."))
      .toBeInTheDocument();
    expect(consentement).toHaveAttribute("aria-invalid", "true");
    expect(consentement).toHaveAccessibleDescription(/Obligatoire si vous donnez une adresse.*Cochez la case/);
    expect(await violations(container)).toEqual([]);
    await utilisateur.click(consentement);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les modifications" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).toBeNull(); });
    expect(traiteur.modifications[0]?.saisie).toMatchObject({ courrielAvis: "alex@exemple.test", consentementAvis: true });
  });

  it("n'offre pas l'avis par courriel à la modification lorsque l'organisation ne l'offre pas", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier la demande Pause-café · 18 pers." }));

    // Assert
    const modale = await screen.findByRole("dialog", { name: "Modifier la demande" });
    expect(within(modale).queryByRole("group", { name: "Avis par courriel (facultatif)" })).toBeNull();
  });

  it("annule une demande acceptée après confirmation et l'annonce", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, traiteur } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Annuler la demande Pause-café · 30 pers." }));
    const modale = await screen.findByRole("dialog", { name: "Annuler la demande" });
    expect(modale).toHaveTextContent("Annuler la demande « Pause-café · 30 pers. » ?");
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Annuler la demande" }));

    // Assert
    expect(await screen.findByText("Demande « Pause-café · 30 pers. » annulée.")).toBeInTheDocument();
    expect(traiteur.annulations).toEqual(["d3"]);
    expect(screen.queryByRole("dialog")).toBeNull();
  });

  it("garde la modale d'annulation ouverte et dit pourquoi l'annulation est refusée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ mesDemandes: [ACCEPTEE], pannes: { annulation: new ErreurApi(409, "traiteur.demande.transition-invalide") } });
    await utilisateur.click(await screen.findByRole("button", { name: "Annuler la demande Pause-café · 30 pers." }));
    const modale = await screen.findByRole("dialog", { name: "Annuler la demande" });

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Annuler la demande" }));

    // Assert
    expect(await within(modale).findByRole("alert")).toHaveTextContent("Cette demande a changé d'état entre-temps");
  });

  it("ferme la modale d'annulation sans rien annuler", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { traiteur } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Annuler la demande Pause-café · 30 pers." }));
    const modale = await screen.findByRole("dialog", { name: "Annuler la demande" });

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Fermer" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).toBeNull(); });
    expect(traiteur.annulations).toEqual([]);
  });

  it("pagine les demandes", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ mesDemandes: Array.from({ length: 11 }, (_valeur, rang) => ({ ...EN_EXAMEN, id: `d${String(rang)}`, personnes: rang + 1 })) });
    await screen.findByRole("article", { name: "Pause-café · 1 pers." });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await screen.findByRole("article", { name: "Pause-café · 11 pers." })).toBeInTheDocument();
    expect(screen.queryByRole("article", { name: "Pause-café · 1 pers." })).toBeNull();
  });

  it("signale une panne de lecture des demandes ou des références", async () => {
    // Act
    rendre({ pannes: { mesDemandes: new ErreurApi(500, "commun.erreur-interne") } });

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Une erreur inattendue s'est produite.");
  });

  it("signale une panne des références", async () => {
    // Act
    rendre({ pannes: { references: new ErreurApi(403, "commun.securite.acces-refuse") } });

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("annonce la demande envoyée, puis renvoie à « Mes demandes » (anglais)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const traiteur = new TraiteurMemoire({ mesDemandes: [], references: { ...REFERENCES_TRAITEUR, unites: [] } });
    const { container } = rendreRoute("/resident/traiteur/nouvelle", { traiteur, configuration: configuration(), langue: "en-CA" });
    const formulaire = await screen.findByRole("form", { name: "New request" });
    await utilisateur.selectOptions(within(formulaire).getByLabelText("Type of service (required)"), "t-pause");
    await utilisateur.type(within(formulaire).getByLabelText("Date (required)"), "2026-12-20");
    await utilisateur.type(within(formulaire).getByLabelText("Time (required)"), "10:00");
    await utilisateur.type(within(formulaire).getByLabelText("Number of people (required)"), "18");
    await utilisateur.type(within(formulaire).getByLabelText("Location (required)"), "Room B");

    // Act
    await utilisateur.click(within(formulaire).getByRole("button", { name: "Send the request" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "My requests" })).toBeInTheDocument();
    expect(screen.getByText("Your request has been sent. It is under review; its status is shown below.")).toBeInTheDocument();
    expect(traiteur.depots[0]).toMatchObject({ siteId: "s-lac", typeTraiteurId: "t-pause", date: "2026-12-20", heure: "10:00",
      personnes: "18", lieu: "Room B" });
    expect(await violations(container)).toEqual([]);
  });
});
