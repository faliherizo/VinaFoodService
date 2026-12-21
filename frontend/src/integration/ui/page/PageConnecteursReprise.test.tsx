import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { rendreRoute } from "../../../test/rendu";
import { LOT_APPLIQUE, LOT_AVEC_ERREURS, RepriseMemoire, TYPE_DENREES, TYPE_OUVERTURE } from "../../../test/RepriseMemoire";
import { TAILLE_MAXIMALE_FICHIER } from "../../domaine/modele/Reprise";

const CHEMIN = "/administration/connecteurs?onglet=reprise";

function permissions(...ajoutees: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, ...ajoutees];
  return configuration;
}

function rendre(reprise = new RepriseMemoire(), configuration = permissions("integration.reprendre"), langue?: string) {
  const rendu = rendreRoute(CHEMIN, { reprise, configuration, ...(langue === undefined ? {} : { langue }) });
  return { ...rendu, reprise };
}

function rangee(numero: string): HTMLElement {
  return within(screen.getByRole("table")).getByRole("cell", { name: numero }).closest("tr") as HTMLElement;
}

function fichier(texte: string, nom = "denrees.csv"): File {
  return new File([texte], nom, { type: "text/csv" });
}

describe("PageConnecteursReprise — lots et gabarits", () => {
  it("liste les lots, leurs compteurs et leur état écrits, et propose application ou rejeu selon l'état", async () => {
    // Act
    const { container } = rendre();

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Connecteurs et reprise des données" })).toBeInTheDocument();
    expect(await screen.findByText("2 lots")).toBeInTheDocument();
    expect(rangee("L-0012")).toHaveTextContent(/L-0012Denrées2026-12-0321Validé avec erreurs/);
    expect(within(rangee("L-0012")).getByRole("button", { name: "Appliquer le lot L-0012" })).toBeInTheDocument();
    expect(within(rangee("L-0011")).getByRole("button", { name: "Rejouer le lot L-0011" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Télécharger le gabarit Denrées" })).toBeInTheDocument();
    expect(screen.getByText("Denrées : code, nom, categorie, unite_principale")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("sans reprise, ne propose ni dépôt ni application, mais garde rapports et gabarits", async () => {
    // Act
    rendre(new RepriseMemoire(), permissions());

    // Assert
    expect(await screen.findByText("2 lots")).toBeInTheDocument();
    expect(screen.queryByRole("heading", { name: "Nouveau lot de reprise" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /Appliquer le lot/ })).not.toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Rapport du lot L-0012" })).toBeInTheDocument();
  });

  it("en anglais, nomme les colonnes du gabarit en anglais et un type inconnu par son code", async () => {
    // Arrange
    const reprise = new RepriseMemoire({ types: [TYPE_DENREES, { type: "autre", colonnes: [], cleNaturelle: "x", accepteDateOuverture: false }] });

    // Act
    rendre(reprise, permissions(), "en-CA");

    // Assert
    expect(await screen.findByText("Food items: code, name, category, main_unit")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Download the autre template" })).toBeInTheDocument();
  });

  it("propose le gabarit et le dépôt de l'inventaire d'ouverture publié par l'inventaire (VF-49)", async () => {
    // Arrange
    const reprise = new RepriseMemoire({ types: [TYPE_DENREES, TYPE_OUVERTURE] });

    // Act
    rendre(reprise);

    // Assert
    expect(await screen.findByRole("button", { name: "Télécharger le gabarit Inventaire d'ouverture" })).toBeInTheDocument();
    expect(screen.getByText("Inventaire d'ouverture : site, denree")).toBeInTheDocument();
    expect(screen.getByRole("option", { name: "Inventaire d'ouverture" })).toBeInTheDocument();
  });

  it("télécharge le gabarit d'un type", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const creer = vi.spyOn(URL, "createObjectURL");
    rendre();

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Télécharger le gabarit Recettes" }));

    // Assert
    await waitFor(() => expect(creer).toHaveBeenCalledTimes(1));
    creer.mockRestore();
  });

  it("annonce un gabarit refusé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const reprise = new RepriseMemoire();
    vi.spyOn(reprise, "telechargerGabarit").mockRejectedValue(new ErreurApi(404, "integration.reprise.type-introuvable"));
    rendre(reprise);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Télécharger le gabarit Denrées" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Gabarit de reprise introuvable.");
  });

  it("annonce une panne de lecture des types et des lots", async () => {
    // Act
    rendre(new RepriseMemoire({ panne: new ErreurApi(500, "commun.erreur-interne") }));

    // Assert
    expect(await screen.findAllByRole("alert")).toHaveLength(2);
  });

  it("n'affiche aucun tableau sans lot, et pagine au-delà de dix lots", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const lots = Array.from({ length: 11 }, (_, rang) => ({ ...LOT_AVEC_ERREURS, id: `lot-${String(rang)}`, numero: rang + 1 }));
    rendre(new RepriseMemoire({ lots }));
    expect(await screen.findByText("11 lots")).toBeInTheDocument();

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "L-0011" })).toBeInTheDocument();
  });

  it("sans lot, n'affiche aucun tableau", async () => {
    // Act
    rendre(new RepriseMemoire({ lots: [] }));

    // Assert
    expect(await screen.findByText("0 lot")).toBeInTheDocument();
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
  });
});

