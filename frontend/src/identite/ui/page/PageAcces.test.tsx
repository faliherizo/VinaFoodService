import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { AccesMemoire } from "../../../test/AccesMemoire";
import { AnnuaireMemoire } from "../../../test/AnnuaireMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { Role, Utilisateur } from "../../domaine/modele/Acces";

const CHEMIN = "/administration/acces";
const CONSEILLERE: Role = { id: "r-1", code: "pharmacienne-atb", nom: "Pharmacienne ATB", permissions: ["patient.lire"] };
const JEANNE: Utilisateur = { id: "u-1", sujet: "jtremblay", nomAffiche: "Jeanne Tremblay", estActif: true };
const MARC: Utilisateur = { id: "u-2", sujet: "mroy", nomAffiche: "Marc Roy", estActif: false };
const LUCIE: Utilisateur = { id: "u-3", sujet: "lcote", nomAffiche: "Lucie Côté", estActif: true };
const HULL = { id: "i-hull", code: "HULL", nom: "Hôpital de Hull" };

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

async function ouvrir(nom: string, acces: AccesMemoire) {
  const utilisateur = userEvent.setup();
  const rendu = rendreRoute(CHEMIN, { acces });
  await utilisateur.click(await screen.findByRole("button", { name: nom }));
  return { utilisateur, ...rendu };
}

