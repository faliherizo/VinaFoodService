import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConnexionLocaleMemoire } from "../../../test/ConnexionLocaleMemoire";
import { rendreRoute } from "../../../test/rendu";
import { sessionOnglet } from "../../../test/sessionOnglet";

const ATTENTE = { timeout: 5000 };
const ENVOYE = "Si un compte local correspond, un courriel contenant un lien valide quelques minutes a été envoyé.";

describe("Mot de passe oublié (VM-02, CA-5, CA-9)", () => {
  it("affiche le même message neutre, que le compte existe ou non", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const connexionLocale = new ConnexionLocaleMemoire();
    const { container } = rendreRoute("/connexion/mot-de-passe-oublie?organisation=cisss", { session: sessionOnglet(""), connexionLocale });
    await screen.findByRole("heading", { level: 1, name: "Mot de passe oublié" }, ATTENTE);
    expect(screen.getByLabelText("Code de l'organisation")).toHaveValue("cisss");
    expect(screen.getByLabelText("Identifiant")).toHaveAttribute("autocomplete", "username");
    expect(screen.getByRole("status")).toBeEmptyDOMElement();
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(screen.getByLabelText("Identifiant"), " inconnu ");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Recevoir un lien" }));

    // Assert
    expect(await screen.findByText(ENVOYE)).toBeInTheDocument();
    expect(screen.getByRole("status")).toHaveTextContent(ENVOYE);
    expect(connexionLocale.demandes).toEqual([{ organisation: "cisss", identifiant: "inconnu" }]);
    expect(screen.getByRole("link", { name: "Retour à la connexion" })).toHaveAttribute("href", "/connexion?organisation=cisss");
    expect(await violations(container)).toEqual([]);
  });

  it("dit chaque erreur sous son champ et place le focus sur le premier champ en erreur (WCAG 3.3.1)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const connexionLocale = new ConnexionLocaleMemoire();
    const { container } = rendreRoute("/connexion/mot-de-passe-oublie?organisation=cisss", { session: sessionOnglet(""), connexionLocale });
    await screen.findByRole("heading", { level: 1, name: "Mot de passe oublié" }, ATTENTE);

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Recevoir un lien" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Certaines valeurs sont invalides.");
    const identifiant = screen.getByLabelText("Identifiant");
    expect(identifiant).toHaveAttribute("aria-invalid", "true");
    expect(identifiant).toHaveAccessibleDescription("Saisissez l'identifiant de connexion, sans espace.");
    expect(identifiant).toHaveFocus();
    expect(screen.getByLabelText("Code de l'organisation")).toHaveAttribute("aria-invalid", "false");
    expect(screen.queryByText(ENVOYE)).not.toBeInTheDocument();
    expect(connexionLocale.demandes).toEqual([]);
    expect(await violations(container)).toEqual([]);
  });

  it("explique une panne de l'API, sans annoncer d'envoi", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/connexion/mot-de-passe-oublie", { session: sessionOnglet(""), connexionLocale: new ConnexionLocaleMemoire() });
    await utilisateur.type(await screen.findByLabelText("Code de l'organisation", {}, ATTENTE), "panne");
    await utilisateur.type(screen.getByLabelText("Identifiant"), "mtremblay");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Recevoir un lien" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Une erreur inattendue s'est produite.");
    expect(screen.queryByText(ENVOYE)).not.toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Retour à la connexion" })).toHaveAttribute("href", "/connexion");
    expect(await violations(container)).toEqual([]);
  });
});
