import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire } from "../../../test/ConfigurationMemoire";
import { rendreRoute } from "../../../test/rendu";

describe("PageFormulaires", () => {
  it("crée un formulaire après avoir corrigé le champ signalé, puis le publie", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/formulaires", { configuration });
    await utilisateur.click(await screen.findByRole("button", { name: "Nouveau formulaire" }));
    const modale = screen.getByRole("dialog");
    await utilisateur.type(within(modale).getByLabelText("Code"), "iso");
    await utilisateur.type(within(modale).getByLabelText("Libellé (français)"), "ISO");
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le formulaire" }));
    await within(modale).findByText("Le code du champ compte de 1 à 40 lettres minuscules, chiffres ou traits d'union.");
    await utilisateur.type(within(modale).getByLabelText("Code du champ"), "site");
    await utilisateur.selectOptions(within(modale).getByLabelText("Type"), "LISTE");
    await utilisateur.selectOptions(within(modale).getByLabelText("Catalogue (liste)"), "k-sites");
    await utilisateur.click(within(modale).getByLabelText("Obligatoire"));
    expect(await violations(container)).toEqual([]);
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le formulaire" }));

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Publier iso" }));

    // Assert
    expect(await screen.findByText("Version 1 publiée")).toBeInTheDocument();
    expect(configuration.formulaires[0]?.versions[0]?.champs[0]).toEqual({ code: "site", libelles: { "fr-CA": "" }, type: "LISTE",
      estObligatoire: true, catalogueId: "k-sites" });
  });

  it("rédige la version suivante en ajoutant puis retirant un champ", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();
    configuration.formulaires = [{ id: "f-1", code: "iso", libelles: { "fr-CA": "ISO" }, versions: [{ numero: 1, redigePar: "a", publiePar: "b",
      champs: [{ code: "delai", libelles: { "fr-CA": "Délai" }, type: "NOMBRE", estObligatoire: false, minimum: 0, maximum: 90, longueurMaximale: null }] }] }];
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/formulaires", { configuration });
    await utilisateur.click(await screen.findByRole("button", { name: "Rédiger iso" }));
    const modale = screen.getByRole("dialog");
    expect(within(modale).getByLabelText("Maximum (nombre)")).toHaveValue("90");
    await utilisateur.click(within(modale).getByRole("button", { name: "Ajouter un champ" }));
    await utilisateur.click(within(modale).getByRole("button", { name: "Retirer le champ 1" }));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le brouillon" }));

    // Assert
    expect(await screen.findByText("Version 2 en brouillon")).toBeInTheDocument();
  });

  it("signale la publication refusée à l'auteur du brouillon (CA-3)", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();
    configuration.publicationRefusee = true;
    configuration.formulaires = [{ id: "f-1", code: "iso", libelles: { "fr-CA": "ISO" }, versions: [{ numero: 1, redigePar: "moi", champs: [] }] }];
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/formulaires", { configuration });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Publier iso" }));

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });

  it("annonce l'absence de formulaire", async () => {
    // Act
    rendreRoute("/administration/formulaires", { configuration: new ConfigurationMemoire() });

    // Assert
    expect(await screen.findByText("Aucun formulaire n'est encore défini.")).toBeInTheDocument();
  });

  it("signale l'échec de lecture des formulaires", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();
    configuration.listerFormulaires = () => Promise.reject(new Error("panne"));

    // Act
    rendreRoute("/administration/formulaires", { configuration });

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });

  it("signale le brouillon refusé d'un formulaire sans version", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();
    configuration.formulaires = [{ id: "f-1", code: "iso", libelles: { "fr-CA": "ISO" }, versions: [] }];
    configuration.redigerFormulaire = () => Promise.reject(new Error("panne"));
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/formulaires", { configuration });
    await utilisateur.click(await screen.findByRole("button", { name: "Rédiger iso" }));

    // Act
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Enregistrer le brouillon" }));

    // Assert
    expect(await within(screen.getByRole("dialog")).findByRole("alert")).toBeInTheDocument();
  });
});
