import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { rendreRoute } from "../../../test/rendu";
import {
  CAMP, CONTRAT, FOURNISSEUR, LISTE_APPLIQUEE, LISTE_EN_EXAMEN, TarificationMemoire,
} from "../../../test/TarificationMemoire";
import type { Perimetre } from "../../domaine/modele/Tarification";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";

const CHEMIN = "/approvisionnement/prix";
const LECTURE = "tarification.lire";
const CHARGEMENT = "tarification.charger";
const ECRITURE = "tarification.ecrire";

function permissions(...ajoutees: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, ...ajoutees];
  return configuration;
}

function acheteur(): ConfigurationMemoire {
  return permissions(LECTURE, CHARGEMENT, ECRITURE);
}

function lignes(): HTMLElement[] {
  return within(screen.getByRole("table")).getAllByRole("row").slice(1);
}

type Utilisateur = ReturnType<typeof userEvent.setup>;

async function choisirFournisseur(utilisateur: Utilisateur, libelle: string): Promise<void> {
  const champ = screen.getByRole("combobox", { name: libelle });
  await within(champ).findByRole("option", { name: "DISTRIBUTION-NORD — Distribution Nord" });
  await utilisateur.selectOptions(champ, "DISTRIBUTION-NORD — Distribution Nord");
}

