import { act, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConnexionMemoire, jetonDeTest } from "../../../test/ConnexionMemoire";
import { FournisseurIdentiteMemoire } from "../../../test/FournisseurIdentiteMemoire";
import { rendreRoute } from "../../../test/rendu";
import { sessionOnglet } from "../../../test/sessionOnglet";
import { INTERVALLE_CONTROLE } from "../composant/RenouvellementSession";

const ATTENTE = { timeout: 5000 };

function fournisseur(disponible = true): FournisseurIdentiteMemoire {
  const memoire = new FournisseurIdentiteMemoire();
  memoire.disponible = disponible;
  return memoire;
}

describe("Connexion par le compte de l'organisation (ST-14)", () => {
  afterEach(() => { vi.restoreAllMocks(); });

  it("propose la connexion de l'organisation et y redirige avec la page demandée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const assign = vi.fn();
    vi.stubGlobal("location", { assign, origin: "http://localhost" });
    const identite = fournisseur();
    const { container } = rendreRoute("/connexion?retour=%2Falertes", { session: sessionOnglet(""), connexion: new ConnexionMemoire(),
      fournisseurIdentite: identite });
    const bouton = await screen.findByRole("button", { name: "Se connecter avec le compte de l'organisation" }, ATTENTE);
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(bouton);

    // Assert
    expect(identite.demandes).toEqual(["/alertes"]);
    expect(assign).toHaveBeenCalledWith("/oidc/connexion?retour=%2Falertes");
    vi.unstubAllGlobals();
  });

  it("ne propose rien si le fournisseur ne répond pas", async () => {
    // Act
    rendreRoute("/connexion", { session: sessionOnglet(""), connexion: new ConnexionMemoire(), fournisseurIdentite: fournisseur(false) });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Connexion" }, ATTENTE)).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Se connecter avec le compte de l'organisation" })).not.toBeInTheDocument();
  });

  it("ouvre la session au retour du fournisseur et affiche la page demandée", async () => {
    // Arrange
    const identite = fournisseur();
    identite.jetonEchange = jetonDeTest({ locataire: "tenant-a", exp: 4_102_444_800 });
    identite.retour = "/administration/catalogues";

    // Act
    rendreRoute("/connexion/organisation?code=c-1&state=e-1", { session: sessionOnglet(""), fournisseurIdentite: identite });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Catalogues et correspondances" }, ATTENTE)).toBeInTheDocument();
  });

  it("explique un retour refusé et propose de recommencer", async () => {
    // Arrange
    const identite = fournisseur();
    identite.echangeRefuse = true;

    // Act
    const { container } = rendreRoute("/connexion/organisation?code=c-1&state=e-1", { session: sessionOnglet(""),
      fournisseurIdentite: identite });

    // Assert
    expect(await screen.findByRole("alert", undefined, ATTENTE)).toHaveTextContent("La connexion par le compte de l'organisation a échoué.");
    expect(screen.getByRole("link", { name: "Revenir à la connexion" })).toHaveAttribute("href", "/connexion");
    expect(await violations(container)).toEqual([]);
  });
});

describe("Retour sans code (ST-14)", () => {
  it("refuse un retour sans code ni état", async () => {
    // Act
    rendreRoute("/connexion/organisation", { session: sessionOnglet(""), fournisseurIdentite: fournisseur() });

    // Assert
    expect(await screen.findByRole("alert", undefined, ATTENTE)).toHaveTextContent("La connexion par le compte de l'organisation a échoué.");
  });
});

