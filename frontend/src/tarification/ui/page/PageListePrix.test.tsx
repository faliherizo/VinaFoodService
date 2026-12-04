import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { rendreRoute } from "../../../test/rendu";
import {
  LIGNE_APPLIQUEE, LIGNE_SUSPECTE, LISTE_APPLIQUEE, LISTE_EN_EXAMEN, TarificationMemoire,
} from "../../../test/TarificationMemoire";

const CHEMIN = `/approvisionnement/prix/listes/${LISTE_EN_EXAMEN.id}`;

function permissions(...ajoutees: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "tarification.lire", ...ajoutees];
  return configuration;
}

function examinateur(): ConfigurationMemoire {
  return permissions("tarification.ecrire");
}

function rangee(numero: number): HTMLElement {
  const cellule = within(screen.getByRole("table")).getByRole("cell", { name: String(numero) });
  return cellule.closest("tr") as HTMLElement;
}

describe("PageListePrix — rapport ligne par ligne", () => {
  it("présente l'en-tête et chaque ligne : ancien et nouveau prix, variation signée et statut écrits", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { configuration: examinateur() });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Liste de prix de Distribution Nord" })).toBeInTheDocument();
    expect(screen.getByText("Dès le 2026-11-30")).toBeInTheDocument();
    expect(screen.getByText("2 lignes, 1 en quarantaine, 0 en erreur")).toBeInTheDocument();
    expect(await screen.findByText("2 lignes")).toBeInTheDocument();
    expect(rangee(2)).toHaveTextContent(/DN-44120Poitrine de poulet désosséeCaisse de 4 × 4,5 kg89,50 \$113,90 \$\+27,3\s%En quarantaine/);
    expect(rangee(3)).toHaveTextContent(/DN-20410Lait 2 %Caisse de 4 × 4 l21,40 \$21,90 \$\+2,3\s%Appliquée/);
    expect(within(rangee(3)).queryByRole("button")).not.toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Accepter la ligne 2" })).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Retour aux prix et contrats" })).toHaveAttribute("href", "/approvisionnement/prix");
    expect(await violations(container)).toEqual([]);
  });

  it("au fournisseur, n'offre pas l'examen même avec l'écriture (VF-03b)", async () => {
    // Arrange
    const memoire = new TarificationMemoire();
    memoire.references = { ...memoire.references, perimetre: "FOURNISSEUR" };

    // Act
    rendreRoute(CHEMIN, { configuration: examinateur(), tarification: memoire });

    // Assert
    expect(await screen.findByText("2 lignes")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Accepter la ligne 2" })).not.toBeInTheDocument();
  });

  it("sans écriture, n'offre pas l'examen", async () => {
    // Act
    rendreRoute(CHEMIN, { configuration: permissions() });

    // Assert
    expect(await screen.findByText("2 lignes")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Accepter la ligne 2" })).not.toBeInTheDocument();
  });

  it("présente les erreurs d'une ligne, par colonne, et le motif d'un rejet ; une valeur absente est écrite", async () => {
    // Arrange
    const enErreur = { ...LIGNE_APPLIQUEE, numero: 4, statut: "EN_ERREUR" as const, prix: null, ancienPrix: null, variation: null,
      designation: null, format: null, prixSaisi: "abc",
      erreurs: [{ colonne: "prix", code: "tarification.ligne.prix-invalide" }, { colonne: null, code: "tarification.ligne.doublon" }] };
    const rejetee = { ...LIGNE_SUSPECTE, numero: 5, statut: "REJETEE" as const, motif: "Prix non négocié" };
    const memoire = new TarificationMemoire({ lignes: { [LISTE_EN_EXAMEN.id]: [enErreur, rejetee] } });

    // Act
    rendreRoute(CHEMIN, { configuration: examinateur(), tarification: memoire });

    // Assert
    expect(await screen.findByText("Colonne prix : Saisissez un prix positif, d'au plus 1 000 000 et 4 décimales.")).toBeInTheDocument();
    expect(screen.getByText("Ce code produit figure déjà plus haut dans le fichier.")).toBeInTheDocument();
    expect(rangee(4)).toHaveTextContent("Saisi : abc");
    expect(rangee(4)).toHaveTextContent("AucunSaisi : abcAucun");
    expect(screen.getByText("Motif : Prix non négocié")).toBeInTheDocument();
  });

  it("filtre les lignes par statut", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { configuration: examinateur() });
    await screen.findByText("2 lignes");

    // Act
    await utilisateur.selectOptions(screen.getByRole("combobox", { name: "Statut des lignes" }), "En quarantaine");

    // Assert
    expect(await screen.findByText("1 ligne")).toBeInTheDocument();
    expect(within(screen.getByRole("table")).queryByRole("cell", { name: "3" })).not.toBeInTheDocument();
  });

  it("annonce une liste sans ligne au statut choisi", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { configuration: examinateur() });
    await screen.findByText("2 lignes");

    // Act
    await utilisateur.selectOptions(screen.getByRole("combobox", { name: "Statut des lignes" }), "En erreur");

    // Assert
    expect(await screen.findByText("0 ligne")).toBeInTheDocument();
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
  });

  it("présente une liste remplacée", async () => {
    // Act
    rendreRoute(`/approvisionnement/prix/listes/${LISTE_APPLIQUEE.id}`, { configuration: examinateur() });

    // Assert
    expect(await screen.findByText("Du 2026-11-02 au 2026-11-29")).toBeInTheDocument();
    expect(screen.getByText("Remplacée")).toBeInTheDocument();
    expect(await screen.findByText("0 ligne")).toBeInTheDocument();
  });

  it("annonce une liste introuvable", async () => {
    // Act
    const { container } = rendreRoute("/approvisionnement/prix/listes/inconnue", { configuration: examinateur() });

    // Assert
    expect(await screen.findByText("Cette liste de prix est introuvable.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("annonce une panne de lecture des lignes", async () => {
    // Arrange
    const memoire = new TarificationMemoire();
    memoire.listerLignes = () => Promise.reject(new Error("réseau"));

    // Act
    rendreRoute(CHEMIN, { configuration: examinateur(), tarification: memoire });

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
  });
});

