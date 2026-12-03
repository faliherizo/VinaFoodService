import { act, screen } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { jetonDeTest } from "../../../test/ConnexionMemoire";
import { ConnexionLocaleMemoire } from "../../../test/ConnexionLocaleMemoire";
import { FournisseurIdentiteMemoire } from "../../../test/FournisseurIdentiteMemoire";
import { rendreRoute } from "../../../test/rendu";
import { sessionOnglet } from "../../../test/sessionOnglet";
import { INTERVALLE_CONTROLE } from "./RenouvellementSession";

const ATTENTE = { timeout: 5000 };

/** Session locale active dont le jeton échoit dans 30 s : le contrôle suivant décide de la renouveler (délai du tenant : 30 min). */
async function sessionLocaleProcheEcheance(connexionLocale: ConnexionLocaleMemoire, fournisseurIdentite = new FournisseurIdentiteMemoire()) {
  const jeton = jetonDeTest({ generation: 1, locataire: "tenant-a", exp: Math.floor((Date.now() + 30_000) / 1000) });
  const session = sessionOnglet(jeton);
  rendreRoute("/administration/catalogues", { session, connexionLocale, fournisseurIdentite });
  await screen.findByRole("heading", { level: 1, name: "Catalogues et correspondances" }, ATTENTE);
  window.dispatchEvent(new KeyboardEvent("keydown"));
  return { session, jeton };
}

describe("Renouvellement d'une session locale (VM-02, B.8.3)", () => {
  beforeEach(() => { vi.useFakeTimers({ shouldAdvanceTime: true }); });
  afterEach(() => { vi.useRealTimers(); });

  it("renouvelle par l'API de la plateforme, et non par le fournisseur d'identité", async () => {
    // Arrange
    const connexionLocale = new ConnexionLocaleMemoire();
    connexionLocale.jetonRenouvele = jetonDeTest({ generation: 1, locataire: "tenant-a",
      exp: Math.floor((Date.now() + 1_800_000) / 1000) });
    const fournisseur = new FournisseurIdentiteMemoire();
    fournisseur.jetonRenouvele = "jeton-du-fournisseur";
    const { session } = await sessionLocaleProcheEcheance(connexionLocale, fournisseur);

    // Act
    await act(async () => { await vi.advanceTimersByTimeAsync(INTERVALLE_CONTROLE); });

    // Assert
    expect(session.jeton()).toBe(connexionLocale.jetonRenouvele);
    expect(connexionLocale.renouvellements).toBe(1);
  });

  it("garde le jeton quand la plateforme refuse le renouvellement", async () => {
    // Arrange
    const connexionLocale = new ConnexionLocaleMemoire();
    const { session, jeton } = await sessionLocaleProcheEcheance(connexionLocale);

    // Act
    await act(async () => { await vi.advanceTimersByTimeAsync(INTERVALLE_CONTROLE); });

    // Assert
    expect(connexionLocale.renouvellements).toBe(1);
    expect(session.jeton()).toBe(jeton);
  });
});
