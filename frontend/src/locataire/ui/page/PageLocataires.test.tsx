import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import type { Locataire } from "../../domaine/modele/Locataire";
import { violations } from "../../../test/accessibilite";
import { PlateformeMemoire } from "../../../test/PlateformeMemoire";
import { rendreRoute, sessionPlateforme } from "../../../test/rendu";

const tenant = (rang: number): Locataire => ({ id: `t-${String(rang)}`, code: `tenant-${String(rang)}`, nom: `Tenant ${String(rang)}`,
  languesActives: ["fr-CA"], fuseauHoraire: "America/Toronto", administrateurInitial: "admin", statut: rang === 1 ? "SUSPENDU" : "ACTIF",
  motifSuspension: rang === 1 ? "Fin du contrat signé" : null });

describe("PageLocataires", () => {
  it("liste les tenants inscrits et pagine (MT-01 bis, règle 2)", async () => {
    // Arrange
    const plateforme = new PlateformeMemoire();
    plateforme.locataires = Array.from({ length: 21 }, (_valeur, indice) => tenant(indice + 1));
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/plateforme/locataires", { session: sessionPlateforme(), plateforme });
    await screen.findByRole("table", { name: "Tenants inscrits" }, { timeout: 5000 });
    expect(screen.getByRole("row", { name: /tenant-1 Tenant 1 Suspendu Fin du contrat signé/ })).toBeInTheDocument();

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await screen.findByRole("link", { name: "tenant-21" })).toHaveAttribute("href", "/plateforme/locataires/t-21");
    expect(await violations(container)).toEqual([]);
  });

  it("inscrit un tenant en modale après avoir signalé les champs à corriger (CA-2)", async () => {
    // Arrange
    const plateforme = new PlateformeMemoire();
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/plateforme/locataires", { session: sessionPlateforme(), plateforme });
    await utilisateur.click(await screen.findByRole("button", { name: "Inscrire un tenant" }, { timeout: 5000 }));
    const modale = screen.getByRole("dialog");
    await utilisateur.type(within(modale).getByLabelText("Code"), "Invalide !");
    await utilisateur.click(within(modale).getByRole("button", { name: "Inscrire le tenant" }));
    expect(await within(modale).findByText("Saisissez un code de 2 à 40 caractères : minuscules, chiffres et trait d'union."))
      .toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.clear(within(modale).getByLabelText("Code"));
    await utilisateur.type(within(modale).getByLabelText("Code"), "cisss-outaouais");
    await utilisateur.type(within(modale).getByLabelText("Nom"), "CISSS de l'Outaouais");
    await utilisateur.click(within(modale).getByLabelText("Anglais (Canada)"));
    await utilisateur.type(within(modale).getByLabelText("Administrateur initial"), "admin@cisss");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Inscrire le tenant" }));

    // Assert
    expect(await screen.findByRole("row", { name: /cisss-outaouais CISSS de l'Outaouais Actif/ })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(plateforme.locataires[0]?.languesActives).toEqual(["fr-CA", "en-CA"]);
  });

  it("signale sous le groupe des langues l'absence du français", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/plateforme/locataires", { session: sessionPlateforme(), plateforme: new PlateformeMemoire() });
    await utilisateur.click(await screen.findByRole("button", { name: "Inscrire un tenant" }, { timeout: 5000 }));
    const modale = screen.getByRole("dialog");
    await utilisateur.type(within(modale).getByLabelText("Code"), "cisss");
    await utilisateur.click(within(modale).getByLabelText("Français (Canada)"));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Inscrire le tenant" }));

    // Assert
    expect(await within(modale).findByText("Cochez le français (fr-CA), obligatoire, et au besoin l'anglais.")).toBeInTheDocument();
  });

  it("annonce un registre vide", async () => {
    // Act
    rendreRoute("/plateforme/locataires", { session: sessionPlateforme(), plateforme: new PlateformeMemoire() });

    // Assert
    expect(await screen.findByText("Aucun tenant inscrit.", {}, { timeout: 5000 })).toBeInTheDocument();
  });

  it("annonce un refus de lecture du registre", async () => {
    // Arrange
    const plateforme = new PlateformeMemoire();
    plateforme.estRefuse = true;

    // Act
    rendreRoute("/plateforme/locataires", { session: sessionPlateforme(), plateforme });

    // Assert
    expect(await screen.findByText("Vous n'avez pas la permission pour cette action.", {}, { timeout: 5000 })).toBeInTheDocument();
  });
});
