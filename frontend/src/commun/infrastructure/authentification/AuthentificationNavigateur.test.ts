import { describe, expect, it, vi } from "vitest";
import { CLE_JETON, AuthentificationNavigateur, type StockageSession } from "./AuthentificationNavigateur";

const MAINTENANT = Date.parse("2026-11-13T12:00:00Z");

function jeton(revendications: object): string {
  const charge = btoa(JSON.stringify(revendications)).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
  return `entete.${charge}.signature`;
}

function stockage(valeurs: Record<string, string> = {}): StockageSession {
  return { getItem: (cle) => valeurs[cle] ?? null, setItem: (cle, valeur) => { valeurs[cle] = valeur; } };
}

const VALIDE = jeton({ locataire: "tenant-a", exp: MAINTENANT / 1000 + 60 });

describe("AuthentificationNavigateur", () => {
  it("préfixe le cache par l'émetteur d'un jeton de fournisseur sans tenant (MT-12 a)", () => {
    // Arrange
    const session = new AuthentificationNavigateur(stockage(), jeton({ iss: "https://idp/a", exp: MAINTENANT / 1000 + 60 }), () => MAINTENANT);

    // Act
    const locataire = session.locataire();

    // Assert
    expect(locataire).toBe("https://idp/a");
  });

  it("lit le tenant d'un jeton initial non expiré et la tient pour ouverte", () => {
    // Arrange
    const session = new AuthentificationNavigateur(stockage(), VALIDE, () => MAINTENANT);

    // Act
    const estOuverte = session.estOuverte();

    // Assert
    expect(estOuverte).toBe(true);
    expect(session.locataire()).toBe("tenant-a");
    expect(session.portee()).toBe("locataire");
    expect(session.permissionsPlateforme()).toEqual([]);
  });

  it.each([
    ["expiré", jeton({ locataire: "tenant-a", exp: MAINTENANT / 1000 })],
    ["sans expiration", jeton({ locataire: "tenant-a" })],
    ["illisible", "entete.%%%.signature"],
    ["absent", ""],
  ])("ne tient pas pour ouverte une session au jeton %s", (_cas, valeur) => {
    // Arrange
    const session = new AuthentificationNavigateur(stockage(), valeur, () => MAINTENANT);

    // Act
    const estOuverte = session.estOuverte();

    // Assert
    expect(estOuverte).toBe(false);
  });

  it("préfère le jeton ouvert dans l'onglet et avise ses écouteurs", () => {
    // Arrange
    const valeurs: Record<string, string> = {};
    const session = new AuthentificationNavigateur(stockage(valeurs), "", () => MAINTENANT);
    const ecouteur = vi.fn();
    session.abonner(ecouteur);

    // Act
    session.ouvrir(jeton({ portee: "plateforme", permissions: ["plateforme.locataires.lire"], exp: MAINTENANT / 1000 + 60 }));

    // Assert
    expect(session.estOuverte()).toBe(true);
    expect(session.permissionsPlateforme()).toEqual(["plateforme.locataires.lire"]);
    expect(valeurs[CLE_JETON]).toBe(session.jeton());
    expect(ecouteur).toHaveBeenCalledOnce();
  });

  it("ferme la session avec son motif sans que le jeton initial la rouvre", () => {
    // Arrange
    const session = new AuthentificationNavigateur(stockage(), VALIDE, () => MAINTENANT);
    const ecouteur = vi.fn();
    const desabonner = session.abonner(ecouteur);
    desabonner();

    // Act
    session.fermer("deconnexion");

    // Assert
    expect(session.estOuverte()).toBe(false);
    expect(session.jeton()).toBe("");
    expect(session.motifFermeture()).toBe("deconnexion");
    expect(ecouteur).not.toHaveBeenCalled();
  });

  it("oublie le motif à la réouverture", () => {
    // Arrange
    const session = new AuthentificationNavigateur(stockage(), "", () => MAINTENANT);
    session.fermer("expiree");

    // Act
    session.ouvrir(VALIDE);

    // Assert
    expect(session.motifFermeture()).toBeNull();
  });

  it("lit l'heure réelle par défaut", () => {
    // Act
    const estOuverte = new AuthentificationNavigateur(stockage(), jeton({ exp: 1 })).estOuverte();

    // Assert
    expect(estOuverte).toBe(false);
  });
});
