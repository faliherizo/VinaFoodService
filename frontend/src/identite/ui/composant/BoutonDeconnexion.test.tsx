import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { jetonDeTest } from "../../../test/ConnexionMemoire";
import { ConnexionLocaleMemoire } from "../../../test/ConnexionLocaleMemoire";
import { rendreRoute } from "../../../test/rendu";
import { sessionOnglet } from "../../../test/sessionOnglet";

const ATTENTE = { timeout: 5000 };
const DECONNECTE = "Vous êtes déconnecté.";

function ouvrir(revendications: object, connexionLocale: ConnexionLocaleMemoire) {
  const session = sessionOnglet(jetonDeTest({ locataire: "tenant-a", ...revendications }));
  return { session, ...rendreRoute("/administration/catalogues", { session, connexionLocale }) };
}

describe("Déconnexion d'une session locale (VM-02, ADR 0039)", () => {
  it("ferme les sessions locales du compte côté serveur, puis la session de l'onglet", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const connexionLocale = new ConnexionLocaleMemoire();
    const { session, container } = ouvrir({ generation: 1 }, connexionLocale);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Se déconnecter" }, ATTENTE));

    // Assert
    expect(await screen.findByText(DECONNECTE, undefined, ATTENTE)).toBeInTheDocument();
    expect(connexionLocale.fermetures).toBe(1);
    expect(session.estOuverte()).toBe(false);
    expect(await violations(container)).toEqual([]);
  });

  it("ferme quand même la session de l'onglet si le serveur refuse la fermeture", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const connexionLocale = new ConnexionLocaleMemoire();
    connexionLocale.estFermetureRefusee = true;
    const { session } = ouvrir({ generation: 1 }, connexionLocale);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Se déconnecter" }, ATTENTE));

    // Assert
    expect(await screen.findByText(DECONNECTE, undefined, ATTENTE)).toBeInTheDocument();
    expect(connexionLocale.fermetures).toBe(1);
    expect(session.estOuverte()).toBe(false);
  });

  it("n'appelle pas la plateforme pour une session d'un fournisseur d'identité", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const connexionLocale = new ConnexionLocaleMemoire();
    ouvrir({ iss: "https://login.exemple.test/a/v2.0" }, connexionLocale);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Se déconnecter" }, ATTENTE));

    // Assert
    expect(await screen.findByText(DECONNECTE, undefined, ATTENTE)).toBeInTheDocument();
    expect(connexionLocale.fermetures).toBe(0);
  });
});
