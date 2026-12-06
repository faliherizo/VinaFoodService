import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import type { Site } from "../../domaine/modele/Commande";
import { ApprovisionnementMemoire } from "../../../test/ApprovisionnementMemoire";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { BROUILLON, ENVOYEE, LAC, NORD } from "../../../test/donneesApprovisionnement";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/approvisionnement/commandes";
const FOURNISSEURS = [{ id: "f-nord", nom: "Distribution Nord" }];

function avec(...permissions: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "approvisionnement.lire", ...permissions];
  return configuration;
}

function doublure(contenu: ConstructorParameters<typeof ApprovisionnementMemoire>[0] = {}): ApprovisionnementMemoire {
  return new ApprovisionnementMemoire({ sites: [NORD, LAC], fournisseurs: FOURNISSEURS, commandes: [BROUILLON, ENVOYEE], ...contenu });
}

class SitesIllisibles extends ApprovisionnementMemoire {
  override listerSites(): Promise<readonly Site[]> {
    return Promise.reject(new ErreurApi(503, "commun.service.indisponible"));
  }
}

describe("PageCommandes", () => {
  it("nomme « Inconnu » le site et le fournisseur que l'organisation ne connaît plus", async () => {
    // Act
    rendreRoute(CHEMIN, { approvisionnement: doublure({ commandes: [{ ...BROUILLON, site: "", fournisseur: "" }] }), configuration: avec() });

    // Assert
    const ligne = within(await screen.findByRole("table")).getByRole("row", { name: /C-2026-0001/ });
    expect(ligne).toHaveTextContent(/C-2026-0001InconnuInconnu/);
  });

  it("signale les sites illisibles sans empêcher la lecture des commandes", async () => {
    // Act
    rendreRoute(CHEMIN, { approvisionnement: new SitesIllisibles({ commandes: [BROUILLON] }), configuration: avec() });

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
    expect(await screen.findByRole("link", { name: "C-2026-0001" })).toBeInTheDocument();
  });

  it("liste les commandes avec leur numéro, fournisseur, site, livraison, montant et état écrit", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { approvisionnement: doublure(), configuration: avec() });

    // Assert
    const tableau = await screen.findByRole("table", { name: "Commandes, de la plus récente à la plus ancienne" });
    const ligne = within(tableau).getByRole("row", { name: /C-2026-0001/ });
    expect(ligne).toHaveTextContent(/Distribution NordCamp Nord7 décembre 2026\s*2\s*110,90\s\$Brouillon/);
    expect(within(tableau).getByRole("link", { name: "C-2026-0002" })).toHaveAttribute("href", "/approvisionnement/commandes/c-2");
    expect(screen.queryByRole("button", { name: "Préparer une commande" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("filtre par site, fournisseur du site et état, et le dit quand rien ne correspond", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { approvisionnement: doublure(), configuration: avec() });
    await screen.findByRole("table");
    await utilisateur.selectOptions(screen.getByLabelText("Site"), "s-nord");
    await utilisateur.selectOptions(screen.getByLabelText("Fournisseur"), await screen.findByRole("option", { name: "Distribution Nord" }));

    // Act
    await utilisateur.selectOptions(screen.getByLabelText("État"), "ENVOYEE");

    // Assert
    const tableau = await screen.findByRole("table");
    await waitFor(() => expect(within(tableau).queryByRole("link", { name: "C-2026-0001" })).not.toBeInTheDocument());
    expect(within(tableau).getByRole("link", { name: "C-2026-0002" })).toBeInTheDocument();
    await utilisateur.selectOptions(screen.getByLabelText("Site"), "s-lac");
    expect(await screen.findByText("Aucune commande.")).toBeInTheDocument();
    expect(screen.getByLabelText("Fournisseur")).toHaveValue("");
  });

  it("annonce une liste illisible", async () => {
    // Act
    rendreRoute(CHEMIN, { approvisionnement: doublure({ panne: new ErreurApi(403, "commun.securite.acces-refuse") }), configuration: avec() });

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });

  it("dit quoi corriger dans une préparation incomplète, puis ouvre la commande préparée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const approvisionnement = doublure({ preparee: { ...BROUILLON, id: "c-3", numero: "C-2026-0003" } });
    const { container } = rendreRoute(CHEMIN, { approvisionnement, configuration: avec("approvisionnement.ecrire") });
    await utilisateur.click(await screen.findByRole("button", { name: "Préparer une commande" }));
    const modale = screen.getByRole("dialog", { name: "Préparer une commande" });

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Préparer la commande" }));

    // Assert
    expect(await within(modale).findByText("Choisissez le site à approvisionner.")).toBeInTheDocument();
    expect(within(modale).getByText("Choisissez le fournisseur.")).toBeInTheDocument();
    expect(within(modale).getByLabelText("Site")).toHaveAttribute("aria-invalid", "true");
    expect(within(modale).getByLabelText("Fournisseur")).toBeDisabled();
    expect(await violations(container)).toEqual([]);
    await utilisateur.selectOptions(within(modale).getByLabelText("Site"), "s-nord");
    await utilisateur.type(within(modale).getByLabelText("Premier jour de menus couvert"), "2026-12-07");
    await utilisateur.type(within(modale).getByLabelText("Dernier jour de menus couvert"), "2026-12-13");
    await utilisateur.type(within(modale).getByLabelText("Livraison prévue le"), "2026-12-07");
    await utilisateur.selectOptions(within(modale).getByLabelText("Fournisseur"),
      await within(modale).findByRole("option", { name: "Distribution Nord" }));
    await utilisateur.click(within(modale).getByRole("button", { name: "Préparer la commande" }));
    expect(await screen.findByRole("heading", { level: 1, name: "C-2026-0003" })).toBeInTheDocument();
  });

  it("dit qu'aucun fournisseur n'est sous contrat et qu'aucun besoin ne correspond à ses denrées", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { approvisionnement: doublure({ fournisseurs: [] }), configuration: avec("approvisionnement.ecrire") });
    await utilisateur.click(await screen.findByRole("button", { name: "Préparer une commande" }));
    const modale = screen.getByRole("dialog");
    await utilisateur.selectOptions(within(modale).getByLabelText("Site"), "s-nord");
    await utilisateur.type(within(modale).getByLabelText("Livraison prévue le"), "2026-12-07");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Préparer la commande" }));

    // Assert
    expect(await within(modale).findByText("Aucun fournisseur n'est sous contrat pour ce site à cette date.")).toBeInTheDocument();
    expect(await within(modale).findByText("Choisissez le fournisseur.")).toBeInTheDocument();
  });

  it("annonce une préparation sans besoin net offert par le fournisseur, puis se ferme", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { approvisionnement: doublure(), configuration: avec("approvisionnement.ecrire") });
    await utilisateur.click(await screen.findByRole("button", { name: "Préparer une commande" }));
    const modale = screen.getByRole("dialog");
    await utilisateur.selectOptions(within(modale).getByLabelText("Site"), "s-nord");
    await utilisateur.type(within(modale).getByLabelText("Livraison prévue le"), "2026-12-07");
    await utilisateur.selectOptions(within(modale).getByLabelText("Fournisseur"),
      await within(modale).findByRole("option", { name: "Distribution Nord" }));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Préparer la commande" }));

    // Assert
    expect(await within(modale).findByRole("alert")).toHaveTextContent(
      "Aucun besoin net de la période n'est offert par ce fournisseur : aucune commande à préparer.");
    await utilisateur.click(within(modale).getByRole("button", { name: "Fermer" }));
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });
});
