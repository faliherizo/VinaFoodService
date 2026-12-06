import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { contenuInventaire, LIGNES, permissionsInventaire, PRISE_EN_COURS } from "../../../test/donneesInventaire";
import { InventaireMemoire } from "../../../test/InventaireMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/site/prises-inventaire/p-2?site=s-camp";
const ECRITURE = { configuration: permissionsInventaire("inventaire.ecrire") };

function carte(nom: string): HTMLElement {
  return screen.getByRole("listitem", { name: nom });
}

/** Doublure dont l'envoi d'un compte est refusé hors des champs (prise terminée sur un autre appareil). */
class PriseTermineeAilleurs extends InventaireMemoire {
  override compter(): Promise<never> {
    return Promise.reject(new ErreurApi(409, "inventaire.prise.terminee"));
  }
}

describe("PagePriseInventaire", () => {
  it("présente chaque article à compter, en comptage à l'aveugle (EF-32)", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { inventaire: new InventaireMemoire(contenuInventaire()), ...ECRITURE });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Prise d'inventaire — hebdomadaire" })).toBeInTheDocument();
    expect(screen.getByText("1 articles comptés sur 2.")).toBeInTheDocument();
    expect(screen.getByText(/Comptage à l'aveugle : le théorique n'apparaît qu'en cas d'écart de plus de 10 %/)).toBeInTheDocument();
    expect(await screen.findByRole("list", { name: "Articles à compter" })).toBeInTheDocument();
    expect(carte("Fromage cheddar")).toHaveTextContent("Pas encore compté.");
    expect(carte("Beurre non salé")).toHaveTextContent("Compté : 4 kg.");
    expect(within(carte("Beurre non salé")).getByLabelText("Quantité comptée")).toHaveValue("4");
    expect(screen.getByRole("link", { name: "Suspendre la prise" })).toHaveAttribute("href", "/site/prises-inventaire?site=s-camp");
    expect(await violations(container)).toEqual([]);
  });

  it("compte avec les boutons « + » et « − » dans l'unité de compte choisie", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const inventaire = new InventaireMemoire(contenuInventaire());
    rendreRoute(CHEMIN, { inventaire, ...ECRITURE });
    await screen.findByRole("list", { name: "Articles à compter" });
    const cheddar = carte("Fromage cheddar");
    await utilisateur.selectOptions(within(cheddar).getByLabelText("Unité de compte"), "sac de 10 kg");
    await utilisateur.click(within(cheddar).getByRole("button", { name: "Ajouter une unité — Fromage cheddar" }));
    await utilisateur.click(within(cheddar).getByRole("button", { name: "Ajouter une unité — Fromage cheddar" }));
    await utilisateur.click(within(cheddar).getByRole("button", { name: "Retirer une unité — Fromage cheddar" }));

    // Act
    await utilisateur.click(within(cheddar).getByRole("button", { name: "Enregistrer le compte de Fromage cheddar" }));

    // Assert
    expect(await within(cheddar).findByText("Compté : 1 kg.")).toBeInTheDocument();
    expect(inventaire.comptages.at(-1)).toEqual({ denreeId: "d-cheddar", saisie: { quantite: "1", uniteId: "u-sac", confirme: false } });
    expect(await screen.findByText("2 articles comptés sur 2.")).toBeInTheDocument();
  });

  it("signale un écart hors seuil, relié au champ, puis l'accepte une fois confirmé (EF-63)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const inventaire = new InventaireMemoire(contenuInventaire());
    inventaire.theoriques.set("d-cheddar", 10);
    const { container } = rendreRoute(CHEMIN, { inventaire, ...ECRITURE });
    await screen.findByRole("list", { name: "Articles à compter" });
    const cheddar = carte("Fromage cheddar");
    await utilisateur.type(within(cheddar).getByLabelText("Quantité comptée"), "6");
    await utilisateur.click(within(cheddar).getByRole("button", { name: "Enregistrer le compte de Fromage cheddar" }));
    const message = await within(cheddar).findByRole("alert");
    expect(message).toHaveTextContent("Attention : écart de -40,0 % au théorique (10 kg) : recompter ou confirmer.");
    const champ = within(cheddar).getByLabelText("Quantité comptée");
    expect(champ).toHaveAttribute("aria-invalid", "true");
    expect(champ.getAttribute("aria-describedby")).toBe(message.id);
    expect(await screen.findByText(/1 écart reste à confirmer/)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(cheddar).getByRole("button", { name: "Confirmer le compte de Fromage cheddar" }));

    // Assert
    expect(await within(cheddar).findByText("Compté : 6 kg.")).toBeInTheDocument();
    expect(within(cheddar).queryByRole("alert")).not.toBeInTheDocument();
    expect(inventaire.comptages.at(-1)?.saisie).toEqual({ quantite: "6", uniteId: "u-kg", confirme: true });
  });

  it("annonce l'écart d'un théorique nul sans pourcentage", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const inventaire = new InventaireMemoire(contenuInventaire());
    inventaire.theoriques.set("d-cheddar", 0);
    rendreRoute(CHEMIN, { inventaire, ...ECRITURE });
    await screen.findByRole("list", { name: "Articles à compter" });
    const cheddar = carte("Fromage cheddar");
    await utilisateur.type(within(cheddar).getByLabelText("Quantité comptée"), "2");

    // Act
    await utilisateur.click(within(cheddar).getByRole("button", { name: "Enregistrer le compte de Fromage cheddar" }));

    // Assert
    expect(await within(cheddar).findByRole("alert")).toHaveTextContent("Attention : le théorique est de 0 kg : recompter ou confirmer.");
  });

  it("affiche le théorique quand le comptage n'est pas à l'aveugle", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const inventaire = new InventaireMemoire(contenuInventaire({ prise: { ...PRISE_EN_COURS, comptageAveugle: false } }));
    rendreRoute(CHEMIN, { inventaire, ...ECRITURE });
    expect(await screen.findByText(/Le théorique est affiché ; un écart de plus de 10 %/)).toBeInTheDocument();
    const cheddar = await screen.findByRole("listitem", { name: "Fromage cheddar" });
    await utilisateur.type(within(cheddar).getByLabelText("Quantité comptée"), "3");

    // Act
    await utilisateur.click(within(cheddar).getByRole("button", { name: "Enregistrer le compte de Fromage cheddar" }));

    // Assert
    expect(await within(cheddar).findByText("Théorique : 3 kg")).toBeInTheDocument();
  });

  it("refuse un compte invalide sur son champ et un refus hors champ par une alerte", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { inventaire: new InventaireMemoire(contenuInventaire()), ...ECRITURE });
    await screen.findByRole("list", { name: "Articles à compter" });
    const cheddar = carte("Fromage cheddar");

    // Act
    await utilisateur.click(within(cheddar).getByRole("button", { name: "Enregistrer le compte de Fromage cheddar" }));

    // Assert
    expect(await within(cheddar).findByText(/un compte jamais négatif/)).toBeInTheDocument();
    expect(within(cheddar).getByLabelText("Quantité comptée")).toHaveAttribute("aria-invalid", "true");
    expect(within(cheddar).queryByRole("alert")).not.toBeInTheDocument();
  });

  it("annonce qu'un compte ne s'enregistre plus dans une prise terminée ailleurs", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { inventaire: new PriseTermineeAilleurs(contenuInventaire()), ...ECRITURE });
    await screen.findByRole("list", { name: "Articles à compter" });
    const beurre = carte("Beurre non salé");

    // Act
    await utilisateur.click(within(beurre).getByRole("button", { name: "Enregistrer le compte de Beurre non salé" }));

    // Assert
    expect(await within(beurre).findByRole("alert")).toHaveTextContent("Cette prise est terminée : elle ne se modifie plus.");
  });

  it("refuse de terminer sans aucun compte, puis tant qu'un écart reste à confirmer", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const lignes = LIGNES.map((ligne) => ({ ...ligne, quantite: null }));
    const inventaire = new InventaireMemoire(contenuInventaire({ lignes, prise: { ...PRISE_EN_COURS, comptees: 0 } }));
    inventaire.theoriques.set("d-cheddar", 10);
    const { container } = rendreRoute(CHEMIN, { inventaire, ...ECRITURE });
    await utilisateur.click(await screen.findByRole("button", { name: "Terminer la prise" }));
    expect(await screen.findByRole("alert")).toHaveTextContent("Comptez au moins un article avant de terminer la prise.");
    expect(await violations(container)).toEqual([]);
    const cheddar = carte("Fromage cheddar");
    await utilisateur.type(within(cheddar).getByLabelText("Quantité comptée"), "1");
    await utilisateur.click(within(cheddar).getByRole("button", { name: "Enregistrer le compte de Fromage cheddar" }));
    await screen.findByText(/1 écart reste à confirmer/);

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Terminer la prise" }));

    // Assert
    expect(await screen.findByText(/Des écarts restent à confirmer/)).toBeInTheDocument();
  });

  it("termine la prise : les cartes se lisent seulement et le théorique apparaît", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const inventaire = new InventaireMemoire(contenuInventaire());
    rendreRoute(CHEMIN, { inventaire, ...ECRITURE });
    const cheddar = await screen.findByRole("listitem", { name: "Fromage cheddar" });
    await utilisateur.type(within(cheddar).getByLabelText("Quantité comptée"), "2");
    await utilisateur.click(within(cheddar).getByRole("button", { name: "Enregistrer le compte de Fromage cheddar" }));
    await within(cheddar).findByText("Compté : 2 kg.");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Terminer la prise" }));

    // Assert
    expect(await screen.findByText(/Prise terminée le .* : ses écarts sont devenus des ajustements./)).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Terminer la prise" })).not.toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Retour aux prises" })).toBeInTheDocument();
    expect(screen.queryByLabelText("Quantité comptée")).not.toBeInTheDocument();
  });

  it("se lit seulement sans la permission d'écrire, et montre un théorique révélé", async () => {
    // Arrange
    const lignes = LIGNES.slice(1).map((ligne) => ({ ...ligne, theorique: 5, ecart: -1, ecartPourcentage: -20 }));

    // Act
    const { container } = rendreRoute(CHEMIN, { inventaire: new InventaireMemoire(contenuInventaire({ lignes })) });

    // Assert
    const beurre = await screen.findByRole("listitem", { name: "Beurre non salé" });
    expect(beurre).toHaveTextContent("Compté : 4 kg.Théorique : 5 kg");
    expect(screen.queryByRole("button", { name: "Terminer la prise" })).not.toBeInTheDocument();
    expect(screen.queryByLabelText("Quantité comptée")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("dit qu'aucun article n'est à compter", async () => {
    // Act
    rendreRoute(CHEMIN, { inventaire: new InventaireMemoire(contenuInventaire({ lignes: [] })), ...ECRITURE });

    // Assert
    expect(await screen.findByText("Aucun article à compter dans cette prise.")).toBeInTheDocument();
  });

  it("annonce une prise introuvable", async () => {
    // Act
    const { container } = rendreRoute("/site/prises-inventaire/p-inconnue", { inventaire: new InventaireMemoire(contenuInventaire()) });

    // Assert
    expect(await screen.findByText("Cette prise d'inventaire est introuvable ou hors de votre portée.")).toBeInTheDocument();
    expect(screen.getByRole("heading", { level: 1, name: "Prise d'inventaire" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("s'affiche en anglais", async () => {
    // Act
    rendreRoute(CHEMIN, { inventaire: new InventaireMemoire(contenuInventaire()), langue: "en-CA", ...ECRITURE });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Inventory count — Weekly" })).toBeInTheDocument();
    expect(await screen.findByRole("button", { name: "Save the count of Fromage cheddar" })).toBeInTheDocument();
  });
});
