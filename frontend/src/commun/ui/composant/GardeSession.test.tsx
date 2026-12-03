import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConnexionMemoire, jetonDeTest } from "../../../test/ConnexionMemoire";
import { rendreRoute, sessionLocataire } from "../../../test/rendu";
import { sessionOnglet } from "../../../test/sessionOnglet";

const ATTENTE = { timeout: 5000 };
const PROFILS = [{ code: "administratrice-demo", libelles: { "fr-CA": "Administratrice de démonstration" }, portee: "locataire" as const },
  { code: "operateur-plateforme", libelles: { "fr-CA": "Opérateur de la plateforme" }, portee: "plateforme" as const }];

function connexion(): ConnexionMemoire {
  const memoire = new ConnexionMemoire();
  memoire.profilsProposes = [...PROFILS];
  return memoire;
}

describe("GardeSession et connexion (MT-02 ter)", () => {
  it("renvoie vers la connexion une page demandée sans session, sans l'afficher", async () => {
    // Act
    const { container } = rendreRoute("/administration/journal", { session: sessionOnglet(""), connexion: connexion() });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Connexion" }, ATTENTE)).toBeInTheDocument();
    expect(screen.queryByText("Journal de configuration")).not.toBeInTheDocument();
    expect(screen.queryByText("Votre session a expiré. Reconnectez-vous pour continuer.")).not.toBeInTheDocument();
    expect(await screen.findByRole("button", { name: "Administratrice de démonstration" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("signale l'expiration d'une session au jeton échu (CA-1)", async () => {
    // Act
    rendreRoute("/administration/journal", { session: sessionOnglet(jetonDeTest({ locataire: "tenant-a", exp: 1 })), connexion: connexion() });

    // Assert
    expect(await screen.findByText("Votre session a expiré. Reconnectez-vous pour continuer.", {}, ATTENTE)).toBeInTheDocument();
  });

  it("ramène à la page demandée après le choix d'un profil (CA-2)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/journal", { session: sessionOnglet(""), connexion: connexion() });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Administratrice de démonstration" }, ATTENTE));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Journal de configuration" }, ATTENTE)).toBeInTheDocument();
  });

  it("mène un opérateur de la plateforme à sa console", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/connexion", { session: sessionOnglet(""), connexion: connexion() });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Opérateur de la plateforme" }, ATTENTE));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Tenants de la plateforme" }, ATTENTE)).toBeInTheDocument();
  });

  it("déconnecte et garde la session fermée (CA-3)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/journal", { session: sessionLocataire(), connexion: connexion() });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Se déconnecter" }, ATTENTE));

    // Assert
    expect(await screen.findByText("Vous êtes déconnecté.")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Se déconnecter" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("renvoie au fournisseur d'identité sans connexion de démonstration", async () => {
    // Arrange
    const memoire = connexion();
    memoire.estSansDemonstration = true;

    // Act
    rendreRoute("/connexion", { session: sessionOnglet(""), connexion: memoire });

    // Assert
    expect(await screen.findByText(/fournisseur d'identité de votre organisation/, {}, ATTENTE)).toBeInTheDocument();
  });

  it("signale un profil retiré entre l'affichage et le choix", async () => {
    // Arrange
    const memoire = connexion();
    const utilisateur = userEvent.setup();
    rendreRoute("/connexion", { session: sessionOnglet(""), connexion: memoire });
    const bouton = await screen.findByRole("button", { name: "Administratrice de démonstration" }, ATTENTE);
    memoire.profilsProposes = [];

    // Act
    await utilisateur.click(bouton);

    // Assert
    expect(await screen.findByText("Ce profil de démonstration n'existe plus. Choisissez-en un autre.")).toBeInTheDocument();
  });
});
