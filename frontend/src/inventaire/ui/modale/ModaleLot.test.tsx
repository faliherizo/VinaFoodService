import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { BEURRE, contenuInventaire, FARINE, REFERENCES } from "../../../test/donneesInventaire";
import { InventaireMemoire } from "../../../test/InventaireMemoire";
import { rendreDansApplication } from "../../../test/rendu";
import { ModaleLot } from "./ModaleLot";

/** Doublure dont l'inscription d'un lot est refusée par le serveur. */
class InscriptionRefusee extends InventaireMemoire {
  constructor(private readonly refus: ErreurApi) {
    super(contenuInventaire());
  }

  override inscrireLot(): Promise<never> {
    return Promise.reject(this.refus);
  }
}

function rendre(inventaire: InventaireMemoire) {
  return rendreDansApplication(<ModaleLot siteId="s-camp" positions={[FARINE, BEURRE]} references={REFERENCES} onFermer={() => undefined} />,
    { inventaire });
}

describe("ModaleLot (VF-12, EF-34)", () => {
  it("n'inscrit rien quand aucune denrée n'est proposée", async () => {
    // Act
    rendreDansApplication(<ModaleLot siteId="s-camp" positions={[]} references={REFERENCES} onFermer={() => undefined} />);

    // Assert
    expect(await screen.findByRole("button", { name: "Inscrire le lot" })).toBeDisabled();
    expect(screen.getByLabelText("Unité")).toHaveValue("u-kg");
  });

  it("relie au choix de la denrée le refus d'une denrée retirée du catalogue", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new InscriptionRefusee(new ErreurApi(400, "commun.validation.invalide", [{ champ: "denreeId", code: "inventaire.denree.inconnue" }])));
    const modale = await screen.findByRole("dialog", { name: "Inscrire un lot" });

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Inscrire le lot" }));

    // Assert
    expect(await within(modale).findByText("Choisissez une denrée active du catalogue.")).toBeInTheDocument();
    expect(within(modale).getByLabelText("Denrée")).toHaveAccessibleDescription("Choisissez une denrée active du catalogue.");
    expect(within(modale).queryByRole("alert")).not.toBeInTheDocument();
  });

  it("montre en alerte un refus qui ne porte sur aucun champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new InscriptionRefusee(new ErreurApi(404, "inventaire.site.introuvable")));
    const modale = await screen.findByRole("dialog", { name: "Inscrire un lot" });

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Inscrire le lot" }));

    // Assert
    expect(await within(modale).findByRole("alert")).toHaveTextContent("Ce site est introuvable ou hors de votre portée.");
    expect(within(modale).getByLabelText("Denrée")).toHaveAttribute("aria-invalid", "false");
  });
});