describe("PageConnecteursReprise — dépôt d'un lot", () => {
  it("valide un lot de denrées et annonce son verdict, puis ouvre son rapport", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { reprise } = rendre();
    await utilisateur.selectOptions(await screen.findByLabelText("Type de données (obligatoire)"), "denrees");
    await utilisateur.upload(screen.getByLabelText("Fichier CSV (obligatoire)"), fichier("code;nom;categorie;unite_principale\n"));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Valider le lot" }));

    // Assert
    expect(await screen.findByText(/Lot L-0013 : Validé avec erreurs\. 2 lignes : 1 à appliquer, 0 déjà présentes, 1 rejetées\./))
      .toBeInTheDocument();
    expect(reprise.depots[0]).toMatchObject({ type: "denrees", activer: false });
    expect(screen.queryByLabelText(/Activer les recettes/)).not.toBeInTheDocument();
    await utilisateur.click(within(screen.getByRole("region", { name: "Nouveau lot de reprise" }))
      .getByRole("button", { name: "Rapport du lot L-0013" }));
    expect(await screen.findByRole("heading", { name: "Rapport du lot L-0013" })).toBeInTheDocument();
  });

  it("pour les recettes, propose et transmet leur activation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { reprise } = rendre();
    await utilisateur.selectOptions(await screen.findByLabelText("Type de données (obligatoire)"), "recettes");
    await utilisateur.upload(screen.getByLabelText("Fichier CSV (obligatoire)"), fichier("recette;etape\n", "recettes.csv"));
    await utilisateur.click(screen.getByLabelText(/Activer les recettes reprises/));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Valider le lot" }));

    // Assert
    await waitFor(() => expect(reprise.depots[0]).toMatchObject({ type: "recettes", activer: true }));
  });

  it("refuse un fichier de plus de 1 Mio sans l'envoyer, sur le champ fichier", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { reprise } = rendre();
    await utilisateur.selectOptions(await screen.findByLabelText("Type de données (obligatoire)"), "denrees");
    await utilisateur.upload(screen.getByLabelText("Fichier CSV (obligatoire)"),
      new File([new Uint8Array(TAILLE_MAXIMALE_FICHIER + 1)], "gros.csv", { type: "text/csv" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Valider le lot" }));

    // Assert
    expect(screen.getByLabelText("Fichier CSV (obligatoire)")).toHaveAttribute("aria-invalid", "true");
    expect(screen.getByText(/1 Mio/, { selector: ".erreur-champ" })).toBeInTheDocument();
    expect(reprise.depots).toEqual([]);
  });

  it("sans fichier, affiche le refus du serveur sur le champ fichier", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await utilisateur.selectOptions(await screen.findByLabelText("Type de données (obligatoire)"), "denrees");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Valider le lot" }));

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
    expect(screen.getByLabelText("Fichier CSV (obligatoire)")).toHaveAttribute("aria-invalid", "true");
    expect(screen.getByLabelText("Type de données (obligatoire)")).toHaveAttribute("aria-invalid", "false");
  });

  it("affiche le refus du type sur le champ type", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const reprise = new RepriseMemoire();
    vi.spyOn(reprise, "deposerLot").mockRejectedValue(new ErreurApi(400, "commun.validation.invalide",
      [{ champ: "type", code: "integration.reprise.type-inconnu" }]));
    rendre(reprise);
    await screen.findByLabelText("Type de données (obligatoire)");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Valider le lot" }));

    // Assert
    expect(await screen.findByText(/Choisissez un type de données à reprendre/, { selector: ".erreur-champ" })).toBeInTheDocument();
    expect(screen.getByLabelText("Type de données (obligatoire)")).toHaveAttribute("aria-invalid", "true");
  });
});

