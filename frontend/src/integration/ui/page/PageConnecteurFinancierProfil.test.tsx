import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { CONNECTEUR_FINANCIER, ConnecteurFinancierMemoire } from "../../../test/ConnecteurFinancierMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { ProfilOData } from "../../domaine/modele/ConnecteurFinancier";

const CHEMIN = "/administration/connecteurs?onglet=financier";

function permissions(...ajoutees: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "integration.lire", ...ajoutees];
  return configuration;
}

function rendre(connecteurFinancier = new ConnecteurFinancierMemoire(), configuration = permissions("integration.connecter")) {
  const rendu = rendreRoute(CHEMIN, { connecteurFinancier, configuration });
  return { ...rendu, connecteurFinancier };
}

describe("PageConnecteursReprise — profil OData du connecteur comptable (VF-47)", () => {
  it("affiche le profil par défaut de la stratégie OData : collections, champs, filtre et envoi du secret", async () => {
    // Act
    const { container } = rendre();

    // Assert
    const profil = within(await screen.findByRole("region", { name: "Profil OData" }));
    expect(await profil.findByText("Profil par défaut")).toBeInTheDocument();
    expect(profil.getByRole("row", { name: "Budgets Budgets" })).toBeInTheDocument();
    expect(profil.getByRole("row", { name: "Centre de coûts CostCenter" })).toBeInTheDocument();
    expect(profil.getByText("LastChangeDateTime")).toBeInTheDocument();
    expect(profil.getByText("En-tête HTTP Basic")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("refuse un nom qui n'est pas un identifiant OData en nommant le champ, puis enregistre le profil corrigé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { connecteurFinancier, container } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier le profil OData" }));
    const modale = within(screen.getByRole("dialog", { name: "Modifier le profil OData" }));
    const budgets = modale.getByLabelText("Budgets");
    await utilisateur.clear(budgets);
    await utilisateur.type(budgets, "Budgets?top");
    await utilisateur.click(modale.getByRole("button", { name: "Enregistrer le profil" }));
    expect(await modale.findByText(/Saisissez un identifiant OData/)).toBeInTheDocument();
    expect(budgets).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
    await utilisateur.clear(budgets);
    await utilisateur.type(budgets, "ZBudgetsCds");
    await utilisateur.selectOptions(modale.getByLabelText("Envoi du secret client"), "CORPS");

    // Act
    await utilisateur.click(modale.getByRole("button", { name: "Enregistrer le profil" }));

    // Assert
    const profil = within(screen.getByRole("region", { name: "Profil OData" }));
    expect(await profil.findByRole("row", { name: "Budgets ZBudgetsCds" })).toBeInTheDocument();
    expect(profil.getByText("Corps du formulaire")).toBeInTheDocument();
    expect(connecteurFinancier.profil).toMatchObject({ version: 1, envoiSecret: "CORPS" });
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("ne propose pas de profil OData pour une stratégie sans OData", async () => {
    // Act
    rendre(new ConnecteurFinancierMemoire({ connecteur: { ...CONNECTEUR_FINANCIER,
      reglage: { ...CONNECTEUR_FINANCIER.reglage, protocole: "demonstration" } } }));

    // Assert
    expect(await screen.findByText("2 envois")).toBeInTheDocument();
    expect(screen.queryByRole("region", { name: "Profil OData" })).not.toBeInTheDocument();
  });

  it("réserve le profil OData à qui peut régler le connecteur", async () => {
    // Act
    rendre(new ConnecteurFinancierMemoire(), permissions());

    // Assert
    expect(await screen.findByText("2 envois")).toBeInTheDocument();
    expect(screen.queryByRole("region", { name: "Profil OData" })).not.toBeInTheDocument();
  });

  it("nomme à l'essai les collections du profil absentes des métadonnées", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const connecteurFinancier = new ConnecteurFinancierMemoire();
    connecteurFinancier.prochainEssai = { type: "TEST", resultat: "ECHEC", code: "integration.profil.collections-absentes", lignes: null,
      enQuarantaine: null, absentes: ["Commitments", "SupplierPayments"] };
    rendre(connecteurFinancier);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Tester la connexion" }));

    // Assert
    expect(await screen.findByText(/Des collections du profil OData sont absentes des métadonnées du service\. Absentes : Commitments, SupplierPayments\./))
      .toBeInTheDocument();
  });

  it("complète un champ que le profil lu ne nomme pas et change le filtre incrémental", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const connecteurFinancier = new ConnecteurFinancierMemoire();
    const champs = Object.fromEntries(Object.entries(connecteurFinancier.profil.champs).filter(([code]) => code !== "CENTRE_COUTS"));
    connecteurFinancier.profil = { ...connecteurFinancier.profil, champs: champs as ProfilOData["champs"] };
    rendre(connecteurFinancier);
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier le profil OData" }));
    const modale = within(screen.getByRole("dialog", { name: "Modifier le profil OData" }));
    expect(modale.getByLabelText("Centre de coûts")).toHaveValue("");
    await utilisateur.type(modale.getByLabelText("Centre de coûts"), "ZCostCenter");
    const filtre = modale.getByDisplayValue("LastChangeDateTime");
    await utilisateur.clear(filtre);
    await utilisateur.type(filtre, "ZChangedAt");

    // Act
    await utilisateur.click(modale.getByRole("button", { name: "Enregistrer le profil" }));

    // Assert
    await expect.poll(() => connecteurFinancier.profil).toMatchObject({ filtreIncremental: "ZChangedAt",
      champs: { CENTRE_COUTS: "ZCostCenter", DEVISE: "Currency" } });
  });
});
