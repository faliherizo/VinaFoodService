import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire } from "../../../test/ConfigurationMemoire";
import { rendreRoute, sessionPlateforme } from "../../../test/rendu";

const CONSIGNES = { cle: "tableauDeBord", blocs: { "fr-CA": [
  { type: "PARAGRAPHE", texte: "Signalez toute grappe au poste 4321." },
  { type: "LIEN", libelle: "Registre local", adresse: "/parcours/sejours" },
  { type: "LIEN", libelle: "Procédure régionale", adresse: "https://intranet.exemple.ca/vinafood" },
  { type: "LIEN", libelle: "Adresse douteuse", adresse: "/\\autre-hote.exemple" },
] } } as const;

describe("bouton « Aide » du bandeau (MT-11, règles 1 et 2)", () => {
  it("ouvre l'aide de l'écran courant en modale, consignes de l'organisation comprises, sans violation", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();
    configuration.complements = [CONSIGNES];
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/", { configuration });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Aide sur l'écran Tableau de bord" }));

    // Assert
    const modale = screen.getByRole("dialog", { name: "Aide — Tableau de bord" });
    expect(within(modale).getByText(/Vue d'ensemble des services alimentaires de votre portée, par profil/)).toBeInTheDocument();
    expect(await within(modale).findByText("Signalez toute grappe au poste 4321.")).toBeInTheDocument();
    expect(within(modale).getByRole("link", { name: "Registre local" })).toHaveAttribute("href", "/parcours/sejours");
    expect(within(modale).getByRole("link", { name: "Procédure régionale (nouvel onglet)" })).toHaveAttribute("rel", "noopener noreferrer");
    expect(within(modale).getByText("Adresse douteuse").closest("a")).toBeNull();
    expect(await violations(container)).toEqual([]);
  });

  it("affiche en fr-CA, attribut lang compris, les consignes que l'organisation n'a pas traduites", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();
    configuration.complements = [CONSIGNES];
    const utilisateur = userEvent.setup();
    rendreRoute("/", { configuration, langue: "en-CA" });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Help on the Dashboard screen" }));

    // Assert
    const titre = await screen.findByRole("heading", { name: "Your organization's instructions" });
    expect(titre.closest("section")).toHaveAttribute("lang", "fr-CA");
    expect(titre).toHaveAttribute("lang", "en-CA");
  });

  it("signale l'échec de lecture des consignes sans masquer l'aide de l'éditeur", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();
    configuration.lireComplementAide = () => Promise.reject(new Error("panne"));
    const utilisateur = userEvent.setup();
    rendreRoute("/", { configuration });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Aide sur l'écran Tableau de bord" }));

    // Assert
    const modale = screen.getByRole("dialog");
    expect(await within(modale).findByRole("alert")).toBeInTheDocument();
    expect(within(modale).getByText(/Vue d'ensemble des services alimentaires de votre portée, par profil/)).toBeInTheDocument();
  });

  it("ne demande aucune consigne d'organisation depuis la console de la plateforme (H-4)", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();
    const lecture = vi.spyOn(configuration, "lireComplementAide");
    const utilisateur = userEvent.setup();
    rendreRoute("/plateforme/locataires", { configuration, session: sessionPlateforme() });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Aide sur l'écran Organisations clientes" }));

    // Assert
    expect(screen.getByRole("dialog", { name: "Aide — Organisations clientes" })).toBeInTheDocument();
    expect(lecture).not.toHaveBeenCalled();
  });

  it("mène à la page de toutes les aides en refermant la modale", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/");
    await utilisateur.click(await screen.findByRole("button", { name: "Aide sur l'écran Tableau de bord" }));

    // Act
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("link", { name: "Toutes les aides" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Aide" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });
});
