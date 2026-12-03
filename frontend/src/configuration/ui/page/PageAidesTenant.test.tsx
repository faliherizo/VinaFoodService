import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire } from "../../../test/ConfigurationMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/administration/aides";
const BILINGUE = { cle: "journal", blocs: { "fr-CA": [{ type: "PARAGRAPHE", texte: "Appelez la VinaFoodService." }],
  "en-CA": [{ type: "PARAGRAPHE", texte: "Call IPC." }] } } as const;

function avecComplements(...complements: ConfigurationMemoire["complements"]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.complements = complements;
  return configuration;
}

describe("page « Aides de l'organisation » (MT-11, règles 4 à 6, UI-66)", () => {
  it("annonce l'absence de complément, sans violation", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();

    // Act
    const { container } = rendreRoute(CHEMIN, { configuration });

    // Assert
    expect(await screen.findByText("Aucun complément d'aide.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("liste les compléments par écran, nombre de blocs et écran inconnu compris (règle 5)", async () => {
    // Arrange
    const configuration = avecComplements(BILINGUE, { cle: "ancien", blocs: { "fr-CA": [{ type: "PARAGRAPHE", texte: "x" }] } });

    // Act
    const { container } = rendreRoute(CHEMIN, { configuration });

    // Assert
    const tableau = await screen.findByRole("table", { name: "Compléments d'aide par écran" });
    expect(within(tableau).getByRole("row", { name: /Journal de configuration/ })).toHaveTextContent("2");
    expect(within(tableau).getByRole("rowheader", { name: "ancien — Écran inconnu (sans effet)" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("signale l'échec de lecture des compléments", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();
    configuration.listerComplementsAide = () => Promise.reject(new Error("panne"));

    // Act
    rendreRoute(CHEMIN, { configuration });

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });

  it("ajoute un complément après avoir corrigé le lien signalé (CA-5), sans violation dans la modale", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { configuration });
    await utilisateur.click(await screen.findByRole("button", { name: "Ajouter un complément" }));
    const modale = screen.getByRole("dialog");
    await utilisateur.selectOptions(within(modale).getByLabelText("Écran"), "journal");
    await utilisateur.type(within(modale).getByLabelText("Texte du bloc 1"), "Appelez la VinaFoodService.");
    const francais = within(modale).getByRole("group", { name: "Français (requis)" });
    await utilisateur.click(within(francais).getByRole("button", { name: "Ajouter un lien" }));
    await utilisateur.type(within(modale).getByLabelText("Libellé du lien 2"), "Procédure");
    await utilisateur.type(within(modale).getByLabelText(/Adresse du lien 2/), "http://intranet");
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le complément" }));
    await within(modale).findByText("Indiquez une adresse https:// ou un chemin de l'application commençant par /.");
    expect(await violations(container)).toEqual([]);
    await utilisateur.clear(within(modale).getByLabelText(/Adresse du lien 2/));
    await utilisateur.type(within(modale).getByLabelText(/Adresse du lien 2/), "/aide");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le complément" }));

    // Assert
    expect(await screen.findByRole("rowheader", { name: "Journal de configuration" })).toBeInTheDocument();
    expect(configuration.complements).toEqual([{ cle: "journal", blocs: { "fr-CA": [{ type: "PARAGRAPHE", texte: "Appelez la VinaFoodService." },
      { type: "LIEN", libelle: "Procédure", adresse: "/aide" }] } }]);
  });

  it("refuse un complément sans bloc en français", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN);
    await utilisateur.click(await screen.findByRole("button", { name: "Ajouter un complément" }));
    const modale = screen.getByRole("dialog");
    await utilisateur.click(within(modale).getByRole("button", { name: "Retirer le bloc 1" }));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le complément" }));

    // Assert
    expect(await within(modale).findByRole("alert")).toBeInTheDocument();
  });

  it("modifie un complément sans perdre la saisie et n'envoie pas une langue vidée", async () => {
    // Arrange
    const configuration = avecComplements(BILINGUE);
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { configuration });
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier le complément — Journal de configuration" }));
    const modale = screen.getByRole("dialog", { name: "Modifier le complément — Journal de configuration" });
    const francais = within(modale).getByRole("group", { name: "Français (requis)" });
    await utilisateur.clear(within(francais).getByLabelText("Texte du bloc 1"));
    await utilisateur.type(within(francais).getByLabelText("Texte du bloc 1"), "Appelez le poste 4321.");
    await utilisateur.click(within(within(modale).getByRole("group", { name: "Anglais (facultatif)" })).getByRole("button", { name: "Retirer le bloc 1" }));
    await utilisateur.click(within(francais).getByRole("button", { name: "Ajouter un paragraphe" }));
    await utilisateur.type(within(modale).getByLabelText("Texte du bloc 2"), "Voir le registre.");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le complément" }));

    // Assert
    expect(await screen.findByRole("row", { name: /Journal de configuration/ })).toHaveTextContent("2");
    expect(configuration.complements).toEqual([{ cle: "journal", blocs: { "fr-CA": [{ type: "PARAGRAPHE", texte: "Appelez le poste 4321." },
      { type: "PARAGRAPHE", texte: "Voir le registre." }] } }]);
  });

  it("retire un complément après confirmation ; l'aide de l'éditeur reste", async () => {
    // Arrange
    const configuration = avecComplements(BILINGUE);
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { configuration });
    await utilisateur.click(await screen.findByRole("button", { name: "Retirer le complément — Journal de configuration" }));

    // Act
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Retirer" }));

    // Assert
    expect(await screen.findByText("Aucun complément d'aide.")).toBeInTheDocument();
    expect(configuration.complements).toEqual([]);
  });

  it("nomme par sa clé le complément orphelin à retirer, et renonce sur « Annuler »", async () => {
    // Arrange
    const configuration = avecComplements({ cle: "ancien", blocs: { "fr-CA": [{ type: "PARAGRAPHE", texte: "x" }] } });
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { configuration });
    await utilisateur.click(await screen.findByRole("button", { name: "Retirer le complément — ancien — Écran inconnu (sans effet)" }));
    expect(screen.getByRole("dialog", { name: "Retirer le complément — ancien" })).toBeInTheDocument();

    // Act
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Annuler" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(configuration.complements).toHaveLength(1);
  });

  it("signale l'échec d'un retrait dans la confirmation", async () => {
    // Arrange
    const configuration = avecComplements(BILINGUE);
    configuration.retirerComplementAide = () => Promise.reject(new Error("panne"));
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { configuration });
    await utilisateur.click(await screen.findByRole("button", { name: "Retirer le complément — Journal de configuration" }));

    // Act
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Retirer" }));

    // Assert
    expect(await within(screen.getByRole("dialog")).findByRole("alert")).toBeInTheDocument();
  });

  it("ne propose pour un nouveau complément que les écrans qui n'en ont pas encore", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { configuration: avecComplements(BILINGUE) });
    await screen.findByRole("rowheader", { name: "Journal de configuration" });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Ajouter un complément" }));

    // Assert
    const choix = within(screen.getByRole("dialog")).getByLabelText("Écran");
    expect(within(choix).queryByRole("option", { name: "Journal de configuration" })).not.toBeInTheDocument();
    expect(within(choix).getByRole("option", { name: "Catalogues et correspondances" })).toBeInTheDocument();
  });
});
