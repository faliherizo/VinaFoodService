import { focusManager, onlineManager } from "@tanstack/react-query";
import { act, screen } from "@testing-library/react";
import { createElement } from "react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ErreurApi, RefusDebit } from "../../../commun/domaine/erreur/ErreursApi";
import { avisDoublure, PilotageMemoire } from "../../../test/PilotageMemoire";
import { rendreDansApplication } from "../../../test/rendu";
import { useAvisNonLus } from "./useAbonnementsAlertes";
import { useFluxAvisNonLus } from "./useFluxAvisNonLus";

const SANS_HASARD = (): number => 0;
const COUPURE = new ErreurApi(503, "commun.indisponible");

function Sonde() {
  const compteur = useAvisNonLus();
  useFluxAvisNonLus(SANS_HASARD);
  return createElement("p", null, `compteur ${String(compteur.data ?? "absent")}`);
}

async function avancer(ms: number): Promise<void> {
  await act(async () => { await vi.advanceTimersByTimeAsync(ms); });
}

/** Rend la sonde et attend la première lecture du compteur (un avis non lu), flux ouvert. */
async function rendre() {
  const pilotage = new PilotageMemoire({ avis: [avisDoublure()] });
  const rendu = rendreDansApplication(createElement(Sonde), { pilotage });
  await vi.waitFor(() => screen.getByText("compteur 1"));
  return { ...rendu, pilotage };
}

/** Le serveur coupe le flux ouvert puis refuse chaque nouvelle ouverture. */
function couperEtRefuser(pilotage: PilotageMemoire): void {
  act(() => {
    pilotage.refuserFlux(COUPURE);
    pilotage.couperFlux(COUPURE);
  });
}

describe("useFluxAvisNonLus — compteur poussé par le serveur (VF-77)", () => {
  beforeEach(() => { vi.useFakeTimers({ toFake: ["setTimeout", "clearTimeout"] }); });
  afterEach(() => {
    vi.useRealTimers();
    focusManager.setFocused(undefined);
    onlineManager.setOnline(true);
  });

  it("range chaque nombre poussé sous la clé du compteur", async () => {
    // Arrange
    const { pilotage } = await rendre();

    // Act
    await act(async () => { pilotage.pousserNonLus(4); await vi.advanceTimersByTimeAsync(0); }); // cache avisé au tour suivant

    // Assert
    expect(screen.getByText("compteur 4")).toBeInTheDocument();
    expect(pilotage.fluxOuverts()).toBe(1);
  });

  it("ferme le flux quand la page est cachée et le rouvre quand elle redevient visible", async () => {
    // Arrange
    const { pilotage } = await rendre();
    act(() => { focusManager.setFocused(false); });
    const fermes = pilotage.fluxOuverts();

    // Act
    act(() => { focusManager.setFocused(true); });

    // Assert
    expect(fermes).toBe(0);
    expect(pilotage.fluxOuverts()).toBe(1);
    expect(pilotage.ouverturesFlux).toBe(2);
  });

  it("ferme le flux hors ligne", async () => {
    // Arrange
    const { pilotage } = await rendre();

    // Act
    act(() => { onlineManager.setOnline(false); });

    // Assert
    expect(pilotage.fluxOuverts()).toBe(0);
  });

  it("rouvre le flux après une attente qui double à chaque échec", async () => {
    // Arrange
    const { pilotage } = await rendre();
    couperEtRefuser(pilotage);
    await avancer(499);
    const avantPremiereAttente = pilotage.ouverturesFlux;
    await avancer(1);
    const apresPremiereAttente = pilotage.ouverturesFlux;
    await avancer(999);
    const avantSecondeAttente = pilotage.ouverturesFlux;

    // Act
    await avancer(1);

    // Assert
    expect([avantPremiereAttente, apresPremiereAttente, avantSecondeAttente]).toEqual([1, 2, 2]);
    expect(pilotage.ouverturesFlux).toBe(3);
  });

  it("attend le délai Retry-After d'un refus pour débit avant de rouvrir", async () => {
    // Arrange
    const { pilotage } = await rendre();
    const sature = new RefusDebit("pilotage.avis.flux-sature", 60_000);
    act(() => { pilotage.refuserFlux(sature); pilotage.couperFlux(sature); });
    await avancer(59_999);
    const avant = pilotage.ouverturesFlux;

    // Act
    await avancer(1);

    // Assert
    expect(avant).toBe(1);
    expect(pilotage.ouverturesFlux).toBe(2);
  });

  it("revient à l'attente la plus courte dès qu'un nombre est reçu", async () => {
    // Arrange
    const { pilotage } = await rendre();
    act(() => { pilotage.couperFlux(COUPURE); });
    await avancer(500);
    act(() => { pilotage.couperFlux(COUPURE); });
    await avancer(1_000);
    act(() => { pilotage.pousserNonLus(2); pilotage.couperFlux(); });

    // Act
    await avancer(500);

    // Assert
    expect(pilotage.ouverturesFlux).toBe(4);
    expect(screen.getByText("compteur 2")).toBeInTheDocument();
  });

  it("garde le dernier compte quand le flux est refusé", async () => {
    // Arrange
    const { pilotage } = await rendre();
    couperEtRefuser(pilotage);

    // Act
    await avancer(3_500);

    // Assert
    expect(pilotage.ouverturesFlux).toBe(4);
    expect(screen.getByText("compteur 1")).toBeInTheDocument();
  });

  it("ne rouvre plus le flux une fois démonté", async () => {
    // Arrange
    const { pilotage, unmount } = await rendre();
    unmount();

    // Act
    await avancer(60_000);

    // Assert
    expect(pilotage.fluxOuverts()).toBe(0);
    expect(pilotage.ouverturesFlux).toBe(1);
  });

  it("annule la réouverture en attente au démontage", async () => {
    // Arrange
    const { pilotage, unmount } = await rendre();
    couperEtRefuser(pilotage);
    unmount();

    // Act
    await avancer(60_000);

    // Assert
    expect(pilotage.ouverturesFlux).toBe(1);
  });
});