describe("Fin de session par inactivité (ST-14, B.8.3)", () => {
  beforeEach(() => { vi.useFakeTimers({ shouldAdvanceTime: true }); });
  afterEach(() => { vi.useRealTimers(); });

  it("renouvelle le jeton après une activité, à l'approche de son échéance", async () => {
    // Arrange
    const maintenant = Date.now();
    const identite = fournisseur();
    identite.delaiInactivite = 30 * 60_000;
    identite.jetonRenouvele = jetonDeTest({ locataire: "tenant-a", exp: Math.floor((maintenant + 300_000) / 1000) });
    const session = sessionOnglet(jetonDeTest({ locataire: "tenant-a", exp: Math.floor((maintenant + 30_000) / 1000) }));
    rendreRoute("/administration/catalogues", { session, fournisseurIdentite: identite });
    await screen.findByRole("heading", { level: 1, name: "Catalogues et correspondances" }, ATTENTE);

    // Act
    await act(async () => { await vi.advanceTimersByTimeAsync(INTERVALLE_CONTROLE); });

    // Assert
    expect(session.jeton()).toBe(identite.jetonRenouvele);
  });

  it("ferme la session au-delà du délai d'inactivité de l'organisme", async () => {
    // Arrange
    const identite = fournisseur();
    identite.delaiInactivite = 1000;
    const session = sessionOnglet(jetonDeTest({ locataire: "tenant-a", exp: 4_102_444_800 }));
    rendreRoute("/administration/catalogues", { session, fournisseurIdentite: identite });
    await screen.findByRole("heading", { level: 1, name: "Catalogues et correspondances" }, ATTENTE);

    // Act
    await act(async () => { await vi.advanceTimersByTimeAsync(INTERVALLE_CONTROLE); });

    // Assert
    expect(await screen.findByText("Votre session a expiré. Reconnectez-vous pour continuer.", undefined, ATTENTE)).toBeInTheDocument();
    expect(identite.oublis).toBe(1);
  });

  it("ferme une session de démonstration au-delà du délai d'inactivité du tenant (ST-25)", async () => {
    // Arrange
    const connexion = new ConnexionMemoire();
    connexion.inactiviteMinutes = 1;
    const session = sessionOnglet(jetonDeTest({ locataire: "tenant-a", exp: 4_102_444_800 }));
    rendreRoute("/administration/catalogues", { session, connexion, fournisseurIdentite: fournisseur() });
    await screen.findByRole("heading", { level: 1, name: "Catalogues et correspondances" }, ATTENTE);

    // Act
    await act(async () => { await vi.advanceTimersByTimeAsync(5 * INTERVALLE_CONTROLE); });

    // Assert
    expect(await screen.findByText("Votre session a expiré. Reconnectez-vous pour continuer.", undefined, ATTENTE)).toBeInTheDocument();
  });

  it("ne contrôle rien sans délai connu : session de la console sans délai du fournisseur (ST-25)", async () => {
    // Arrange
    const session = sessionOnglet(jetonDeTest({ portee: "plateforme", permissions: ["plateforme.locataires.lire"], exp: 4_102_444_800 }));
    rendreRoute("/plateforme/locataires", { session, fournisseurIdentite: fournisseur() });
    await screen.findByRole("heading", { level: 1 }, ATTENTE);

    // Act
    await act(async () => { await vi.advanceTimersByTimeAsync(5 * INTERVALLE_CONTROLE); });

    // Assert
    expect(session.estOuverte()).toBe(true);
  });

  it("n'agit pas sur une session de démonstration", async () => {
    // Arrange
    const identite = fournisseur();
    const jeton = jetonDeTest({ locataire: "tenant-a", exp: 4_102_444_800 });
    const session = sessionOnglet(jeton);
    rendreRoute("/administration/catalogues", { session, fournisseurIdentite: identite });
    await screen.findByRole("heading", { level: 1, name: "Catalogues et correspondances" }, ATTENTE);

    // Act
    await act(async () => { await vi.advanceTimersByTimeAsync(INTERVALLE_CONTROLE); });

    // Assert
    expect(session.jeton()).toBe(jeton);
    expect(identite.oublis).toBe(0);
  });

  it("garde le jeton quand le fournisseur refuse le renouvellement, malgré l'activité", async () => {
    // Arrange
    const maintenant = Date.now();
    const identite = fournisseur();
    identite.delaiInactivite = 30 * 60_000;
    const jeton = jetonDeTest({ locataire: "tenant-a", exp: Math.floor((maintenant + 30_000) / 1000) });
    const session = sessionOnglet(jeton);
    rendreRoute("/administration/catalogues", { session, fournisseurIdentite: identite });
    await screen.findByRole("heading", { level: 1, name: "Catalogues et correspondances" }, ATTENTE);
    window.dispatchEvent(new KeyboardEvent("keydown"));

    // Act
    await act(async () => { await vi.advanceTimersByTimeAsync(INTERVALLE_CONTROLE); });

    // Assert
    expect(session.jeton()).toBe(jeton);
  });

  it("oublie le renouvellement à la déconnexion", async () => {
    // Arrange
    const identite = fournisseur();
    identite.delaiInactivite = 30 * 60_000;
    const session = sessionOnglet(jetonDeTest({ locataire: "tenant-a", exp: 4_102_444_800 }));
    rendreRoute("/administration/catalogues", { session, fournisseurIdentite: identite });
    await screen.findByRole("heading", { level: 1, name: "Catalogues et correspondances" }, ATTENTE);

    // Act
    act(() => { session.fermer("deconnexion"); });

    // Assert
    expect(await screen.findByText("Vous êtes déconnecté.", undefined, ATTENTE)).toBeInTheDocument();
    expect(identite.oublis).toBe(1);
  });

  it("attend tant que le jeton reste valide et que l'utilisatrice est active", async () => {
    // Arrange
    const identite = fournisseur();
    identite.delaiInactivite = 30 * 60_000;
    identite.jetonRenouvele = "ne-doit-pas-servir";
    const jeton = jetonDeTest({ locataire: "tenant-a", exp: 4_102_444_800 });
    const session = sessionOnglet(jeton);
    rendreRoute("/administration/catalogues", { session, fournisseurIdentite: identite });
    await screen.findByRole("heading", { level: 1, name: "Catalogues et correspondances" }, ATTENTE);

    // Act
    await act(async () => { await vi.advanceTimersByTimeAsync(INTERVALLE_CONTROLE); });

    // Assert
    expect(session.jeton()).toBe(jeton);
  });
});
