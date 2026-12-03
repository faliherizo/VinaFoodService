import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { PlateformeMemoire } from "../../../test/PlateformeMemoire";
import { rendreRoute, sessionPlateforme } from "../../../test/rendu";

function memoire(): PlateformeMemoire {
  const plateforme = new PlateformeMemoire();
  plateforme.abonnements.set("t-1", "o-1");
  return plateforme;
}

describe("PageFacturation", () => {
  it("saisit une taxe, refuse un taux invalide puis la modifie (MT-10 c, règle 2)", async () => {
    // Arrange
    const plateforme = memoire();
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/plateforme/facturation", { session: sessionPlateforme(), plateforme });
    await utilisateur.click(await screen.findByRole("button", { name: "Nouvelle taxe" }, { timeout: 5000 }));
    const modale = screen.getByRole("dialog");
    await utilisateur.type(within(modale).getByLabelText("Code de la taxe"), "TPS");
    await utilisateur.type(within(modale).getByLabelText("Libellé imprimé"), "TPS");
    await utilisateur.type(within(modale).getByLabelText("Taux (%)"), "105");
    await utilisateur.type(within(modale).getByLabelText("Rang d'application"), "1");
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer la taxe" }));
    expect(await within(modale).findAllByText("Saisissez un taux de 0 à 100, au millième près.")).not.toHaveLength(0);
    expect(await violations(container)).toEqual([]);
    await utilisateur.clear(within(modale).getByLabelText("Taux (%)"));
    await utilisateur.type(within(modale).getByLabelText("Taux (%)"), "5");
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer la taxe" }));
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier la taxe TPS" }));
    await utilisateur.click(within(screen.getByRole("dialog")).getByLabelText("Active"));

    // Act
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Enregistrer la taxe" }));

    // Assert
    expect(await screen.findByRole("row", { name: /^TPS TPS 5 % 1 Inactive/ }, { timeout: 5000 })).toBeInTheDocument();
  });

  it("calcule la période, valide une préfacture puis exporte les préfactures validées (CA-1, CA-3)", async () => {
    // Arrange
    const plateforme = memoire();
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/plateforme/facturation", { session: sessionPlateforme(), plateforme });
    const periode = await screen.findByLabelText("Période", {}, { timeout: 5000 });
    await utilisateur.clear(periode);
    await utilisateur.type(periode, "2026-11");
    await utilisateur.click(screen.getByRole("button", { name: "Calculer la période" }));
    expect(await screen.findByText("1 préfacture calculée.")).toBeInTheDocument();
    await utilisateur.click(await screen.findByRole("button", { name: "Valider la préfacture de Tenant t-1" }));
    expect(await violations(container)).toEqual([]);
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Valider la préfacture" }));
    expect(await screen.findByText("Validée par operateur-a")).toBeInTheDocument();

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Exporter les préfactures validées (XLSX)" }));

    // Assert
    expect(plateforme.exports).toEqual(["2026-11.xlsx"]);
    expect(screen.getByText(/Abonnement — essentielle × 1/)).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Valider la préfacture de Tenant t-1" })).not.toBeInTheDocument();
  });

  it("refuse une période mal formée et annonce une période sans préfacture", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/plateforme/facturation", { session: sessionPlateforme(), plateforme: new PlateformeMemoire() });
    expect(await screen.findByText("Aucune préfacture pour cette période.", {}, { timeout: 5000 })).toBeInTheDocument();
    expect(screen.getByText("Aucune taxe saisie : les préfactures seront calculées sans taxe.")).toBeInTheDocument();
    await utilisateur.clear(screen.getByLabelText("Période"));
    await utilisateur.type(screen.getByLabelText("Période"), "novembre");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Calculer la période" }));

    // Assert
    expect(await screen.findAllByText("Saisissez une période au format AAAA-MM.")).not.toHaveLength(0);
  });

  it("refuse de revalider une préfacture validée ailleurs et oublie l'erreur à la fermeture", async () => {
    // Arrange
    const plateforme = memoire();
    await plateforme.calculerPrefactures("2026-11");
    const utilisateur = userEvent.setup();
    rendreRoute("/plateforme/facturation", { session: sessionPlateforme(), plateforme });
    await utilisateur.clear(await screen.findByLabelText("Période", {}, { timeout: 5000 }));
    await utilisateur.type(screen.getByLabelText("Période"), "2026-11");
    await utilisateur.click(screen.getByRole("button", { name: "Calculer la période" }));
    await utilisateur.click(await screen.findByRole("button", { name: "Valider la préfacture de Tenant t-1" }));
    await plateforme.validerPrefacture("p-t-1-2026-11");
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Valider la préfacture" }));
    expect(await screen.findByText("Cette préfacture est déjà validée : elle ne change plus.")).toBeInTheDocument();

    // Act
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Annuler" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });
});