describe("PagePrixContrats — listes de prix", () => {
  it("présente le seuil, la carte de chargement et les listes, avec le bandeau de quarantaine", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { configuration: acheteur() });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Prix et contrats d'approvisionnement" })).toBeInTheDocument();
    expect(await screen.findByText("2 listes de prix")).toBeInTheDocument();
    expect(screen.getByText("Attention : 1 ligne en quarantaine.")).toBeInTheDocument();
    expect(screen.getByRole("tab", { name: "Quarantaine (1)" })).toHaveAttribute("aria-selected", "false");
    expect(await screen.findByText(/Seuil de variation : 25/)).toBeInTheDocument();
    const [enExamen, appliquee] = lignes();
    expect(enExamen).toHaveTextContent("Distribution NordDès le 2026-11-30Fichier21 en quarantaineExaminer");
    expect(appliquee).toHaveTextContent("Distribution NordDu 2026-11-02 au 2026-11-29Fichier2RemplacéeConsulter");
    expect(within(screen.getByRole("row", { name: /2026-11-30/ })).getByRole("link", { name: "Examiner" }))
      .toHaveAttribute("href", `/approvisionnement/prix/listes/${LISTE_EN_EXAMEN.id}`);
    expect(screen.getByRole("button", { name: "Charger et contrôler" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("sans chargement ni écriture, ne propose ni la carte de chargement ni la modification du seuil", async () => {
    // Act
    rendreRoute(CHEMIN, { configuration: permissions(LECTURE) });

    // Assert
    expect(await screen.findByText("2 listes de prix")).toBeInTheDocument();
    expect(await screen.findByText(/Seuil de variation : 25/)).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Charger et contrôler" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Modifier le seuil" })).not.toBeInTheDocument();
  });

  it("n'affiche aucun bandeau quand rien n'est à examiner", async () => {
    // Act
    rendreRoute(CHEMIN, { configuration: acheteur(), tarification: new TarificationMemoire({ listes: [LISTE_APPLIQUEE] }) });

    // Assert
    expect(await screen.findByText("1 liste de prix")).toBeInTheDocument();
    expect(screen.getByRole("tab", { name: "Quarantaine (0)" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Examiner" })).not.toBeInTheDocument();
  });

  it("filtre les listes par fournisseur et revient à la première page", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new TarificationMemoire();
    rendreRoute(CHEMIN, { configuration: acheteur(), tarification: memoire });
    await screen.findByText("2 listes de prix");

    // Act
    await choisirFournisseur(utilisateur, "Fournisseur");

    // Assert
    await waitFor(() => { expect(memoire.filtres.at(-1)).toEqual({ fournisseurId: "f-dn", quarantaine: false }); });
    expect(await screen.findByText("2 listes de prix")).toBeInTheDocument();
  });

  it("annonce l'absence de liste", async () => {
    // Act
    rendreRoute(CHEMIN, { configuration: acheteur(), tarification: new TarificationMemoire({ listes: [] }) });

    // Assert
    expect(await screen.findByText("Aucune liste de prix. Chargez une liste.")).toBeInTheDocument();
  });

  it("annonce une panne de lecture des listes", async () => {
    // Act
    rendreRoute(CHEMIN, { configuration: acheteur(), tarification: new TarificationMemoire({ panne: new Error("réseau") }) });

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });
});

describe("PagePrixContrats — chargement d'une liste", () => {
  it("charge le fichier CSV et annonce le rapport, avec un lien vers la liste", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new TarificationMemoire();
    const { container } = rendreRoute(CHEMIN, { configuration: acheteur(), tarification: memoire });
    await screen.findByRole("button", { name: "Charger et contrôler" });
    await choisirFournisseur(utilisateur, "Fournisseur (obligatoire)");
    await utilisateur.type(screen.getByLabelText("En vigueur le (obligatoire)"), "2026-12-07");
    await utilisateur.upload(screen.getByLabelText("Fichier CSV (obligatoire)"),
      new File(["code_produit;prix\nDN-44120;abc\n"], "liste.csv", { type: "text/csv" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Charger et contrôler" }));

    // Assert
    const rapport = await screen.findByText(/Liste rejetée : 1 lignes en erreur sur 3/);
    expect(within(rapport).getByRole("link", { name: "Consulter" })).toHaveAttribute("href", "/approvisionnement/prix/listes/l-3");
    expect(memoire.charges).toHaveLength(1);
    expect(memoire.charges[0]).toMatchObject({ fournisseurId: "f-dn", enVigueurLe: "2026-12-07" });
    expect(await memoire.charges[0]?.fichier.text()).toBe("code_produit;prix\nDN-44120;abc\n");
    expect(await violations(container)).toEqual([]);
  });

  it("n'envoie pas un fichier de plus de 1 Mio et le dit sur le champ, puis envoie le fichier suivant", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new TarificationMemoire();
    const { container } = rendreRoute(CHEMIN, { configuration: acheteur(), tarification: memoire });
    await screen.findByRole("button", { name: "Charger et contrôler" });
    await choisirFournisseur(utilisateur, "Fournisseur (obligatoire)");
    await utilisateur.type(screen.getByLabelText("En vigueur le (obligatoire)"), "2026-12-07");
    const champ = screen.getByLabelText("Fichier CSV (obligatoire)");
    await utilisateur.upload(champ, new File(["x".repeat(1_048_577)], "liste.csv", { type: "text/csv" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Charger et contrôler" }));

    // Assert
    expect(await screen.findByText("Le fichier dépasse 1 Mio : découpez-le en plusieurs listes.")).toBeInTheDocument();
    expect(champ).toHaveAttribute("aria-invalid", "true");
    expect(memoire.charges).toHaveLength(0);
    expect(await violations(container)).toEqual([]);
    await utilisateur.upload(champ, new File(["x".repeat(1_048_576)], "liste.csv", { type: "text/csv" }));
    await utilisateur.click(screen.getByRole("button", { name: "Charger et contrôler" }));
    await waitFor(() => { expect(memoire.charges).toHaveLength(1); });
    expect(screen.queryByText("Le fichier dépasse 1 Mio : découpez-le en plusieurs listes.")).not.toBeInTheDocument();
  });

  it("nomme chaque champ refusé, fichier compris, quand rien n'est saisi", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { configuration: acheteur() });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Charger et contrôler" }));

    // Assert
    expect(await screen.findByText("Choisissez un fichier CSV non vide.")).toBeInTheDocument();
    expect(screen.getByLabelText("Fichier CSV (obligatoire)")).toHaveAttribute("aria-invalid", "true");
    expect(screen.getByText("Choisissez un fournisseur de votre organisation.")).toBeInTheDocument();
    expect(screen.getByText("Choisissez une date à au plus 366 jours d'aujourd'hui.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });
});

describe("PagePrixContrats — seuil de variation", () => {
  it("modifie le seuil dans une modale, avec la version lue", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { configuration: acheteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier le seuil" }));
    const modale = screen.getByRole("dialog", { name: "Seuil de variation" });
    expect(await violations(modale)).toEqual([]);
    const champ = within(modale).getByLabelText("Seuil de variation (%)");
    await utilisateur.clear(champ);
    await utilisateur.type(champ, "30");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le seuil" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).not.toBeInTheDocument(); });
    expect(await screen.findByText(/Seuil de variation : 30/)).toBeInTheDocument();
  });

  it("refuse un seuil invalide en nommant le champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { configuration: acheteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier le seuil" }));
    const modale = screen.getByRole("dialog");
    await utilisateur.clear(within(modale).getByLabelText("Seuil de variation (%)"));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le seuil" }));

    // Assert
    expect(await within(modale).findByText("Saisissez un seuil entier de 1 à 1 000 %.")).toBeInTheDocument();
    expect(await violations(modale)).toEqual([]);
  });

  it("annonce une modification concurrente et relit sans fermer la modale", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new TarificationMemoire();
    memoire.conflit = true;
    rendreRoute(CHEMIN, { configuration: acheteur(), tarification: memoire });
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier le seuil" }));
    const modale = screen.getByRole("dialog");
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le seuil" }));
    expect(await within(modale).findByText(/Julie Gagnon a enregistré une autre version/)).toBeInTheDocument();

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Recharger la version courante" }));

    // Assert
    await waitFor(() => { expect(within(modale).queryByText(/Julie Gagnon/)).not.toBeInTheDocument(); });
    expect(screen.getByRole("dialog")).toBeInTheDocument();
  });
});

describe("PagePrixContrats — contrats et quarantaine", () => {
  it("liste les contrats avec leurs sites desservis et leur état", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { configuration: acheteur() });

    // Act
    await utilisateur.click(await screen.findByRole("tab", { name: "Contrats d'approvisionnement" }));

    // Assert
    expect(await screen.findByText("1 contrat")).toBeInTheDocument();
    expect(lignes()[0]).toHaveTextContent("CA-2026-014Distribution NordDu 2026-01-01 au 2027-12-31Camp de démonstration1En vigueur");
    expect(screen.getByRole("link", { name: "CA-2026-014" })).toHaveAttribute("href", `/approvisionnement/prix/contrats/${CONTRAT.id}`);
    expect(await violations(container)).toEqual([]);
  });

  it("annonce l'absence de contrat et ne propose pas la création sans écriture", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { configuration: permissions(LECTURE), tarification: new TarificationMemoire({ contrats: [] }) });

    // Act
    await utilisateur.click(await screen.findByRole("tab", { name: "Contrats d'approvisionnement" }));

    // Assert
    expect(await screen.findByText("Aucun contrat d'approvisionnement.")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Nouveau contrat" })).not.toBeInTheDocument();
  });

  it("annonce une panne de lecture des contrats", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { configuration: acheteur(), tarification: new TarificationMemoire({ panne: new Error("réseau") }) });

    // Act
    await utilisateur.click(await screen.findByRole("tab", { name: "Contrats d'approvisionnement" }));

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });

  it("crée un contrat et ouvre sa fiche", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendreRoute(CHEMIN, { configuration: acheteur() });
    await utilisateur.click(await screen.findByRole("tab", { name: "Contrats d'approvisionnement" }));
    await utilisateur.click(await screen.findByRole("button", { name: "Nouveau contrat" }));
    const modale = screen.getByRole("dialog", { name: "Nouveau contrat" });
    expect(await violations(modale)).toEqual([]);
    await choisirFournisseur(utilisateur, "Fournisseur (obligatoire)");
    await utilisateur.type(within(modale).getByLabelText(/^Numéro/), "ca-2027-001");
    await utilisateur.type(within(modale).getByLabelText("Du (obligatoire)"), "2027-01-01");
    await utilisateur.type(within(modale).getByLabelText("Au (obligatoire)"), "2027-12-31");
    await utilisateur.click(within(modale).getByRole("checkbox", { name: "DEMO-CAF — Cafétéria de démonstration" }));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Créer le contrat" }));

    // Assert
    await waitFor(() => { expect(routeur.state.location.pathname).toBe("/approvisionnement/prix/contrats/c-2"); });
    expect(await screen.findByRole("heading", { level: 1, name: "Contrat CA-2027-001" })).toBeInTheDocument();
  });

  it("refuse un contrat sans numéro ni site, l'erreur reliée au groupe de sites", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { configuration: acheteur() });
    await utilisateur.click(await screen.findByRole("tab", { name: "Contrats d'approvisionnement" }));
    await utilisateur.click(await screen.findByRole("button", { name: "Nouveau contrat" }));
    const modale = screen.getByRole("dialog");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Créer le contrat" }));

    // Assert
    expect(await within(modale).findByText("Cochez au moins un site desservi.")).toBeInTheDocument();
    expect(within(modale).getByRole("group", { name: "Sites desservis" })).toHaveAccessibleDescription("Cochez au moins un site desservi.");
    expect(within(modale).getByText("Saisissez un numéro de 1 à 40 caractères : lettres, chiffres, . _ - /.")).toBeInTheDocument();
    expect(await violations(modale)).toEqual([]);
  });

  it("ferme la modale de contrat sans rien créer", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { configuration: acheteur() });
    await utilisateur.click(await screen.findByRole("tab", { name: "Contrats d'approvisionnement" }));
    await utilisateur.click(await screen.findByRole("button", { name: "Nouveau contrat" }));

    // Act
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("le bandeau ouvre l'onglet de quarantaine, qui ne liste que les listes à examiner", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new TarificationMemoire();
    const { container } = rendreRoute(CHEMIN, { configuration: acheteur(), tarification: memoire });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Examiner" }));

    // Assert
    expect(screen.getByRole("tab", { name: "Quarantaine (1)" })).toHaveAttribute("aria-selected", "true");
    expect(await screen.findByText("1 liste à examiner")).toBeInTheDocument();
    expect(screen.getByRole("heading", { level: 2, name: "Listes à examiner" })).toBeInTheDocument();
    expect(memoire.filtres.at(-1)).toEqual({ fournisseurId: "", quarantaine: true });
    expect(await violations(container)).toEqual([]);
  });

  it("annonce une quarantaine vide", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { configuration: acheteur(), tarification: new TarificationMemoire({ listes: [LISTE_APPLIQUEE] }) });

    // Act
    await utilisateur.click(await screen.findByRole("tab", { name: "Quarantaine (0)" }));

    // Assert
    expect(await screen.findByText("Aucune liste en quarantaine.")).toBeInTheDocument();
  });

  it("compte aussi les listes rejetées dans le bandeau et l'onglet", async () => {
    // Act
    rendreRoute(CHEMIN, { configuration: acheteur(),
      tarification: new TarificationMemoire({ listes: [{ ...LISTE_APPLIQUEE, id: "l-9", etat: "REJETEE", enErreur: 1, finVigueur: null }] }) });

    // Assert
    expect(await screen.findByRole("tab", { name: "Quarantaine (1)" })).toBeInTheDocument();
    expect(screen.getByText("Attention : 0 ligne en quarantaine.")).toBeInTheDocument();
    expect(await screen.findByText("Rejetée : 1 en erreur")).toBeInTheDocument();
  });
});

