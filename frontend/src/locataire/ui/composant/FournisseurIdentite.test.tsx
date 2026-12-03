import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { PlateformeMemoire } from "../../../test/PlateformeMemoire";
import { rendreRoute, sessionPlateforme } from "../../../test/rendu";

function plateforme(): PlateformeMemoire {
  const memoire = new PlateformeMemoire();
  memoire.locataires = [{ id: "t-1", code: "cisss", nom: "CISSS de l'Outaouais", languesActives: ["fr-CA"], fuseauHoraire: "America/Toronto",
    administrateurInitial: "admin@cisss", statut: "ACTIF", motifSuspension: null }];
  return memoire;
}

describe("Fournisseur d'identité d'un tenant (MT-12 a, UI-74)", () => {
  it("refuse un émetteur non HTTPS puis enregistre le fournisseur", async () => {
    // Arrange
    const memoire = plateforme();
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/plateforme/locataires/t-1", { session: sessionPlateforme(), plateforme: memoire });
    expect(await screen.findByText("Aucun fournisseur : les utilisateurs de ce tenant ne peuvent pas se connecter.", {}, { timeout: 5000 }))
      .toBeInTheDocument();
    await utilisateur.click(screen.getByRole("button", { name: "Définir le fournisseur d'identité" }));
    const modale = screen.getByRole("dialog");
    await utilisateur.type(within(modale).getByLabelText("Émetteur"), "http://idp.exemple.ca/a");
    await utilisateur.type(within(modale).getByLabelText("Adresse des clés publiques"), "https://idp.exemple.ca/a/cles");
    await utilisateur.type(within(modale).getByLabelText("Identifiant du client"), "client-a");
    await utilisateur.type(within(modale).getByLabelText("Audience de l'API"), "api-a");
    await utilisateur.type(within(modale).getByLabelText("Étendue de l'API"), "api://a/acces_application");
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer" }));
    expect(await within(modale).findAllByText("Saisissez une adresse HTTPS publique, sans paramètre")).not.toHaveLength(0);
    expect(await violations(container)).toEqual([]);
    await utilisateur.clear(within(modale).getByLabelText("Émetteur"));
    await utilisateur.type(within(modale).getByLabelText("Émetteur"), "https://idp.exemple.ca/a");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer" }));

    // Assert
    expect(await screen.findByText("https://idp.exemple.ca/a")).toBeInTheDocument();
    expect(memoire.fournisseurs.get("t-1")).toMatchObject({ revendicationSujet: "oid", estActif: true, clientId: "client-a",
      estVisibleAuChoix: false });
    expect(screen.getByText("Lien direct seulement")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("rend l'organisation visible dans la liste de la page Connexion (MT-12 b)", async () => {
    // Arrange
    const memoire = plateforme();
    memoire.fournisseurs.set("t-1", { emetteur: "https://idp.exemple.ca/a", adresseCles: "https://idp.exemple.ca/a/cles", clientId: "client-a",
      audience: "api-a", etendue: "api://a/acces", revendicationSujet: "oid", estActif: true, estVisibleAuChoix: false });
    const utilisateur = userEvent.setup();
    rendreRoute("/plateforme/locataires/t-1", { session: sessionPlateforme(), plateforme: memoire });
    await utilisateur.click(await screen.findByRole("button", { name: "Définir le fournisseur d'identité" }, { timeout: 5000 }));
    await utilisateur.click(within(screen.getByRole("dialog")).getByLabelText(/Proposée dans la liste de la page Connexion/u));

    // Act
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Enregistrer" }));

    // Assert
    expect(await screen.findByText("Proposée dans la liste")).toBeInTheDocument();
    expect(memoire.fournisseurs.get("t-1")?.estVisibleAuChoix).toBe(true);
  });

  it("affiche un fournisseur inactif et ses valeurs", async () => {
    // Arrange
    const memoire = plateforme();
    memoire.fournisseurs.set("t-1", { emetteur: "https://idp.exemple.ca/a", adresseCles: "https://idp.exemple.ca/a/cles", clientId: "client-a",
      audience: "api-a", etendue: "api://a/acces", revendicationSujet: "sub", estActif: false, estVisibleAuChoix: true });

    // Act
    const { container } = rendreRoute("/plateforme/locataires/t-1", { session: sessionPlateforme(), plateforme: memoire });

    // Assert
    expect(await screen.findByText("Inactif", {}, { timeout: 5000 })).toBeInTheDocument();
    expect(screen.getByText("client-a")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("annonce un refus de lecture du fournisseur", async () => {
    // Arrange
    const memoire = plateforme();
    memoire.estFournisseurRefuse = true;

    // Act
    rendreRoute("/plateforme/locataires/t-1", { session: sessionPlateforme(), plateforme: memoire });

    // Assert
    expect(await screen.findByText("Vous n'avez pas la permission pour cette action.", {}, { timeout: 5000 })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Définir le fournisseur d'identité" })).not.toBeInTheDocument();
  });
});
