import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { rendreRoute } from "../../../test/rendu";
import { CONTRAT, TarificationMemoire } from "../../../test/TarificationMemoire";

const CHEMIN = `/approvisionnement/prix/contrats/${CONTRAT.id}`;

function permissions(...ajoutees: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "tarification.lire", ...ajoutees];
  return configuration;
}

function acheteur(): ConfigurationMemoire {
  return permissions("tarification.ecrire");
}

type Utilisateur = ReturnType<typeof userEvent.setup>;

async function saisirPrixConvenu(utilisateur: Utilisateur, code: string, prix: string, tolerance: string): Promise<HTMLElement> {
  await utilisateur.click(await screen.findByRole("button", { name: "Nouveau prix convenu" }));
  const modale = screen.getByRole("dialog", { name: "Nouveau prix convenu au contrat CA-2026-014" });
  if (code !== "") await utilisateur.type(within(modale).getByLabelText(/^Code produit du fournisseur/), code);
  await utilisateur.type(within(modale).getByLabelText("Prix convenu (obligatoire)"), prix);
  await utilisateur.type(within(modale).getByLabelText("Tolérance en % (obligatoire)"), tolerance);
  return modale;
}

describe("PageContrat", () => {
  it("présente le contrat, ses sites desservis et ses prix convenus", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { configuration: acheteur() });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Contrat CA-2026-014" })).toBeInTheDocument();
    expect(screen.getByText("Distribution Nord")).toBeInTheDocument();
    expect(screen.getByText("Du 2026-01-01 au 2027-12-31")).toBeInTheDocument();
    expect(screen.getByText("En vigueur")).toBeInTheDocument();
    expect(within(screen.getByRole("region", { name: "Sites desservis" })).getByRole("listitem")).toHaveTextContent("Camp de démonstration");
    expect(within(screen.getByRole("table")).getAllByRole("row")[1])
      .toHaveTextContent(/DN-44120Poitrine de poulet désosséeCaisse de 4 × 4,5 kg88,00 \$2\s%/);
    expect(await violations(container)).toEqual([]);
  });

  it("au chef de site, ne propose pas l'ajout d'un prix convenu même avec l'écriture (VF-03b)", async () => {
    // Arrange
    const memoire = new TarificationMemoire();
    memoire.references = { ...memoire.references, perimetre: "SITES" };

    // Act
    rendreRoute(CHEMIN, { configuration: acheteur(), tarification: memoire });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Contrat CA-2026-014" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Nouveau prix convenu" })).not.toBeInTheDocument();
  });

  it("sans écriture, ne propose pas l'ajout d'un prix convenu", async () => {
    // Act
    rendreRoute(CHEMIN, { configuration: permissions() });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Contrat CA-2026-014" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Nouveau prix convenu" })).not.toBeInTheDocument();
  });

  it("annonce un contrat sans prix convenu", async () => {
    // Act
    rendreRoute(CHEMIN, { configuration: acheteur(),
      tarification: new TarificationMemoire({ contrats: [{ ...CONTRAT, prixConvenus: [], nombrePrixConvenus: 0 }] }) });

    // Assert
    expect(await screen.findByText("Aucun prix convenu.")).toBeInTheDocument();
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
  });

  it("ajoute un prix convenu avec la version lue du contrat", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { configuration: acheteur() });
    const modale = await saisirPrixConvenu(utilisateur, "DN-20410", "21,40", "1");
    expect(await violations(modale)).toEqual([]);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Ajouter le prix convenu" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).not.toBeInTheDocument(); });
    await waitFor(() => { expect(within(screen.getByRole("table")).getAllByRole("row")).toHaveLength(3); });
    expect(within(screen.getByRole("table")).getAllByRole("row")[2]).toHaveTextContent(/^DN-20410/);
  });

  it("refuse un article inconnu en nommant le champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { configuration: acheteur() });
    const modale = await saisirPrixConvenu(utilisateur, "", "21,40", "1");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Ajouter le prix convenu" }));

    // Assert
    expect(await within(modale).findByText("Aucun article actif du fournisseur du contrat ne porte ce code produit.")).toBeInTheDocument();
    expect(await violations(modale)).toEqual([]);
  });

  it("annonce une modification concurrente du contrat, la saisie conservée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new TarificationMemoire();
    memoire.conflit = true;
    rendreRoute(CHEMIN, { configuration: acheteur(), tarification: memoire });
    const modale = await saisirPrixConvenu(utilisateur, "DN-20410", "21,40", "1");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Ajouter le prix convenu" }));

    // Assert
    expect(await within(modale).findByText(/Julie Gagnon a enregistré une autre version/)).toBeInTheDocument();
    expect(within(modale).getByLabelText("Prix convenu (obligatoire)")).toHaveValue("21,40");
  });

  it("ferme la modale sans rien ajouter", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { configuration: acheteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Nouveau prix convenu" }));

    // Act
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("annonce un contrat introuvable", async () => {
    // Act
    const { container } = rendreRoute("/approvisionnement/prix/contrats/inconnu", { configuration: acheteur() });

    // Assert
    expect(await screen.findByText("Ce contrat est introuvable.")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Retour aux prix et contrats" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });
});
