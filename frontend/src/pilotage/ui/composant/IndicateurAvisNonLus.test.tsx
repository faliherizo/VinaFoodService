import { act, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { avisDoublure, PilotageMemoire, type DonneesPilotage } from "../../../test/PilotageMemoire";
import { rendreRoute, sessionPlateforme } from "../../../test/rendu";

function rendre(chemin: string, donnees: DonneesPilotage = {}) {
  const pilotage = new PilotageMemoire({ avis: [avisDoublure(), avisDoublure({ id: "a-2" }), avisDoublure({ id: "a-3", lu: true })],
    ...donnees });
  return { ...rendreRoute(chemin, { pilotage }), pilotage };
}

function enTete(): HTMLElement {
  const bandeau = document.querySelector("header.bandeau");
  if (!(bandeau instanceof HTMLElement)) throw new Error("bandeau absent");
  return bandeau;
}

function parent(element: HTMLElement): HTMLElement {
  const region = element.parentElement;
  if (region === null) throw new Error("région absente");
  return region;
}

describe("IndicateurAvisNonLus — compteur de l'en-tête (VF-56)", () => {
  it("dit le nombre de mes avis non lus dans un lien vers « Mes avis », annoncé poliment, sans violation", async () => {
    // Act
    const { container } = rendre("/aide");

    // Assert
    const lien = await within(enTete()).findByRole("link", { name: "2 avis non lus" });
    expect(lien).toHaveAttribute("href", "/alertes#mes-avis");
    expect(lien.parentElement).toHaveAttribute("aria-live", "polite");
    expect(lien.parentElement).not.toHaveAttribute("role");
    expect(await violations(container)).toEqual([]);
  });

  it("mène à « Mes avis » et y place le focus", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre("/aide");

    // Act
    await utilisateur.click(await within(enTete()).findByRole("link", { name: "2 avis non lus" }));

    // Assert
    const titre = await screen.findByRole("heading", { level: 2, name: "Mes avis" });
    await waitFor(() => { expect(titre).toHaveFocus(); });
    expect(screen.getByRole("region", { name: "Mes avis" })).toHaveAttribute("id", "mes-avis");
  });

  it("se met à jour après « Marquer comme lu »", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { pilotage } = rendre("/alertes", { avis: [avisDoublure(), avisDoublure({ id: "a-3", lu: true })] });
    const section = await screen.findByRole("region", { name: "Mes avis" });
    await within(enTete()).findByRole("link", { name: "1 avis non lu" });
    const lectures = pilotage.lecturesCompteurAvis;

    // Act
    await utilisateur.click(await within(section).findByRole("button", { name: "Marquer comme lu" }));

    // Assert
    expect(await within(enTete()).findByRole("link", { name: "Aucun avis non lu" })).toBeInTheDocument();
    expect(pilotage.lecturesCompteurAvis).toBeGreaterThan(lectures);
  });

  it("dit le nombre poussé par le serveur sans attendre la relecture, sans violation (VF-77)", async () => {
    // Arrange
    const { pilotage, container } = rendre("/aide");
    await within(enTete()).findByRole("link", { name: "2 avis non lus" });
    const lectures = pilotage.lecturesCompteurAvis;

    // Act
    act(() => { pilotage.pousserNonLus(3); });

    // Assert
    const lien = await within(enTete()).findByRole("link", { name: "3 avis non lus" });
    expect(lien.parentElement).toHaveAttribute("aria-live", "polite");
    expect(pilotage.lecturesCompteurAvis).toBe(lectures);
    expect(await violations(container)).toEqual([]);
  });

  it("n'annonce rien quand le même nombre est poussé de nouveau (VF-77)", async () => {
    // Arrange
    const { pilotage } = rendre("/aide");
    const region = parent(await within(enTete()).findByRole("link", { name: "2 avis non lus" }));
    const changements: MutationRecord[] = [];
    new MutationObserver((recus) => { changements.push(...recus); })
      .observe(region, { childList: true, subtree: true, characterData: true, attributes: true });

    // Act
    await act(async () => {
      pilotage.pousserNonLus(2);
      pilotage.pousserNonLus(2);
      await new Promise((fin) => { setTimeout(fin, 50); }); // le cache avise ses observateurs au tour suivant
    });

    // Assert
    expect(changements).toEqual([]);
    expect(within(region).getByRole("link")).toHaveTextContent("2 avis non lus");
  });

  it("dit qu'aucun avis n'est à lire", async () => {
    // Act
    rendre("/aide", { avis: [] });

    // Assert
    expect(await within(enTete()).findByRole("link", { name: "Aucun avis non lu" })).toBeInTheDocument();
  });

  it("ne montre aucun chiffre quand le compte échoue", async () => {
    // Arrange
    const { pilotage } = rendre("/aide", { panneCompteurAvis: new ErreurApi(503, "commun.indisponible") });

    // Act
    await waitFor(() => { expect(pilotage.lecturesCompteurAvis).toBeGreaterThan(0); });

    // Assert
    expect(await screen.findByRole("heading", { level: 1 })).toBeInTheDocument();
    expect(within(enTete()).queryByRole("link", { name: /avis/u })).not.toBeInTheDocument();
  });

  it("n'est pas offert à l'opératrice de la plateforme, qui n'a pas d'avis", async () => {
    // Arrange
    const pilotage = new PilotageMemoire({ avis: [avisDoublure()] });

    // Act
    rendreRoute("/plateforme/locataires", { pilotage, session: sessionPlateforme() });

    // Assert
    expect(await screen.findByRole("heading", { level: 1 })).toBeInTheDocument();
    expect(within(enTete()).queryByRole("link", { name: /avis/u })).not.toBeInTheDocument();
    expect(pilotage.lecturesCompteurAvis).toBe(0);
  });
});
