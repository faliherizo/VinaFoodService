import { act, fireEvent, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { anomalieDoublure, PilotageMemoire, refusParChamp, type DonneesPilotage } from "../../../test/PilotageMemoire";
import { rendreRoute } from "../../../test/rendu";

const ANOMALIES = [
  anomalieDoublure(),
  anomalieDoublure({ cle: "CORRECTIONS_REPETEES|s-caf|2026-12-04|souper", type: "CORRECTIONS_REPETEES", gravite: "CRITIQUE",
    siteId: "s-caf", nomSite: "Cafétéria", cleObjet: "s-caf|2026-12-04|souper", nomObjet: "Souper", jour: "2026-12-04",
    facteurs: [{ code: "CORRECTIONS", valeur: "4" }, { code: "VALEURS", valeur: "143 → 310 → 145" }, { code: "CORRECTION", valeur: "true" }],
    faussees: [], ecran: "PRODUCTION" }),
  anomalieDoublure({ cle: "SAISIE_INCOHERENTE|s-camp|2026-12-02|diner", type: "SAISIE_INCOHERENTE", etat: "PRISE_EN_CHARGE",
    jour: "2026-12-02", facteurs: [{ code: "REGLE", valeur: "PORTIONS_SANS_PRESENCE" }, { code: "TYPE_INCONNU", valeur: "x" },
      { code: "CORRECTION", valeur: "false" }],
    ecran: "INVENTAIRE" }),
  anomalieDoublure({ cle: "MODIFICATION_TARDIVE|s-camp|2026-11-25|diner", type: "MODIFICATION_TARDIVE", etat: "JUSTIFIEE", jour: "2026-11-25" }),
];

function rendre(chemin: string, donnees: DonneesPilotage = {}, permissions: readonly string[] = [...TOUTES_PERMISSIONS,
  "pilotage.anomalies.lire", "audit.saisies.lire"]) {
  const pilotage = new PilotageMemoire({ anomalies: ANOMALIES, ...donnees });
  const configuration = new ConfigurationMemoire();
  configuration.permissions = permissions;
  return { ...rendreRoute(chemin, { pilotage, configuration }), pilotage };
}

describe("PageAnomalies", () => {
  afterEach(() => { vi.restoreAllMocks(); });

  it("liste les anomalies ouvertes avec leur type, donnée, site, jour et état, sans violation", async () => {
    // Act
    const { container, pilotage } = rendre("/administration/anomalies");

    // Assert
    const tableau = await screen.findByRole("table", { name: "Anomalies, de la plus grave à la moins grave" });
    expect(within(tableau).getAllByRole("row")).toHaveLength(4);
    expect(within(tableau).getByRole("rowheader", { name: "Avertissement · Écart hors norme" })).toBeInTheDocument();
    expect(within(tableau).getByRole("cell", { name: "3 décembre 2026" })).toBeInTheDocument();
    expect(within(tableau).getByText("Prise en charge")).toBeInTheDocument();
    expect(screen.getByText("3 anomalies depuis le 21 novembre 2026, dont 2 à examiner.")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Consulter Saisie incohérente : Dîner du 2 décembre 2026, Camp Lac-Vert" })).toBeInTheDocument();
    expect(pilotage.demandesAnomalies[0]).toEqual({ filtres: { siteId: "", type: "", etat: "", depuis: "" }, page: 1, taille: 20 });
    expect(await violations(container)).toEqual([]);
  });

  it("offre les onglets des journaux permis, l'écran courant marqué", async () => {
    // Act
    rendre("/administration/anomalies");

    // Assert
    const onglets = await screen.findByRole("navigation", { name: "Journaux et anomalies" });
    expect(within(onglets).getByRole("link", { name: "Anomalies" })).toHaveAttribute("aria-current", "page");
    expect(within(onglets).getByRole("link", { name: "Journal d'audit des saisies" })).toHaveAttribute("href", "/administration/saisies");
    expect(within(onglets).getByRole("link", { name: "Journal de configuration" })).toHaveAttribute("href", "/administration/journal");
    expect(within(onglets).queryByRole("link", { name: "Seuils des anomalies" })).not.toBeInTheDocument();
  });

  it("offre l'onglet des seuils des anomalies à qui les configure", async () => {
    // Act
    rendre("/administration/anomalies", {}, ["pilotage.anomalies.lire", "pilotage.anomalies.configurer"]);

    // Assert
    const onglets = await screen.findByRole("navigation", { name: "Journaux et anomalies" });
    expect(within(onglets).getByRole("link", { name: "Seuils des anomalies" })).toHaveAttribute("href", "/administration/anomalies/seuils");
  });

  it("n'offre pas d'onglets à qui ne lit que les anomalies", async () => {
    // Act
    rendre("/administration/anomalies", {}, ["pilotage.anomalies.lire"]);

    // Assert
    expect(await screen.findByRole("table")).toBeInTheDocument();
    expect(screen.queryByRole("navigation", { name: "Journaux et anomalies" })).not.toBeInTheDocument();
  });

  it("filtre par type, site, état et premier jour, et garde les filtres dans l'adresse", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur, pilotage } = rendre("/administration/anomalies");
    await screen.findByRole("table");
    await utilisateur.selectOptions(screen.getByLabelText("Type"), "Modification tardive");
    await utilisateur.selectOptions(screen.getByLabelText("Site"), "Camp Lac-Vert");
    await utilisateur.selectOptions(screen.getByLabelText("État"), "Justifiée");

    // Act
    await utilisateur.type(screen.getByLabelText("Depuis le"), "2026-11-20");

    // Assert
    expect(await screen.findByRole("rowheader", { name: "Avertissement · Modification tardive" })).toBeInTheDocument();
    expect(routeur.state.location.search).toBe("?site=s-camp&type=MODIFICATION_TARDIVE&etat=JUSTIFIEE&depuis=2026-11-20");
    expect(pilotage.demandesAnomalies.at(-1)?.filtres).toEqual({ siteId: "s-camp", type: "MODIFICATION_TARDIVE", etat: "JUSTIFIEE",
      depuis: "2026-11-20" });
  });

  it("exporte en CSV toutes les anomalies des filtres de l'adresse, sans violation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const creer = vi.spyOn(URL, "createObjectURL");
    const { container, pilotage } = rendre("/administration/anomalies?site=s-camp&type=MODIFICATION_TARDIVE&etat=JUSTIFIEE");
    await screen.findByRole("table");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Exporter en CSV" }));

    // Assert
    await waitFor(() => { expect(creer).toHaveBeenCalledTimes(1); });
    expect(pilotage.exportsAnomalies).toEqual([{ siteId: "s-camp", type: "MODIFICATION_TARDIVE", etat: "JUSTIFIEE", depuis: "" }]);
    expect(await violations(container)).toEqual([]);
  });

  it("annonce l'export en préparation, bouton suspendu", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre("/administration/anomalies", { exportAnomaliesSuspendu: true });
    await screen.findByRole("table");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Exporter en CSV" }));

    // Assert
    expect(await screen.findByText("Export des anomalies en préparation…")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Exporter en CSV" })).toBeDisabled();
  });

  it("affiche le refus d'un export trop vaste", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre("/administration/anomalies", { refusExportAnomalies: new ErreurApi(422, "pilotage.anomalies.export-trop-vaste") });
    await screen.findByRole("table");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Exporter en CSV" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("L'export compte plus de 5 000 anomalies");
  });

  it("garde deux filtres choisis avant que la page n'ait rendu le premier", async () => {
    // Arrange
    const { routeur } = rendre("/administration/anomalies");
    await screen.findByRole("table");

    // Act
    // Les deux choix tombent dans le même lot de rendu, comme deux sélections rapides.
    act(() => {
      fireEvent.change(screen.getByLabelText("Type"), { target: { value: "MODIFICATION_TARDIVE" } });
      fireEvent.change(screen.getByLabelText("État"), { target: { value: "JUSTIFIEE" } });
    });

    // Assert
    await waitFor(() => { expect(routeur.state.location.search).toBe("?type=MODIFICATION_TARDIVE&etat=JUSTIFIEE"); });
  });

  it("annonce l'absence d'anomalie depuis le premier jour examiné", async () => {
    // Act
    rendre("/administration/anomalies?type=CORRECTIONS_REPETEES&site=s-camp");

    // Assert
    expect(await screen.findByText("Aucune anomalie détectée depuis le 21 novembre 2026.")).toBeInTheDocument();
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
  });

  it("annonce les détecteurs indisponibles sans masquer les autres anomalies", async () => {
    // Act
    rendre("/administration/anomalies", { detecteursIndisponibles: ["presences-hors-norme"] });

    // Assert
    expect(await screen.findByText("Un détecteur est indisponible : ses anomalies ne sont pas affichées.")).toBeInTheDocument();
    expect(screen.getByRole("table")).toBeInTheDocument();
  });

  it("signale une lecture en échec", async () => {
    // Act
    rendre("/administration/anomalies", { panneAnomalies: new ErreurApi(503, "commun.erreur-interne", []) });

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });

  it("pagine la liste et garde la page dans l'adresse", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const nombreuses = Array.from({ length: 25 }, (_, rang) => anomalieDoublure({ cle: `ECART_HORS_NORME|s-camp|j${String(rang)}` }));
    const { routeur } = rendre("/administration/anomalies", { anomalies: nombreuses });
    await screen.findByRole("table");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    await waitFor(() => { expect(screen.getAllByRole("row")).toHaveLength(6); });
    expect(routeur.state.location.search).toBe("?page=2");
  });

  it("explique une anomalie : facteurs écrits, analyses faussées, liens vers la correction et l'historique, sans violation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre("/administration/anomalies");

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: /^Examiner Écart hors norme/u }));

    // Assert
    const modale = screen.getByRole("dialog", { name: "Examiner l'anomalie" });
    expect(within(modale).getByText("Valeur saisie")).toBeInTheDocument();
    expect(within(modale).getByText("310")).toBeInTheDocument();
    expect(within(modale).getByText(/4 décembre 2026/u)).toBeInTheDocument();
    expect(within(modale).getByText("Prévision des présences")).toBeInTheDocument();
    expect(within(modale).getByRole("link", { name: "Corriger la donnée" })).toHaveAttribute("href", "/planification/previsions");
    expect(within(modale).getByRole("link", { name: "Historique de la donnée" }))
      .toHaveAttribute("href", "/administration/saisies?objet=s-camp%7C2026-12-03%7Cdiner");
    expect(await violations(container)).toEqual([]);
  });

  it("écrit les codes, les booléens et le texte des facteurs, et mène à l'écran où corriger", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre("/administration/anomalies");
    await screen.findByRole("table");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: /^Examiner Corrections répétées/u }));

    // Assert
    const modale = screen.getByRole("dialog");
    expect(within(modale).getByText("Oui")).toBeInTheDocument();
    expect(within(modale).getByText("143 → 310 → 145")).toBeInTheDocument();
    expect(within(modale).queryByText("Ce qu'elle peut fausser")).not.toBeInTheDocument();
    expect(within(modale).getByRole("link", { name: "Corriger la donnée" })).toHaveAttribute("href", "/site/journee?siteId=s-caf&jour=2026-12-04");
  });

  it("explique un prix facturé hors du prix convenu par ses facteurs et mène au contrôle des prix de sa semaine, sans violation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const facture = anomalieDoublure({ cle: "PRIX_FACTURE_HORS_CONVENU:FACTURE:f-1|d-1:facture", type: "PRIX_FACTURE_HORS_CONVENU",
      cleObjet: "f-1|d-1", nomObjet: "Poitrine de poulet", jour: "2026-12-14", ecran: "PRIX_FACTURES", faussees: ["RAPPORTS_COUTS"],
      facteurs: [{ code: "FACTURE", valeur: "F-2026-0042" }, { code: "ACCORD", valeur: "CA-2026-014" },
        { code: "LIVREE_LE", valeur: "2026-12-11" }, { code: "PRIX_CONVENU", valeur: "88" }, { code: "PRIX_FACTURE", valeur: "99" },
        { code: "ECART_MONTANT", valeur: "33" }, { code: "TOLERANCE_MONTANT", valeur: "0" }] });
    const { container } = rendre("/administration/anomalies", { anomalies: [facture] });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: /^Examiner Prix facturé hors prix convenu/u }));

    // Assert
    const modale = screen.getByRole("dialog", { name: "Examiner l'anomalie" });
    expect(within(modale).getByText("Contrat")).toBeInTheDocument();
    expect(within(modale).getByText("CA-2026-014")).toBeInTheDocument();
    expect(within(modale).getByText("Prix facturé")).toBeInTheDocument();
    expect(within(modale).getByText("Écart sur la ligne")).toBeInTheDocument();
    expect(within(modale).getByText("Livrée le")).toBeInTheDocument();
    expect(within(modale).getByRole("link", { name: "Corriger la donnée" }))
      .toHaveAttribute("href", "/finances/prix-factures?semaine=2026-W51&ecarts=1");
    expect(await violations(container)).toEqual([]);
  });

  it("traduit la règle d'une saisie incohérente et garde un code inconnu tel quel", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre("/administration/anomalies");
    await screen.findByRole("table");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: /^Consulter Saisie incohérente/u }));

    // Assert
    const modale = screen.getByRole("dialog");
    expect(within(modale).getByText("Portions servies sans présence saisie")).toBeInTheDocument();
    expect(within(modale).getByText("TYPE_INCONNU")).toBeInTheDocument();
    expect(within(modale).getByText("Non")).toBeInTheDocument();
    expect(within(modale).getByRole("link", { name: "Corriger la donnée" })).toHaveAttribute("href", "/site/inventaire?site=s-camp");
  });

  it("prend en charge une anomalie sans motif et ferme la modale", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { pilotage } = rendre("/administration/anomalies");
    await utilisateur.click(await screen.findByRole("button", { name: /^Examiner Écart hors norme/u }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer la décision" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).not.toBeInTheDocument(); });
    expect(pilotage.traitements).toEqual([{ cle: "ECART_HORS_NORME|s-camp|2026-12-03|diner", siteId: "s-camp", decision: "PRISE_EN_CHARGE",
      motif: "" }]);
  });

  it("exclut une anomalie des calculs avec son motif", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { pilotage } = rendre("/administration/anomalies");
    await utilisateur.click(await screen.findByRole("button", { name: /^Examiner Écart hors norme/u }));
    await utilisateur.click(screen.getByLabelText("Exclure des calculs"));
    await utilisateur.type(screen.getByLabelText("Motif"), "Visite d'une équipe de forage");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer la décision" }));

    // Assert
    await waitFor(() => { expect(pilotage.traitements).toHaveLength(1); });
    expect(pilotage.traitements[0]).toMatchObject({ decision: "EXCLUE", motif: "Visite d'une équipe de forage" });
  });

  it("relie au motif le refus du serveur, sans violation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre("/administration/anomalies", { refusTraitement: refusParChamp("motif", "pilotage.anomalie.motif-requis") });
    await utilisateur.click(await screen.findByRole("button", { name: /^Examiner Écart hors norme/u }));
    await utilisateur.click(screen.getByLabelText("Justifier (la valeur est juste)"));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer la décision" }));

    // Assert
    const motif = screen.getByLabelText("Motif");
    expect(await screen.findByText("Indiquez pourquoi la valeur est juste ou pourquoi l'exclure des calculs.")).toBeInTheDocument();
    expect(motif).toHaveAttribute("aria-invalid", "true");
    expect(motif).toHaveAttribute("aria-required", "true");
    expect(await violations(container)).toEqual([]);
  });

  it("affiche un refus général du serveur dans la modale", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre("/administration/anomalies", { refusTraitement: new ErreurApi(404, "pilotage.anomalie.introuvable", []) });
    await utilisateur.click(await screen.findByRole("button", { name: /^Examiner Écart hors norme/u }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer la décision" }));

    // Assert
    expect(await within(screen.getByRole("dialog")).findByRole("alert")).toBeInTheDocument();
  });
});
