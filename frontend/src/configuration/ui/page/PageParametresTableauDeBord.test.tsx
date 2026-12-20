import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire } from "../../../test/ConfigurationMemoire";
import { rendreRoute } from "../../../test/rendu";

describe("PageParametresTableauDeBord", () => {
  it("compose le tableau : retire, ajoute et ordonne les indicateurs", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();
    configuration.retenus = ["COMMANDES_A_VALIDER", "COMMANDES_ENVOYEES"];
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/tableau-de-bord", { configuration });
    const composition = await screen.findByRole("region", { name: "Indicateurs retenus" }, { timeout: 5000 });
    await utilisateur.click(within(composition).getByRole("button", { name: "Monter « Commandes envoyées »" }));
    await utilisateur.click(within(composition).getByRole("checkbox", { name: "Commandes à valider" }));
    await utilisateur.click(within(composition).getByRole("checkbox", { name: "Commandes à valider" }));
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(composition).getByRole("button", { name: "Enregistrer le tableau de bord" }));

    // Assert
    await screen.findByText("Composition propre à votre organisation.");
    expect(configuration.retenus).toEqual(["COMMANDES_ENVOYEES", "COMMANDES_A_VALIDER"]);
  });

  it("descend un indicateur et refuse une composition vide", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();
    configuration.retenus = ["COMMANDES_A_VALIDER"];
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/tableau-de-bord", { configuration });
    const composition = await screen.findByRole("region", { name: "Indicateurs retenus" }, { timeout: 5000 });
    expect(within(composition).getByRole("button", { name: "Descendre « Commandes à valider »" })).toBeDisabled();
    await utilisateur.click(within(composition).getByRole("checkbox", { name: "Commandes envoyées" }));
    await utilisateur.click(within(composition).getByRole("button", { name: "Descendre « Commandes à valider »" }));
    await utilisateur.click(within(composition).getByRole("checkbox", { name: "Commandes à valider" }));
    await utilisateur.click(within(composition).getByRole("checkbox", { name: "Commandes envoyées" }));

    // Act
    await utilisateur.click(within(composition).getByRole("button", { name: "Enregistrer le tableau de bord" }));

    // Assert
    expect(await within(composition).findByRole("alert")).toBeInTheDocument();
  });

  it("annonce la composition par défaut", async () => {
    // Act
    rendreRoute("/administration/tableau-de-bord", { configuration: new ConfigurationMemoire() });

    // Assert
    expect(await screen.findByText("Composition par défaut de la plateforme : tous les indicateurs.", {}, { timeout: 5000 })).toBeInTheDocument();
  });

  it("signale l'échec de lecture du tableau de bord", async () => {
    // Arrange
    const panne = new ConfigurationMemoire();
    panne.lireTableauDeBord = () => Promise.reject(new Error("panne"));

    // Act
    rendreRoute("/administration/tableau-de-bord", { configuration: panne });

    // Assert
    expect(await screen.findByRole("alert", {}, { timeout: 5000 })).toBeInTheDocument();
  });

  it("crée un profil rattaché à un rôle, dans une modale, sans violation (VF-52)", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/tableau-de-bord", { configuration });
    const profils = await screen.findByRole("region", { name: "Profils du tableau de bord" }, { timeout: 5000 });
    expect(within(profils).getByText("Aucun profil : chacun voit la composition de l'organisation.")).toBeInTheDocument();
    await utilisateur.click(within(profils).getByRole("button", { name: "Nouveau profil" }));
    const modale = screen.getByRole("dialog", { name: "Nouveau profil" });
    await utilisateur.type(within(modale).getByLabelText("Nom du profil"), "Terrain");
    await utilisateur.type(within(modale).getByLabelText("Priorité"), "2");
    await utilisateur.click(within(modale).getByRole("checkbox", { name: "Chef de cuisine" }));
    await utilisateur.click(within(modale).getByRole("checkbox", { name: "Commandes envoyées" }));
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le profil" }));

    // Assert
    expect(await within(profils).findByRole("heading", { name: "Terrain · priorité 2" })).toBeInTheDocument();
    expect(within(profils).getByText("Rôles : Chef de cuisine")).toBeInTheDocument();
    expect(within(profils).getByText("Indicateurs : Commandes envoyées")).toBeInTheDocument();
    expect(configuration.profils).toEqual([{ id: "p-1", nom: "Terrain", priorite: 2, roles: ["r-chef"], indicateurs: ["COMMANDES_ENVOYEES"],
      version: 0 }]);
  });

  it("dit quoi corriger : nom, priorité, rôle déjà rattaché, indicateurs", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();
    configuration.profils = [{ id: "p-0", nom: "Direction", priorite: 1, roles: ["r-chef"], indicateurs: ["COMMANDES_A_VALIDER"], version: 0 }];
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/tableau-de-bord", { configuration });
    const profils = await screen.findByRole("region", { name: "Profils du tableau de bord" }, { timeout: 5000 });
    await utilisateur.click(within(profils).getByRole("button", { name: "Nouveau profil" }));
    const modale = screen.getByRole("dialog", { name: "Nouveau profil" });
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le profil" }));
    await within(modale).findByText("Donnez au profil un nom de 1 à 80 caractères.");
    await utilisateur.type(within(modale).getByLabelText("Nom du profil"), "Terrain");
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le profil" }));
    await within(modale).findByText("Saisissez une priorité de 1 à 99.");
    await utilisateur.type(within(modale).getByLabelText(/^Priorité/u), "3");
    await utilisateur.click(within(modale).getByRole("checkbox", { name: "Chef de cuisine" }));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le profil" }));

    // Assert
    expect(await within(modale).findByText("Ce rôle relève déjà d'un autre profil : retirez-le de celui-ci ou de l'autre.")).toBeInTheDocument();
    expect(within(modale).getByRole("checkbox", { name: "Chef de cuisine" })).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
  });

  it("modifie un profil sur la version lue, puis le retire", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();
    configuration.profils = [{ id: "p-0", nom: "Direction", priorite: 1, roles: ["r-disparu"], indicateurs: ["COMMANDES_A_VALIDER"], version: 4 }];
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/tableau-de-bord", { configuration });
    const profils = await screen.findByRole("region", { name: "Profils du tableau de bord" }, { timeout: 5000 });
    expect(within(profils).getByText("Rôles : rôle retiré")).toBeInTheDocument();
    await utilisateur.click(within(profils).getByRole("button", { name: "Modifier le profil « Direction »" }));
    const modale = screen.getByRole("dialog", { name: "Modifier le profil « Direction »" });
    await utilisateur.click(within(modale).getByRole("checkbox", { name: "Commandes envoyées" }));
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le profil" }));
    await within(profils).findByText("Indicateurs : Commandes à valider, Commandes envoyées");

    // Act
    await utilisateur.click(within(profils).getByRole("button", { name: "Retirer le profil « Direction »" }));

    // Assert
    expect(await within(profils).findByText("Aucun profil : chacun voit la composition de l'organisation.")).toBeInTheDocument();
    expect(configuration.profils).toEqual([]);
  });

  it("ordonne les indicateurs d'un profil au clavier, annonce chaque déplacement et garde le focus (VF-56)", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();
    configuration.profils = [{ id: "p-0", nom: "Direction", priorite: 1, roles: [], indicateurs: ["COMMANDES_A_VALIDER", "COMMANDES_ENVOYEES"],
      version: 2 }];
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/tableau-de-bord", { configuration });
    const profils = await screen.findByRole("region", { name: "Profils du tableau de bord" }, { timeout: 5000 });
    await utilisateur.click(within(profils).getByRole("button", { name: "Modifier le profil « Direction »" }));
    const modale = screen.getByRole("dialog", { name: "Modifier le profil « Direction »" });
    const groupe = within(modale).getByRole("group", { name: "Indicateurs du profil, dans l'ordre d'affichage" });
    expect(within(groupe).getByRole("button", { name: "Monter « Commandes à valider »" })).toBeDisabled();
    within(groupe).getByRole("button", { name: "Descendre « Commandes à valider »" }).focus();

    // Act
    await utilisateur.keyboard("{Enter}");

    // Assert
    expect(within(groupe).getByText("« Commandes à valider » en position 2 sur 2.")).toBeInTheDocument();
    expect(within(groupe).getByRole("button", { name: "Monter « Commandes à valider »" })).toHaveFocus();
    expect(within(groupe).getAllByRole("listitem").map((item) => item.textContent.split("Monter")[0]))
      .toEqual(["Commandes envoyées", "Commandes à valider"]);
    expect(await violations(container)).toEqual([]);
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le profil" }));
    await within(profils).findByText("Indicateurs : Commandes envoyées, Commandes à valider");
    expect(configuration.profils[0]?.indicateurs).toEqual(["COMMANDES_ENVOYEES", "COMMANDES_A_VALIDER"]);
  });

  it("garde le focus sur la commande du même indicateur entre deux extrémités, et annonce un indicateur retenu ou retiré (VF-56)", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();
    configuration.profils = [{ id: "p-0", nom: "Direction", priorite: 1, roles: [], indicateurs: ["COMMANDES_A_VALIDER"], version: 0 }];
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/tableau-de-bord", { configuration });
    const profils = await screen.findByRole("region", { name: "Profils du tableau de bord" }, { timeout: 5000 });
    await utilisateur.click(within(profils).getByRole("button", { name: "Modifier le profil « Direction »" }));
    const groupe = within(screen.getByRole("dialog")).getByRole("group", { name: "Indicateurs du profil, dans l'ordre d'affichage" });
    await utilisateur.click(within(groupe).getByRole("checkbox", { name: "Commandes envoyées" }));
    expect(within(groupe).getByText("« Commandes envoyées » retenu, en position 2 sur 2.")).toBeInTheDocument();

    // Act
    await utilisateur.click(within(groupe).getByRole("button", { name: "Monter « Commandes envoyées »" }));

    // Assert
    expect(within(groupe).getByRole("button", { name: "Descendre « Commandes envoyées »" })).toHaveFocus();
    await utilisateur.click(within(groupe).getByRole("checkbox", { name: "Commandes à valider" }));
    expect(within(groupe).getByText("« Commandes à valider » retiré du profil.")).toBeInTheDocument();
    expect(within(groupe).getAllByRole("listitem")).toHaveLength(1);
  });

  it("dit sous la légende des indicateurs qu'un profil en exige au moins un, et le relie à chaque case (VF-56)", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/tableau-de-bord", { configuration });
    const profils = await screen.findByRole("region", { name: "Profils du tableau de bord" }, { timeout: 5000 });
    await utilisateur.click(within(profils).getByRole("button", { name: "Nouveau profil" }));
    const modale = screen.getByRole("dialog", { name: "Nouveau profil" });
    await utilisateur.type(within(modale).getByLabelText("Nom du profil"), "Terrain");
    await utilisateur.type(within(modale).getByLabelText(/^Priorité/u), "2");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le profil" }));

    // Assert
    const groupe = within(modale).getByRole("group", { name: "Indicateurs du profil, dans l'ordre d'affichage" });
    expect(await within(groupe).findByText("Retenez de 1 à 12 indicateurs.")).toBeInTheDocument();
    expect(within(groupe).getByRole("checkbox", { name: "Commandes envoyées" })).toHaveAccessibleDescription("Retenez de 1 à 12 indicateurs.");
    expect(await violations(container)).toEqual([]);
  });

  it("annonce un profil modifié entre-temps", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();
    const direction = { id: "p-0", nom: "Direction", priorite: 1, roles: [], indicateurs: ["COMMANDES_A_VALIDER"], version: 0 };
    configuration.profils = [direction];
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/tableau-de-bord", { configuration });
    const profils = await screen.findByRole("region", { name: "Profils du tableau de bord" }, { timeout: 5000 });
    expect(within(profils).getByText("Rôles : aucun")).toBeInTheDocument();
    await utilisateur.click(within(profils).getByRole("button", { name: "Modifier le profil « Direction »" }));
    configuration.profils = [{ ...direction, version: 1 }];

    // Act
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Enregistrer le profil" }));

    // Assert
    expect(await within(screen.getByRole("dialog")).findByRole("alert")).toHaveTextContent("Ce contenu a été modifié entre-temps");
  });

  it("annonce l'échec du retrait d'un profil", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();
    configuration.profils = [{ id: "p-0", nom: "Direction", priorite: 1, roles: [], indicateurs: ["COMMANDES_A_VALIDER"], version: 0 }];
    configuration.retirerProfil = () => Promise.reject(new Error("panne"));
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/tableau-de-bord", { configuration });
    const profils = await screen.findByRole("region", { name: "Profils du tableau de bord" }, { timeout: 5000 });

    // Act
    await utilisateur.click(within(profils).getByRole("button", { name: "Retirer le profil « Direction »" }));

    // Assert
    expect(await within(profils).findByRole("alert")).toBeInTheDocument();
  });
});