describe("PageConnecteursReprise — date d'ouverture (VF-64)", () => {
  const DATE = "Date d'ouverture (facultative)";

  /** Page ouverte sur le type inventaire d'ouverture, fichier choisi. */
  async function preparer(reprise = new RepriseMemoire({ types: [TYPE_DENREES, TYPE_OUVERTURE] })) {
    const utilisateur = userEvent.setup();
    const rendu = rendre(reprise);
    await utilisateur.selectOptions(await screen.findByLabelText("Type de données (obligatoire)"), "inventaire-ouverture");
    await utilisateur.upload(screen.getByLabelText("Fichier CSV (obligatoire)"), fichier("site;denree\n", "ouverture.csv"));
    return { ...rendu, utilisateur };
  }

  it("propose la date au seul type qui l'accepte", async () => {
    // Arrange
    const { utilisateur, container } = await preparer();
    expect(await violations(container)).toEqual([]);
    expect(screen.getByLabelText(DATE)).toHaveAccessibleDescription(/Sans date, l'ouverture est celle du jour de l'application/);

    // Act
    await utilisateur.selectOptions(screen.getByLabelText("Type de données (obligatoire)"), "denrees");

    // Assert
    expect(screen.queryByLabelText(DATE)).not.toBeInTheDocument();
  });

  it("transmet la date saisie et l'écrit dans la liste des lots", async () => {
    // Arrange
    const { utilisateur, reprise } = await preparer();
    await utilisateur.type(screen.getByLabelText(DATE), "2026-11-28");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Valider le lot" }));

    // Assert
    expect(await screen.findByText("Ouverture du 2026-11-28")).toBeInTheDocument();
    expect(reprise.depots[0]).toMatchObject({ type: "inventaire-ouverture", activer: false, dateOuverture: "2026-11-28" });
  });

  it("sans date, dépose le lot sans en inventer une", async () => {
    // Arrange
    const { utilisateur, reprise } = await preparer();

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Valider le lot" }));

    // Assert
    await waitFor(() => expect(reprise.depots[0]).toMatchObject({ dateOuverture: "" }));
    expect(screen.queryByText(/Ouverture du/)).not.toBeInTheDocument();
  });

  it("affiche sur le champ le refus d'une période close, et l'audit reste vert", async () => {
    // Arrange
    const reprise = new RepriseMemoire({ types: [TYPE_OUVERTURE] });
    vi.spyOn(reprise, "deposerLot").mockRejectedValue(new ErreurApi(400, "commun.validation.invalide",
      [{ champ: "dateOuverture", code: "inventaire.reprise.date-ouverture.periode-close" }]));
    const { utilisateur, container } = await preparer(reprise);
    await utilisateur.type(screen.getByLabelText(DATE), "2026-10-01");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Valider le lot" }));

    // Assert
    expect(await screen.findByText(/La période de cette date d'ouverture est close/, { selector: ".erreur-champ" })).toBeInTheDocument();
    expect(screen.getByLabelText(DATE)).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
  });

  it("refuse sans l'envoyer une date incomplète, que le navigateur rend vide", async () => {
    // Arrange
    const { utilisateur, reprise } = await preparer();
    Object.defineProperty(screen.getByLabelText(DATE), "validity", { value: { badInput: true } });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Valider le lot" }));

    // Assert
    expect(await screen.findByText("Le format de cette valeur est invalide.", { selector: ".erreur-champ" })).toBeInTheDocument();
    expect(reprise.depots).toEqual([]);
  });
});

describe("PageConnecteursReprise — rapport d'un lot", () => {
  it("présente le résumé et les lignes, avec chaque erreur par colonne ; filtre les rejetées", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Rapport du lot L-0012" }));
    expect(await screen.findByRole("heading", { name: "Rapport du lot L-0012" })).toBeInTheDocument();
    expect(await screen.findByText("2 lignes")).toBeInTheDocument();
    expect(screen.getByText("2 en tout : 1 à appliquer, 0 déjà présentes, 0 appliquées, 1 rejetées")).toBeInTheDocument();
    expect(screen.getByText(/Colonne unite_principale : /)).toBeInTheDocument();
    expect(screen.getByText("Cette clé apparaît déjà plus haut dans le fichier : gardez une seule ligne.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(screen.getByLabelText("Lignes rejetées seulement"));

    // Assert
    expect(await screen.findByText("1 ligne")).toBeInTheDocument();
    expect(screen.queryByRole("cell", { name: "REP-0001" })).not.toBeInTheDocument();
  });

  it("télécharge le rapport", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const creer = vi.spyOn(URL, "createObjectURL");
    rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Rapport du lot L-0012" }));

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Télécharger le rapport (CSV)" }));

    // Assert
    await waitFor(() => expect(creer).toHaveBeenCalledTimes(1));
    creer.mockRestore();
  });

  it("ferme le rapport", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Rapport du lot L-0012" }));

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Fermer le rapport" }));

    // Assert
    expect(screen.queryByRole("heading", { name: "Rapport du lot L-0012" })).not.toBeInTheDocument();
  });

  it("annonce un rapport refusé, un lot introuvable et des lignes illisibles", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const reprise = new RepriseMemoire();
    vi.spyOn(reprise, "telechargerRapport").mockRejectedValue(new ErreurApi(404, "integration.reprise.lot-introuvable"));
    vi.spyOn(reprise, "listerLignes").mockRejectedValue(new ErreurApi(500, "commun.erreur-interne"));
    rendre(reprise);
    await utilisateur.click(await screen.findByRole("button", { name: "Rapport du lot L-0012" }));

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Télécharger le rapport (CSV)" }));

    // Assert
    expect(await screen.findByText("Lot de reprise introuvable.")).toBeInTheDocument();
    expect(screen.getAllByRole("alert")).toHaveLength(2);
  });

  it("annonce un lot devenu introuvable", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const reprise = new RepriseMemoire();
    vi.spyOn(reprise, "lireLot").mockRejectedValue(new ErreurApi(404, "integration.reprise.lot-introuvable"));
    rendre(reprise);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Rapport du lot L-0011" }));

    // Assert
    expect(await screen.findByText("Lot de reprise introuvable.")).toBeInTheDocument();
  });

  it("n'affiche aucun tableau pour un lot sans ligne, et un code d'erreur inconnu tel quel", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new RepriseMemoire({ lignes: { [LOT_APPLIQUE.id]: [{ numero: 2, statut: "REJETEE", cle: "X",
      erreurs: [{ colonne: null, code: "module.code-inconnu" }] }] } }));
    await utilisateur.click(await screen.findByRole("button", { name: "Rapport du lot L-0011" }));

    // Act
    await utilisateur.click(await screen.findByLabelText("Lignes rejetées seulement"));

    // Assert
    expect(await screen.findByText("module.code-inconnu")).toBeInTheDocument();
  });
});

