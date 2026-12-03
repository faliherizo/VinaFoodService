import { describe, expect, it } from "vitest";
import { cheminConnexion, retourApresConnexion } from "./cheminConnexion";

describe("cheminConnexion", () => {
  it("porte la page demandée et le motif", () => {
    // Act
    const chemin = cheminConnexion("/parcours/sejours?page=2", "expiree");

    // Assert
    expect(chemin).toBe("/connexion?retour=%2Fparcours%2Fsejours%3Fpage%3D2&motif=expiree");
  });

  it("omet un motif absent", () => {
    // Act
    const chemin = cheminConnexion("/", null);

    // Assert
    expect(chemin).toBe("/connexion?retour=%2F");
  });
});

describe("retourApresConnexion", () => {
  it.each([
    ["/parcours/sejours", "/parcours/sejours"],
    [null, "/"],
    ["https://ailleurs.exemple", "/"],
    ["//ailleurs.exemple", "/"],
    ["/\\ailleurs.exemple", "/"],
    ["/connexion?retour=%2F", "/"],
    ["/\t/ailleurs.exemple", "/"],
    ["/\n/ailleurs.exemple", "/"],
    ["/patients\u007f", "/"],
  ])("ramène %s à %s", (retour, attendu) => {
    // Act
    const page = retourApresConnexion(retour);

    // Assert
    expect(page).toBe(attendu);
  });
});
