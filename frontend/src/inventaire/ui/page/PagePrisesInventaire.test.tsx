import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { contenuInventaire, permissionsInventaire, SYNTHESE } from "../../../test/donneesInventaire";
import { InventaireMemoire } from "../../../test/InventaireMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/site/prises-inventaire";
const EN_COURS = { id: "p-2", periodiciteId: "p-hebdo", commenceeLe: "2026-12-04T12:40:00Z", commenceePar: "Marc Tremblay" };

/** Doublure où une autre personne a commencé une prise entre la lecture et l'envoi. */
class PriseDejaCommencee extends InventaireMemoire {
  override commencerPrise(): Promise<string> {
    return Promise.reject(new ErreurApi(409, "inventaire.prise.deja-en-cours"));
  }
}

describe("PagePrisesInventaire", () => {
  it("invite à choisir un site", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { inventaire: new InventaireMemoire(contenuInventaire()) });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Prises d'inventaire" })).toBeInTheDocument();
    expect(screen.getByText("Choisissez un site pour commencer ou reprendre une prise d'inventaire.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("montre l'historique des prises du site, sans commencer sans la permission d'écrire (EF-32)", async () => {
    // Act
    const { container } = rendreRoute(`${CHEMIN}?site=s-camp`, { inventaire: new InventaireMemoire(contenuInventaire()) });

    // Assert
    const tableau = await screen.findByRole("table", { name: "Prises d'inventaire du site, de la plus récente à la plus ancienne" });
    const [, enCours = tableau, terminee = tableau] = within(tableau).getAllByRole("row");
    expect(enCours).toHaveTextContent("En cours");
    expect(enCours).toHaveTextContent("Personne inconnue");
    expect(enCours).toHaveTextContent("0 sur 2");
    expect(terminee).toHaveTextContent("Terminée");
    expect(terminee).toHaveTextContent("Marc Tremblay");
    expect(within(enCours).getByRole("link", { name: /Prise hebdomadaire du/ })).toHaveAttribute("href", "/site/prises-inventaire/p-2?site=s-camp");
    expect(screen.queryByRole("heading", { name: "Commencer une prise" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("commence une prise à la périodicité choisie et ouvre son comptage", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(`${CHEMIN}?site=s-camp`, { inventaire: new InventaireMemoire(contenuInventaire()),
      configuration: permissionsInventaire("inventaire.ecrire") });
    await utilisateur.click(await screen.findByRole("button", { name: "Commencer la prise" }));
    expect(await screen.findByText("Choisissez une périodicité en vigueur.")).toBeInTheDocument();
    expect(screen.getByLabelText("Périodicité")).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
    await utilisateur.selectOptions(screen.getByLabelText("Périodicité"), "hebdomadaire");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Commencer la prise" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Prise d'inventaire — hebdomadaire" })).toBeInTheDocument();
  });

  it("annonce qu'une prise est déjà en cours à ce site", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(`${CHEMIN}?site=s-camp`, { inventaire: new PriseDejaCommencee(contenuInventaire()), configuration: permissionsInventaire("inventaire.ecrire") });
    await utilisateur.selectOptions(await screen.findByLabelText("Périodicité"), "hebdomadaire");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Commencer la prise" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Une prise est déjà en cours à ce site");
  });

  it("propose de reprendre la prise en cours plutôt que d'en commencer une autre", async () => {
    // Arrange
    const contenu = contenuInventaire({ synthese: { ...SYNTHESE, priseEnCours: EN_COURS }, prises: [] });

    // Act
    const { container } = rendreRoute(`${CHEMIN}?site=s-camp`, { inventaire: new InventaireMemoire(contenu),
      configuration: permissionsInventaire("inventaire.ecrire") });

    // Assert
    expect(await screen.findByText(/Prise hebdomadaire commencée par Marc Tremblay le/)).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Reprendre la prise" })).toHaveAttribute("href", "/site/prises-inventaire/p-2?site=s-camp");
    expect(screen.queryByRole("button", { name: "Commencer la prise" })).not.toBeInTheDocument();
    expect(await screen.findByText("Aucune prise d'inventaire pour ce site.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("nomme une personne inconnue quand l'auteur de la prise en cours n'est plus connu", async () => {
    // Arrange
    const contenu = contenuInventaire({ synthese: { ...SYNTHESE, priseEnCours: { ...EN_COURS, commenceePar: null } } });

    // Act
    rendreRoute(`${CHEMIN}?site=s-camp`, { inventaire: new InventaireMemoire(contenu) });

    // Assert
    expect(await screen.findByText(/commencée par Personne inconnue/)).toBeInTheDocument();
  });

  it("annonce un site hors de la portée et une lecture impossible", async () => {
    // Arrange
    const panne = new InventaireMemoire({ ...contenuInventaire(), panne: new ErreurApi(503, "commun.service-indisponible") });

    // Act
    const { container } = rendreRoute(`${CHEMIN}?site=s-camp`, { inventaire: panne });

    // Assert
    expect((await screen.findAllByRole("alert")).length).toBeGreaterThanOrEqual(2);
    expect(await violations(container)).toEqual([]);
  });

  it("revient à l'invitation quand on retire le site choisi", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(`${CHEMIN}?site=s-autre`, { inventaire: new InventaireMemoire(contenuInventaire()) });
    expect(await screen.findByText("Ce site est introuvable ou hors de votre portée.")).toBeInTheDocument();

    // Act
    await utilisateur.selectOptions(screen.getByLabelText("Site"), "Choisissez un site");

    // Assert
    expect(await screen.findByText("Choisissez un site pour commencer ou reprendre une prise d'inventaire.")).toBeInTheDocument();
  });

  it("s'affiche en anglais", async () => {
    // Act
    rendreRoute(`${CHEMIN}?site=s-camp`, { inventaire: new InventaireMemoire(contenuInventaire()), langue: "en-CA" });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Inventory counts" })).toBeInTheDocument();
    expect(await screen.findByText("In progress")).toBeInTheDocument();
  });
});