describe("PageConnecteursReprise — application et rejeu", () => {
  it("applique un lot sur sa version lue après confirmation, et annonce le verdict", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { reprise, container } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Appliquer le lot L-0012" }));
    const modale = screen.getByRole("dialog", { name: "Appliquer le lot L-0012" });
    expect(modale).toHaveTextContent("1 ligne sur 2 sera écrite en une seule transaction.");
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Appliquer le lot" }));

    // Assert
    expect(await screen.findByText("Lot L-0012 appliqué : 1 lignes appliquées, 0 déjà présentes, 1 rejetées.")).toBeInTheDocument();
    expect(reprise.applications).toEqual([{ id: LOT_AVEC_ERREURS.id, version: 0 }]);
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("rejoue un lot appliqué", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { reprise } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Rejouer le lot L-0011" }));
    const modale = screen.getByRole("dialog", { name: "Rejouer le lot L-0011" });
    expect(modale).toHaveTextContent("Les 3 lignes du fichier seront contrôlées à nouveau");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Rejouer le lot" }));

    // Assert
    await waitFor(() => expect(reprise.applications).toEqual([{ id: LOT_APPLIQUE.id, version: 1 }]));
  });

  it("nomme l'auteur d'une application concurrente et relit les lots", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const reprise = new RepriseMemoire();
    reprise.conflit = true;
    rendre(reprise);
    await utilisateur.click(await screen.findByRole("button", { name: "Appliquer le lot L-0012" }));
    await utilisateur.click(screen.getByRole("button", { name: "Appliquer le lot" }));
    expect(await screen.findByText(/Paul Tremblay/)).toBeInTheDocument();

    // Act
    await utilisateur.click(screen.getByRole("button", { name: /Recharger/ }));

    // Assert
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
  });

  it("annonce tout autre refus, puis ferme sans appliquer", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const reprise = new RepriseMemoire();
    vi.spyOn(reprise, "appliquerLot").mockRejectedValue(new ErreurApi(403, "integration.reprise.portee-refusee"));
    rendre(reprise);
    await utilisateur.click(await screen.findByRole("button", { name: "Appliquer le lot L-0012" }));
    await utilisateur.click(screen.getByRole("button", { name: "Appliquer le lot" }));
    expect(await screen.findByText(/Seule l'administration du client/)).toBeInTheDocument();

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });
});
