import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { PilotageMemoire, type DonneesPilotage } from "../../../test/PilotageMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/administration/anomalies/seuils";

function rendre(donnees: DonneesPilotage = {}) {
  const pilotage = new PilotageMemoire(donnees);
  return { ...rendreRoute(CHEMIN, { pilotage }), pilotage };
}

function reglage(nom: string) {
  return screen.getByRole("group", { name: nom });
}

describe("PageParametresAnomalies", () => {
  it("présente chaque contrôle avec son activation, son seuil, sa fenêtre s'il en a une et leurs bornes, sans violation", async () => {
    // Act
    const { container } = rendre();

    // Assert
    expect(await screen.findByRole("group", { name: "Corrections répétées" })).toBeInTheDocument();
    expect(screen.getAllByRole("group")).toHaveLength(4);
    expect(within(reglage("Corrections répétées")).getByLabelText("Seuil (corrections)")).toHaveValue("3");
    expect(within(reglage("Corrections répétées")).getByLabelText("Fenêtre (heures)")).toHaveValue("24");
    expect(within(reglage("Corrections répétées")).getByText("Entre 1 et 168 ; 24 par défaut.")).toBeInTheDocument();
    expect(within(reglage("Modification tardive")).getByLabelText("Activé")).not.toBeChecked();
    expect(within(reglage("Prix reçu hors intervalle")).getByLabelText("Tolérance (%)")).toHaveValue("10");
    expect(within(reglage("Prix reçu hors intervalle")).queryByLabelText(/Fenêtre/u)).not.toBeInTheDocument();
    expect(within(reglage("Prix facturé hors prix convenu")).getByLabelText("Tolérance (%)")).toHaveValue("2");
    expect(within(reglage("Prix facturé hors prix convenu")).getByLabelText("Tolérance sur la ligne (montant)")).toHaveValue("0");
    expect(within(reglage("Prix facturé hors prix convenu")).getByText("Entre 0 et 10000 ; 0 par défaut.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("enregistre les réglages modifiés sur la version lue, fenêtre vide pour un type qui n'en a pas", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { pilotage } = rendre();
    await utilisateur.click(within(await screen.findByRole("group", { name: "Modification tardive" })).getByLabelText("Activé"));
    const tolerance = within(reglage("Prix reçu hors intervalle")).getByLabelText("Tolérance (%)");
    await utilisateur.clear(tolerance);
    await utilisateur.type(tolerance, "15");
    const fenetre = within(reglage("Corrections répétées")).getByLabelText("Fenêtre (heures)");
    await utilisateur.clear(fenetre);
    await utilisateur.type(fenetre, "48");
    const montant = within(reglage("Prix facturé hors prix convenu")).getByLabelText("Tolérance sur la ligne (montant)");
    await utilisateur.clear(montant);
    await utilisateur.type(montant, "25");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer les seuils" }));

    // Assert
    expect(await screen.findByText("Seuils enregistrés.")).toBeInTheDocument();
    expect(pilotage.remplacementsAnomalies[0]?.version).toBe(3);
    expect(pilotage.remplacementsAnomalies[0]?.saisie.reglages).toEqual([
      { type: "CORRECTIONS_REPETEES", actif: true, seuil: "3", fenetre: "48" },
      { type: "MODIFICATION_TARDIVE", actif: true, seuil: "3", fenetre: "" },
      { type: "PRIX_RECU_HORS_INTERVALLE", actif: true, seuil: "15", fenetre: "" },
      { type: "PRIX_FACTURE_HORS_CONVENU", actif: true, seuil: "2", fenetre: "25" },
    ]);
  });

  it("relie au champ le refus du serveur, sans violation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre({ refusParametresAnomalies: new ErreurApi(400, "commun.validation.invalide",
      [{ champ: "reglages[0].fenetre", code: "pilotage.anomalies.fenetre-invalide" },
        { champ: "reglages[2].seuil", code: "pilotage.anomalies.seuil-invalide" }]) });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Enregistrer les seuils" }));

    // Assert
    expect(await screen.findByText("Saisissez une fenêtre entière dans les bornes indiquées.")).toBeInTheDocument();
    expect(within(reglage("Corrections répétées")).getByLabelText("Fenêtre (heures)")).toHaveAttribute("aria-invalid", "true");
    expect(within(reglage("Prix reçu hors intervalle")).getByLabelText("Tolérance (%)")).toHaveAttribute("aria-invalid", "true");
    expect(within(reglage("Corrections répétées")).getByLabelText("Seuil (corrections)")).toHaveAttribute("aria-invalid", "false");
    expect(await violations(container)).toEqual([]);
  });

  it("propose de recharger sur un conflit de version", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ refusParametresAnomalies: new ErreurApi(409, "commun.version.conflit", [], { auteur: "Alex", modifieLe: "2026-12-05T10:00:00Z" }) });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Enregistrer les seuils" }));

    // Assert
    const alerte = await screen.findByRole("alert");
    await utilisateur.click(within(alerte).getByRole("button"));
    await waitFor(() => { expect(screen.queryByRole("alert")).not.toBeInTheDocument(); });
  });

  it("annonce un refus général", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ refusParametresAnomalies: new ErreurApi(403, "pilotage.anomalies.hors-portee") });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Enregistrer les seuils" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Les seuils de détection valent pour toute l'organisation");
  });

  it("annonce une lecture en échec", async () => {
    // Act
    rendre({ panneParametresAnomalies: new ErreurApi(503, "commun.indisponible") });

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Enregistrer les seuils" })).not.toBeInTheDocument();
  });

  it("parle anglais", async () => {
    // Act
    rendreRoute(CHEMIN, { langue: "en-CA", pilotage: new PilotageMemoire() });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Anomaly thresholds" })).toBeInTheDocument();
    const prix = await screen.findByRole("group", { name: "Received price out of range" });
    expect(within(prix).getByLabelText("Tolerance (%)")).toHaveValue("10");
  });
});
