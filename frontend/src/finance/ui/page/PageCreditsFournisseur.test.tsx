import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ControlePrixMemoire, type DonneesControlePrix } from "../../../test/ControlePrixMemoire";
import { contenuControlePrix, DETAIL_REFUSEE, permissionsControle } from "../../../test/donneesControlePrix";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/fournisseur/credits";
const FOURNISSEUR = ["finance.controle.lire", "finance.controle.repondre"];

function rendre(donnees: DonneesControlePrix = contenuControlePrix()) {
  const controlePrix = new ControlePrixMemoire(donnees);
  return { controlePrix, ...rendreRoute(CHEMIN, { controlePrix, configuration: permissionsControle(...FOURNISSEUR) }) };
}

describe("PageCreditsFournisseur — réponse du fournisseur par le portail (EF-43, ADR 0174)", () => {
  it("liste par défaut les demandes émises qui attendent une réponse, avec leurs deux gestes", async () => {
    // Act
    const { container } = rendre();

    // Assert
    const tableau = await screen.findByRole("table");
    expect(screen.getByRole("heading", { level: 1, name: "Mes crédits et charges" })).toBeInTheDocument();
    expect(screen.getByLabelText("État")).toHaveValue("EMISE");
    expect(within(tableau).getByRole("button", { name: "Accepter CR-2026-0001" })).toBeInTheDocument();
    expect(within(tableau).getByRole("button", { name: "Refuser CR-2026-0001" })).toBeInTheDocument();
    expect(tableau).not.toHaveTextContent("CR-2026-0002");
    expect(screen.getByRole("link", { name: "Mes crédits et charges" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("accepte une demande émise sur la version lue et l'annonce", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { controlePrix } = rendre();

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Accepter CR-2026-0001" }));

    // Assert
    expect(await screen.findByText("Demande CR-2026-0001 acceptée.")).toBeInTheDocument();
    expect(controlePrix.transitions).toEqual([{ id: "d1", acte: "repondre", version: 1, reponse: { acceptee: true, motif: "" } }]);
  });

  it("exige le motif d'un refus dans la modale, puis refuse et l'annonce", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { controlePrix, container } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Refuser CR-2026-0001" }));
    const modale = await screen.findByRole("dialog", { name: "Refuser la demande CR-2026-0001" });
    await utilisateur.click(within(modale).getByRole("button", { name: "Refuser CR-2026-0001" }));
    const motif = within(modale).getByLabelText("Motif du refus");
    expect(motif).toHaveAttribute("aria-invalid", "true");
    expect(within(modale).getByText("Saisissez un motif de 1 à 500 caractères")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    expect(controlePrix.transitions).toEqual([]);
    await utilisateur.type(motif, "Prix déjà crédité");
    expect(motif).toHaveAttribute("aria-invalid", "false");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Refuser CR-2026-0001" }));

    // Assert
    expect(await screen.findByText("Demande CR-2026-0001 refusée.")).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(controlePrix.transitions).toEqual([{ id: "d1", acte: "repondre", version: 1, reponse: { acceptee: false, motif: "Prix déjà crédité" } }]);
  });

  it("présente le refus du tenant quand il réserve la réponse à l'acheteur", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ ...contenuControlePrix(), refusTransition: new ErreurApi(403, "finance.demande.canal-refuse") });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Accepter CR-2026-0001" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Votre organisation ne permet pas de répondre aux demandes par ce canal.");
  });

  it("revoit les demandes traitées sans geste, ouvre le détail et dit le canal de la réponse", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ ...contenuControlePrix(), demandes: [...(contenuControlePrix().demandes ?? []), DETAIL_REFUSEE.demande] });
    await screen.findByRole("table");
    await utilisateur.selectOptions(screen.getByLabelText("État"), "REFUSEE");
    const tableau = await screen.findByRole("table");
    expect(within(tableau).queryByRole("button", { name: /^Accepter/ })).not.toBeInTheDocument();
    expect(screen.getByLabelText("État")).not.toHaveTextContent("Brouillon");

    // Act
    await utilisateur.click(within(tableau).getByRole("button", { name: "Ouvrir CR-2026-0003" }));

    // Assert
    const modale = await screen.findByRole("dialog", { name: "Demande CR-2026-0003" });
    expect(await within(modale).findByText(/Réponse donnée dans le portail par fournisseur-boreal/)).toBeInTheDocument();
    expect(within(modale).queryByRole("button", { name: "Acceptée" })).not.toBeInTheDocument();
  });

  it("dit qu'aucune demande n'attend de réponse", async () => {
    // Act
    rendre({ ...contenuControlePrix(), demandes: [] });

    // Assert
    expect(await screen.findByText("Aucune demande dans cet état.")).toBeInTheDocument();
  });

  it("garde la modale ouverte et relie au motif le refus du serveur, puis se referme sans répondre", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { controlePrix } = rendre({ ...contenuControlePrix(),
      refusTransition: new ErreurApi(400, "commun.validation.invalide", [{ champ: "motif", code: "finance.demande.motif-invalide" }]) });
    await utilisateur.click(await screen.findByRole("button", { name: "Refuser CR-2026-0001" }));
    const modale = await screen.findByRole("dialog", { name: "Refuser la demande CR-2026-0001" });
    await utilisateur.type(within(modale).getByLabelText("Motif du refus"), "Prix déjà crédité");
    await utilisateur.click(within(modale).getByRole("button", { name: "Refuser CR-2026-0001" }));
    expect(await within(modale).findAllByText("Saisissez un motif de 1 à 500 caractères")).toHaveLength(1);
    expect(within(modale).getByLabelText("Motif du refus")).toHaveAttribute("aria-invalid", "true");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(controlePrix.transitions).toEqual([]);
  });

  it("annonce des demandes illisibles, sans tableau", async () => {
    // Act
    rendre({ ...contenuControlePrix(), panneDemandes: new ErreurApi(503, "commun.service-indisponible") });

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
  });
});
