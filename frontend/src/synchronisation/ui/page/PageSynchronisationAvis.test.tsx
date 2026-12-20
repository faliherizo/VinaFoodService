import { screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { PAQUET_AVIS } from "../../../test/donneesSynchronisation";
import { fileDeTest } from "../../../test/fileSynchronisation";
import { permissionsInventaire } from "../../../test/donneesInventaire";
import { rendreRoute, sessionLocataire } from "../../../test/rendu";

const CHEMIN = "/site/synchronisation";

async function preparer() {
  const session = sessionLocataire();
  const contexte = fileDeTest({ session, enLigne: false });
  await contexte.stockage().ecrire("operations", []);
  await contexte.stockage().ecrire("paquet", PAQUET_AVIS);
  const rendu = rendreRoute(CHEMIN, { session, configuration: permissionsInventaire("synchronisation.synchroniser"),
    synchronisation: contexte.file });
  return { ...contexte, ...rendu };
}

describe("PageSynchronisation — avis de livraison hors ligne (VF-55)", () => {
  it("propose ce que l'avis annonce pour un article à constater, sans violation d'accessibilité", async () => {
    // Arrange
    const { container } = await preparer();

    // Act
    const quantite = await screen.findByLabelText("Quantité livrée (unités de commande)");

    // Assert
    expect(quantite).toHaveValue(3);
    expect(screen.getByLabelText("Date de péremption (facultative)")).toHaveValue("2027-01-15");
    expect(screen.getByLabelText("Lot du fournisseur (facultatif)")).toHaveValue("L-2611");
    expect(screen.getByText(/Proposé par l'avis du fournisseur ASN-2026-0412/)).toBeInTheDocument();
    expect(screen.getByText("L'avis annonce l'article FAR-25 livré à la place.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("ne propose rien pour un article déjà constaté", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    await preparer();

    // Act
    await utilisateur.selectOptions(await screen.findByLabelText("Article"), "lait");

    // Assert
    expect(screen.getByLabelText("Quantité livrée (unités de commande)")).toHaveValue(null);
    expect(screen.getByLabelText("Lot du fournisseur (facultatif)")).toHaveValue("");
    expect(screen.queryByText(/Proposé par l'avis du fournisseur/)).not.toBeInTheDocument();
  });

  it("met en file le lot et la péremption confirmés ou corrigés", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { stockage } = await preparer();
    const lot = await screen.findByLabelText("Lot du fournisseur (facultatif)");
    await utilisateur.clear(lot);
    await utilisateur.type(lot, " L-2612 ");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer le constat" }));

    // Assert
    await waitFor(async () => {
      expect(await stockage().lire("operations")).toMatchObject([{ charge: { constat: { quantiteLivree: 3,
        peremptionLe: "2027-01-15", numeroLot: "L-2612" } } }]);
    });
  });

  it("refuse un lot hors de sa forme avant de le mettre en file", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { stockage } = await preparer();
    const lot = await screen.findByLabelText("Lot du fournisseur (facultatif)");
    await utilisateur.clear(lot);
    await utilisateur.type(lot, "#L-2611");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer le constat" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent(/Numéro de lot invalide/);
    expect(await stockage().lire("operations")).toEqual([]);
  });

  it("envoie une péremption et un lot vides comme absents", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { stockage } = await preparer();
    await utilisateur.clear(await screen.findByLabelText("Lot du fournisseur (facultatif)"));
    await utilisateur.clear(screen.getByLabelText("Date de péremption (facultative)"));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer le constat" }));

    // Assert
    await waitFor(async () => {
      expect(await stockage().lire("operations")).toMatchObject([{ charge: { constat: { peremptionLe: null, numeroLot: null } } }]);
    });
  });
});