function perimetre(nature: Perimetre): TarificationMemoire {
  const memoire = new TarificationMemoire();
  memoire.references = nature === "FOURNISSEUR" ? { fournisseurs: [FOURNISSEUR], sites: [], perimetre: nature }
    : { fournisseurs: [FOURNISSEUR], sites: [CAMP], perimetre: nature };
  return memoire;
}

describe("PagePrixContrats — périmètre (VF-03b)", () => {
  it("dit le périmètre de tout le tenant", async () => {
    // Act
    rendreRoute(CHEMIN, { configuration: acheteur() });

    // Assert
    expect(await screen.findByText("Prix et contrats de tous les fournisseurs du tenant.")).toBeInTheDocument();
  });

  it("au fournisseur : ses listes et sa carte de chargement, sans contrats, seuil en lecture seule", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { configuration: acheteur(), tarification: perimetre("FOURNISSEUR") });

    // Assert
    expect(await screen.findByText("Vos listes de prix : chargez-les et suivez leur contrôle.")).toBeInTheDocument();
    expect(screen.getAllByRole("tab").map((onglet) => onglet.textContent)).toEqual(["Listes de prix", "Quarantaine (1)"]);
    expect(await screen.findByText(/Seuil de variation : 25/)).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Modifier le seuil" })).not.toBeInTheDocument();
    expect(await screen.findByRole("combobox", { name: "Fournisseur (obligatoire)" })).toHaveValue(FOURNISSEUR.id);
    expect(await violations(container)).toEqual([]);
  });

  it("au fournisseur, le bandeau ouvre l'onglet de quarantaine, le second", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { configuration: acheteur(), tarification: perimetre("FOURNISSEUR") });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Examiner" }));

    // Assert
    expect(screen.getByRole("tab", { name: "Quarantaine (1)" })).toHaveAttribute("aria-selected", "true");
  });

  it("au chef de site : prix et contrats de ses sites, sans chargement, ni seuil, ni nouveau contrat", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { configuration: acheteur(), tarification: perimetre("SITES") });
    await screen.findByText("Prix des fournisseurs de vos sites, et leurs contrats.");

    // Act
    await utilisateur.click(screen.getByRole("tab", { name: "Contrats d'approvisionnement" }));

    // Assert
    expect(await screen.findByText(CONTRAT.numero)).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Nouveau contrat" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Charger et contrôler" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("annonce la lecture du périmètre en cours, sans onglets", () => {
    // Act
    rendreRoute(CHEMIN, { configuration: acheteur() });

    // Assert
    expect(screen.getByRole("status")).toHaveTextContent("Chargement");
    expect(screen.queryByRole("tab")).not.toBeInTheDocument();
  });

  it("annonce une panne de lecture des références, sans onglets", async () => {
    // Arrange
    const memoire = new TarificationMemoire();
    memoire.panneReferences = new ErreurApi(403, "tarification.portee.refusee");

    // Act
    rendreRoute(CHEMIN, { configuration: acheteur(), tarification: memoire });

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
    expect(screen.queryByRole("tab")).not.toBeInTheDocument();
  });
});