describe("PageListePrix — examen de la quarantaine", () => {
  it("accepte une ligne : elle est appliquée et la liste n'est plus en examen", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { configuration: examinateur() });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Accepter la ligne 2" }));

    // Assert
    await waitFor(() => { expect(rangee(2)).toHaveTextContent("Acceptée"); });
    expect(await screen.findByText("2 lignes, 0 en quarantaine, 0 en erreur")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Accepter la ligne 2" })).not.toBeInTheDocument();
  });

  it("annonce une modification concurrente à l'acceptation et relit la liste", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new TarificationMemoire();
    memoire.conflit = true;
    const { container } = rendreRoute(CHEMIN, { configuration: examinateur(), tarification: memoire });
    await utilisateur.click(await screen.findByRole("button", { name: "Accepter la ligne 2" }));
    expect(await screen.findByText(/Julie Gagnon a enregistré une autre version/)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Recharger la version courante" }));

    // Assert
    await waitFor(() => { expect(screen.queryByText(/Julie Gagnon/)).not.toBeInTheDocument(); });
    expect(screen.getByRole("button", { name: "Accepter la ligne 2" })).toBeEnabled();
  });

  it("annonce une ligne déjà examinée par son code", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new TarificationMemoire();
    memoire.accepterLigne = () => Promise.reject(new ErreurApi(409, "tarification.ligne.non-en-quarantaine"));
    rendreRoute(CHEMIN, { configuration: examinateur(), tarification: memoire });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Accepter la ligne 2" }));

    // Assert
    expect(await screen.findByText("Cette ligne n'est plus en quarantaine : elle a déjà été examinée.")).toBeInTheDocument();
  });

  it("rejette une ligne avec un motif, dans une modale", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { configuration: examinateur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Rejeter la ligne 2" }));
    const modale = screen.getByRole("dialog", { name: "Rejeter la ligne 2 (DN-44120)" });
    expect(await violations(modale)).toEqual([]);
    await utilisateur.type(within(modale).getByLabelText("Motif (obligatoire)"), "Prix non négocié");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Rejeter la ligne" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).not.toBeInTheDocument(); });
    expect(await screen.findByText("Motif : Prix non négocié")).toBeInTheDocument();
    expect(rangee(2)).toHaveTextContent("Rejetée");
  });

  it("refuse un motif trop court en nommant le champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { configuration: examinateur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Rejeter la ligne 2" }));
    const modale = screen.getByRole("dialog");
    await utilisateur.type(within(modale).getByLabelText("Motif (obligatoire)"), "no");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Rejeter la ligne" }));

    // Assert
    expect(await within(modale).findByText("Saisissez un motif de 3 à 200 caractères.")).toBeInTheDocument();
    expect(within(modale).getByLabelText("Motif (obligatoire)")).toHaveAttribute("aria-invalid", "true");
    expect(await violations(modale)).toEqual([]);
  });

  it("ferme la modale de rejet sans rien rejeter", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { configuration: examinateur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Rejeter la ligne 2" }));

    // Act
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(rangee(2)).toHaveTextContent("En quarantaine");
  });
});
