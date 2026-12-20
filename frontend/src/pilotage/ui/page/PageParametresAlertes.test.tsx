import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { PARAMETRES_ALERTES, PilotageMemoire, type DonneesPilotage } from "../../../test/PilotageMemoire";
import { rendreRoute } from "../../../test/rendu";

function rendre(donnees: DonneesPilotage = {}) {
  const pilotage = new PilotageMemoire({ denrees: [{ id: "d-sucre", nom: "Sucre granulé", uniteId: "u-kg" }], ...donnees });
  return { ...rendreRoute("/administration/alertes", { pilotage }), pilotage };
}

function reglage(nom: string) {
  return screen.getByRole("group", { name: nom });
}

describe("PageParametresAlertes", () => {
  it("présente chaque genre d'alerte avec son activation, son seuil et ses bornes, et les niveaux critiques, sans violation", async () => {
    // Act
    const { container } = rendre();

    // Assert
    expect(await screen.findByRole("group", { name: "Date limite" })).toBeInTheDocument();
    expect(within(screen.getByRole("region", { name: "Genres d'alerte" })).getAllByRole("group")).toHaveLength(5);
    expect(within(reglage("Écart")).getByLabelText("Activée")).not.toBeChecked();
    expect(within(reglage("Surplus")).getByLabelText("Seuil (portions)")).toHaveValue("1");
    expect(within(reglage("Stock critique")).getByText("Entre 0 et 100 ; 20 par défaut.")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Retirer Farine tout usage" })).toBeInTheDocument();
    expect(screen.getByLabelText("Niveau critique")).toHaveValue("20");
    expect(await violations(container)).toEqual([]);
  });

  it("enregistre les réglages et les niveaux modifiés sur la version lue", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { pilotage } = rendre();
    await utilisateur.click(within(await screen.findByRole("group", { name: "Écart" })).getByLabelText("Activée"));
    const seuil = within(reglage("Écart")).getByLabelText("Seuil (%)");
    await utilisateur.clear(seuil);
    await utilisateur.type(seuil, "15");
    await utilisateur.selectOptions(screen.getByLabelText("Site"), "Cafétéria");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer les seuils" }));

    // Assert
    expect(await screen.findByText("Seuils enregistrés.")).toBeInTheDocument();
    expect(pilotage.remplacements[0]?.version).toBe(2);
    expect(pilotage.remplacements[0]?.saisie.reglages.at(-1)).toEqual({ type: "ECART", actif: true, seuil: "15" });
    expect(pilotage.remplacements[0]?.saisie.niveaux).toEqual([{ denreeId: "d-farine", siteId: "s-caf", quantite: "20" }]);
  });

  it("ajoute une denrée trouvée par sa recherche et retire un niveau", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { pilotage } = rendre();
    await utilisateur.type(await screen.findByLabelText("Ajouter une denrée"), "suc");
    await utilisateur.click(await screen.findByRole("button", { name: "Ajouter Sucre granulé" }));
    await utilisateur.type(screen.getAllByLabelText("Niveau critique")[1] ?? document.body, "5");
    await utilisateur.click(screen.getByRole("button", { name: "Retirer Farine tout usage" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer les seuils" }));

    // Assert
    await waitFor(() => { expect(pilotage.remplacements).toHaveLength(1); });
    expect(pilotage.remplacements[0]?.saisie.niveaux).toEqual([{ denreeId: "d-sucre", siteId: null, quantite: "5" }]);
    expect(pilotage.recherches).toContain("suc");
  });

  it("annonce qu'aucune denrée ne répond à la recherche et qu'aucun niveau n'est fixé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ parametresAlertes: { ...PARAMETRES_ALERTES, niveaux: [] } });

    // Act
    await utilisateur.type(await screen.findByLabelText("Ajouter une denrée"), "riz");

    // Assert
    expect(await screen.findByText("Aucune denrée trouvée.")).toBeInTheDocument();
    expect(screen.getByText(/Aucun niveau critique/u)).toBeInTheDocument();
  });

  it("relie au champ le refus du serveur, sans violation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre({ refusParametres: new ErreurApi(400, "commun.validation.invalide",
      [{ champ: "reglages[2].seuil", code: "pilotage.alertes.seuil-invalide" }, { champ: "niveaux[0].quantite", code: "pilotage.alertes.quantite-invalide" }]) });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Enregistrer les seuils" }));

    // Assert
    expect(await screen.findByText("Saisissez un seuil entier dans les bornes indiquées.")).toBeInTheDocument();
    expect(within(reglage("Surplus")).getByLabelText("Seuil (portions)")).toHaveAttribute("aria-invalid", "true");
    expect(screen.getByLabelText("Niveau critique")).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
  });

  it("propose de recharger sur un conflit de version, et annonce un refus d'accès", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ refusParametres: new ErreurApi(409, "commun.version.conflit", [], { auteur: "Alex", modifieLe: "2026-12-05T10:00:00Z" }) });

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
    rendre({ refusParametres: new ErreurApi(403, "pilotage.alertes.hors-portee") });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Enregistrer les seuils" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Les seuils des alertes valent pour toute l'organisation");
  });

  it("nomme une denrée retirée du catalogue et parle anglais", async () => {
    // Act
    rendreRoute("/administration/alertes", { langue: "en-CA", pilotage: new PilotageMemoire({ parametresAlertes: { ...PARAMETRES_ALERTES,
      niveaux: [{ denreeId: "d-x", nomDenree: null, uniteId: null, siteId: "s-camp", quantite: 1 }] } }) });

    // Assert
    expect(await screen.findByText("Food item withdrawn from the catalogue")).toBeInTheDocument();
    expect(screen.getByRole("heading", { level: 1, name: "Alert thresholds" })).toBeInTheDocument();
  });
});
