import { describe, expect, it, vi } from "vitest";
import { etatReseauNavigateur } from "./etatReseauNavigateur";

describe("etatReseauNavigateur", () => {
  it("lit l'état du réseau du navigateur", () => {
    // Arrange
    const reseau = etatReseauNavigateur();

    // Act
    const enLigne = reseau.estEnLigne();

    // Assert
    expect(enLigne).toBe(navigator.onLine);
  });

  it("avise des passages hors ligne et en ligne jusqu'au désabonnement", () => {
    // Arrange
    const ecouteur = vi.fn();
    const desabonner = etatReseauNavigateur(window).abonner(ecouteur);
    window.dispatchEvent(new Event("offline"));
    window.dispatchEvent(new Event("online"));
    desabonner();

    // Act
    window.dispatchEvent(new Event("online"));

    // Assert
    expect(ecouteur).toHaveBeenCalledTimes(2);
  });
});
