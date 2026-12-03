import { describe, expect, it, vi } from "vitest";
import { SessionFactice } from "./SessionFactice";

describe("SessionFactice", () => {
  it("avise ses écouteurs, se rouvre sans motif et oublie un écouteur désabonné", () => {
    // Arrange
    const session = new SessionFactice({ jeton: "j", locataire: "t", portee: "locataire", permissionsPlateforme: [] }, false);
    const ecouteur = vi.fn();
    const desabonne = vi.fn();
    session.abonner(ecouteur);
    session.abonner(desabonne)();
    session.fermer("expiree");

    // Act
    session.ouvrir();

    // Assert
    expect(session.estOuverte()).toBe(true);
    expect(session.jeton()).toBe("j");
    expect(session.motifFermeture()).toBeNull();
    expect(ecouteur).toHaveBeenCalledTimes(2);
    expect(desabonne).not.toHaveBeenCalled();
  });
});