describe("PageAcces", () => {
  it("liste les rôles et les utilisateurs du tenant", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { acces: new AccesMemoire([CONSEILLERE], [JEANNE, MARC]) });

    // Assert
    expect(await screen.findByText("pharmacienne-atb — Pharmacienne ATB : patient.lire")).toBeInTheDocument();
    expect(await screen.findByRole("cell", { name: "Jeanne Tremblay (jtremblay)" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Désactiver Jeanne Tremblay" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Réactiver Marc Roy" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("indique l'absence de rôle et d'utilisateur", async () => {
    // Act
    rendreRoute(CHEMIN);

    // Assert
    expect(await screen.findByText("Aucun rôle n'est défini pour votre organisation.")).toBeInTheDocument();
    expect(await screen.findByText("Aucun utilisateur n'est inscrit.")).toBeInTheDocument();
  });

  it("annonce un refus de lecture des rôles et des utilisateurs", async () => {
    // Arrange
    const acces = new AccesMemoire();
    acces.listerRoles = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
    acces.listerUtilisateurs = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));

    // Act
    rendreRoute(CHEMIN, { acces });

    // Assert
    await waitFor(() => { expect(screen.getAllByRole("alert")).toHaveLength(2); });
  });

  it("pagine les utilisateurs", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { acces: new AccesMemoire([], [JEANNE, MARC, LUCIE]) });
    await screen.findByRole("cell", { name: "Jeanne Tremblay (jtremblay)" });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "Lucie Côté (lcote)" })).toBeInTheDocument();
  });

  it("crée un rôle avec les permissions cochées", async () => {
    // Arrange
    const acces = new AccesMemoire();
    const { utilisateur, container } = await ouvrir("Nouveau rôle", acces);
    await utilisateur.type(within(modale()).getByLabelText("Code"), "Pharmacienne-ATB");
    await utilisateur.type(within(modale()).getByLabelText("Nom"), "Pharmacienne ATB");
    await utilisateur.click(await within(modale()).findByRole("checkbox", { name: "patient.lire" }));
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le rôle" }));

    // Assert
    expect(await screen.findByText("pharmacienne-atb — Pharmacienne ATB : patient.lire")).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("explique qu'il faut cocher au moins une permission", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Nouveau rôle", new AccesMemoire());
    await utilisateur.type(within(modale()).getByLabelText("Code"), "vide");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le rôle" }));

    // Assert
    expect(await within(modale()).findByText("Cochez au moins une permission.")).toBeInTheDocument();
    expect(within(modale()).getByRole("group", { name: "Permissions accordées" }))
      .toHaveAccessibleDescription("Cochez au moins une permission.");
  });

  it("inscrit un utilisateur", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Nouvel utilisateur", new AccesMemoire());
    await utilisateur.type(within(modale()).getByLabelText("Identifiant de connexion"), "jtremblay");
    await utilisateur.type(within(modale()).getByLabelText("Nom affiché"), "Jeanne Tremblay");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Inscrire l'utilisateur" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "Jeanne Tremblay (jtremblay)" })).toBeInTheDocument();
  });

  it("explique un identifiant de connexion manquant", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Nouvel utilisateur", new AccesMemoire());

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Inscrire l'utilisateur" }));

    // Assert
    expect(await within(modale()).findByText("Saisissez l'identifiant de connexion, sans espace.")).toBeInTheDocument();
  });

  it("désactive un utilisateur", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { acces: new AccesMemoire([], [JEANNE]) });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Désactiver Jeanne Tremblay" }));

    // Assert
    expect(await screen.findByRole("button", { name: "Réactiver Jeanne Tremblay" })).toBeInTheDocument();
    expect(screen.getByRole("cell", { name: "Désactivé" })).toBeInTheDocument();
  });

  it("annonce un refus de changement d'état", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const acces = new AccesMemoire([], [JEANNE]);
    acces.changerEtat = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
    rendreRoute(CHEMIN, { acces });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Désactiver Jeanne Tremblay" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("attribue un rôle limité à une installation puis le retire", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrir("Accès de Jeanne Tremblay", new AccesMemoire([CONSEILLERE], [JEANNE], [HULL]));
    expect(await within(modale()).findByText("Aucun rôle n'est attribué à cet utilisateur.")).toBeInTheDocument();
    await within(within(modale()).getByLabelText("Rôle")).findByRole("option", { name: "pharmacienne-atb — Pharmacienne ATB" });
    await utilisateur.selectOptions(within(modale()).getByLabelText("Rôle"), "pharmacienne-atb — Pharmacienne ATB");
    await within(within(modale()).getByLabelText("Portée")).findByRole("option", { name: "HULL — Hôpital de Hull" });
    await utilisateur.selectOptions(within(modale()).getByLabelText("Portée"), "HULL — Hôpital de Hull");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Attribuer le rôle" }));
    expect(await within(modale()).findByText(/pharmacienne-atb — HULL/)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retirer le rôle pharmacienne-atb" }));

    // Assert
    expect(await within(modale()).findByText("Aucun rôle n'est attribué à cet utilisateur.")).toBeInTheDocument();
  });

  it("affiche une attribution pour toute l'organisation", async () => {
    // Arrange
    const acces = new AccesMemoire([CONSEILLERE], [JEANNE]);
    acces.attributions.set(JEANNE.id, [{ id: "a-1", roleId: CONSEILLERE.id, codeRole: "pharmacienne-atb", installationId: null }]);

    // Act
    await ouvrir("Accès de Jeanne Tremblay", acces);

    // Assert
    expect(await within(modale()).findByText(/pharmacienne-atb — Toute l'organisation/)).toBeInTheDocument();
  });

  it("affiche l'identifiant d'une installation inconnue de la liste", async () => {
    // Arrange
    const acces = new AccesMemoire([CONSEILLERE], [JEANNE]);
    acces.attributions.set(JEANNE.id, [{ id: "a-1", roleId: CONSEILLERE.id, codeRole: "pharmacienne-atb", installationId: "i-x" }]);

    // Act
    await ouvrir("Accès de Jeanne Tremblay", acces);

    // Assert
    expect(await within(modale()).findByText(/pharmacienne-atb — i-x/)).toBeInTheDocument();
  });

  it("explique un rôle manquant à l'attribution", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Accès de Jeanne Tremblay", new AccesMemoire([CONSEILLERE], [JEANNE]));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Attribuer le rôle" }));

    // Assert
    expect(await within(modale()).findByText("Choisissez un rôle.")).toBeInTheDocument();
  });

  it("annonce un refus de lecture et de retrait des attributions", async () => {
    // Arrange
    const acces = new AccesMemoire([CONSEILLERE], [JEANNE]);
    acces.listerAttributions = () => Promise.reject(new ErreurApi(404, "identite.utilisateur.introuvable"));

    // Act
    await ouvrir("Accès de Jeanne Tremblay", acces);

    // Assert
    expect(await within(modale()).findByRole("alert")).toBeInTheDocument();
  });

  it("annonce un refus de retrait", async () => {
    // Arrange
    const acces = new AccesMemoire([CONSEILLERE], [JEANNE]);
    acces.attributions.set(JEANNE.id, [{ id: "a-1", roleId: CONSEILLERE.id, codeRole: "pharmacienne-atb", installationId: null }]);
    acces.retirerAttribution = () => Promise.reject(new ErreurApi(404, "identite.attribution.introuvable"));
    const { utilisateur } = await ouvrir("Accès de Jeanne Tremblay", acces);

    // Act
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Retirer le rôle pharmacienne-atb" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toBeInTheDocument();
  });

  it("ne propose aucun rôle quand les rôles ne se chargent pas", async () => {
    // Arrange
    const acces = new AccesMemoire([CONSEILLERE], [JEANNE]);
    acces.listerRoles = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));

    // Act
    await ouvrir("Accès de Jeanne Tremblay", acces);

    // Assert
    expect(within(within(modale()).getByLabelText("Rôle")).getAllByRole("option").map((option) => option.textContent))
      .toEqual(["Choisir un rôle"]);
  });

  it("ferme la modale sans rien enregistrer", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Nouveau rôle", new AccesMemoire());

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("réinitialise le second facteur d'un utilisateur après confirmation, puis l'annonce (VM-06)", async () => {
    // Arrange
    const annuaire = new AnnuaireMemoire();
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { acces: new AccesMemoire([], [JEANNE]), annuaire });
    await utilisateur.click(await screen.findByRole("button", { name: "Réinitialiser le second facteur de Jeanne Tremblay" }));
    expect(within(modale()).getByText(/devra activer de nouveau son second facteur/u)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Réinitialiser le second facteur" }));

    // Assert
    expect(await screen.findByText("Second facteur de Jeanne Tremblay réinitialisé.")).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(annuaire.reinitialisations).toEqual(["u-1"]);
  });

  it("annonce dans la modale un utilisateur sans second facteur (404)", async () => {
    // Arrange
    const inconnu: Utilisateur = { ...JEANNE, id: "inconnu" };
    const { utilisateur } = await ouvrir("Réinitialiser le second facteur de Jeanne Tremblay", new AccesMemoire([], [inconnu]));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Réinitialiser le second facteur" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Cet utilisateur n'a aucun second facteur à réinitialiser.");
  });

  it("affiche l'administration des accès en anglais", async () => {
    // Act
    rendreRoute(CHEMIN, { acces: new AccesMemoire([], [JEANNE]), langue: "en-CA" });

    // Assert
    expect(await screen.findByRole("button", { name: "Access of Jeanne Tremblay" })).toBeInTheDocument();
  });
});
