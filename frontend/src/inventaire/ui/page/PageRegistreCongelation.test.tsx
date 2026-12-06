import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { contenuInventaire, permissionsInventaire } from "../../../test/donneesInventaire";
import { BOEUF_CONGELE, LOT_CONGELE, LOT_PROCHE, PATE_CONGELE, PRODUCTION_DU_CAMP, REFERENCES_CONGELATION, SAUCE_SORTIE } from "../../../test/donneesLots";
import { InventaireMemoire } from "../../../test/InventaireMemoire";
import { ProductionMemoire } from "../../../test/ProductionMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/site/registres?registre=congelation&siteId=s-camp&jour=2026-12-03&repas=";

type Utilisateur = ReturnType<typeof userEvent.setup>;

function memoire(): InventaireMemoire {
  return new InventaireMemoire(contenuInventaire({ referencesCongelation: REFERENCES_CONGELATION, lots: [LOT_PROCHE, LOT_CONGELE],
    congelations: [BOEUF_CONGELE, PATE_CONGELE, SAUCE_SORTIE] }));
}

function rendre(inventaire: InventaireMemoire, ...permissions: readonly string[]) {
  return rendreRoute(CHEMIN, { inventaire, production: new ProductionMemoire(PRODUCTION_DU_CAMP),
    configuration: permissionsInventaire("production.lire", ...permissions) });
}

/** Doublure dont le registre ne se lit pas (service indisponible). */
class RegistreEnPanne extends InventaireMemoire {
  override lireReferencesCongelation(): Promise<never> {
    return Promise.reject(new ErreurApi(503, "commun.service-indisponible"));
  }
}

async function formulaire(): Promise<HTMLElement> {
  return screen.findByRole("form", { name: "Nouvelle congélation" });
}

async function ranger(utilisateur: Utilisateur, zone: HTMLElement): Promise<void> {
  await utilisateur.clear(within(zone).getByLabelText("Congelé le"));
  await utilisateur.type(within(zone).getByLabelText("Congelé le"), "2026-12-03");
  await utilisateur.selectOptions(within(zone).getByLabelText("Durée de conservation"), "3 mois");
  await utilisateur.selectOptions(within(zone).getByLabelText("Emplacement"), "C-1 — Congélateur C-1");
}

describe("Registres du site — congélation (VF-12, EF-44)", () => {
  it("ouvre l'onglet Congélation et montre ce qui reste au congélateur, du plus urgent", async () => {
    // Act
    const { container } = rendre(memoire(), "inventaire.lire");

    // Assert
    expect(await screen.findByRole("tab", { name: "Congélation" })).toHaveAttribute("aria-selected", "true");
    const tableau = await screen.findByRole("table", { name: "Registre de congélation, de la date limite la plus proche" });
    const lignes = within(tableau).getAllByRole("row");
    expect(lignes[1]).toHaveTextContent("Bœuf haché (lot sans numéro)20 kgCongélateur C-13 décembre 20266 décembre 2026 Utiliser en priorité");
    expect(lignes[1]).toHaveTextContent("Personne inconnueSortie par les mouvements de l'inventaire");
    expect(lignes[2]).toHaveTextContent("Pâté chinois (surplus)5 portionsCongélateur C-1, tablette 3");
    expect(lignes).toHaveLength(3);
    expect(screen.queryByRole("form", { name: "Nouvelle congélation" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /Sortir des portions/ })).not.toBeInTheDocument();
    expect(screen.queryByText("Le registre de congélation n'est pas encore offert.")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("montre tout le registre, produits sortis compris", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const inventaire = memoire();
    rendre(inventaire, "inventaire.lire");
    await screen.findByRole("table", { name: "Registre de congélation, de la date limite la plus proche" });

    // Act
    await utilisateur.click(screen.getByRole("checkbox", { name: "Tout le registre, produits sortis compris" }));

    // Assert
    expect(await screen.findByText(/Sauce à spaghetti/)).toBeInTheDocument();
    expect(screen.getByText("Date limite dépassée")).toBeInTheDocument();
    expect(inventaire.filtresCongelations.at(-1)).toBe(true);
  });

  it("congèle un surplus et calcule la date limite sans la faire saisir", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const inventaire = memoire();
    const { container } = rendre(inventaire, "inventaire.lire", "inventaire.ecrire");
    const zone = await formulaire();
    expect(within(zone).getByRole("radio", { name: "Surplus de production (en portions)" })).toBeChecked();
    expect(within(zone).queryByRole("option", { name: "Longue" })).not.toBeInTheDocument();
    expect(within(zone).queryByRole("option", { name: "14 jours" })).not.toBeInTheDocument();
    await utilisateur.selectOptions(within(zone).getByLabelText("Surplus"), "Pâté chinois — 4 portions à congeler (utiliser avant le 5 décembre 2026)");
    await utilisateur.type(within(zone).getByLabelText("Portions"), "4");
    await ranger(utilisateur, zone);
    await utilisateur.type(within(zone).getByLabelText("Précision de l'emplacement (facultatif)"), "tablette 3");
    expect(zone.querySelector("output")).toHaveTextContent("3 mars 2027");
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(zone).getByRole("button", { name: "Enregistrer la congélation" }));

    // Assert
    expect(await within(zone).findByText("Congélation enregistrée.")).toBeInTheDocument();
    expect(inventaire.congelationsInscrites).toEqual([{ produit: "surplus", surplusId: "s-pate", denreeId: "", lotId: "", quantite: "4",
      uniteId: "", congeleLe: "2026-12-03", dureeId: "d-3m", lieuId: "c-1", precision: "tablette 3" }]);
  });

  it("congèle une denrée d'un lot frais du site, dans l'unité principale proposée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const inventaire = memoire();
    rendre(inventaire, "inventaire.lire", "inventaire.ecrire");
    const zone = await formulaire();
    await utilisateur.click(within(zone).getByRole("radio", { name: "Denrée de l'inventaire" }));
    await utilisateur.selectOptions(await within(zone).findByLabelText("Denrée"), "Farine tout usage");
    const lot = within(zone).getByLabelText("Lot");
    expect(within(lot).getAllByRole("option").map((option) => option.textContent)).toEqual(["Stock hors lot",
      "Lot L-4471, périme le 5 décembre 2026"]);
    await utilisateur.selectOptions(lot, "Lot L-4471, périme le 5 décembre 2026");
    await utilisateur.type(within(zone).getByLabelText("Quantité"), "2");
    await ranger(utilisateur, zone);

    // Act
    await utilisateur.click(within(zone).getByRole("button", { name: "Enregistrer la congélation" }));

    // Assert
    await waitFor(() => expect(inventaire.congelationsInscrites).toHaveLength(1));
    expect(inventaire.congelationsInscrites[0]).toMatchObject({ produit: "denree", denreeId: "d-farine", lotId: "l-1", quantite: "2",
      uniteId: "u-kg" });
  });

  it("montre sous leurs champs les refus d'une saisie incomplète, sans date limite calculée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(new InventaireMemoire(contenuInventaire({ referencesCongelation: { ...REFERENCES_CONGELATION, surplus: [] } })),
      "inventaire.lire", "inventaire.ecrire");
    const zone = await formulaire();
    expect(within(zone).getByRole("radio", { name: "Denrée de l'inventaire" })).toBeChecked();
    expect(zone.querySelector("output")).toHaveTextContent("choisir le jour et la durée");

    // Act
    await utilisateur.click(within(zone).getByRole("button", { name: "Enregistrer la congélation" }));

    // Assert
    expect(await within(zone).findByText("Choisissez un surplus ou une denrée à congeler.")).toBeInTheDocument();
    expect(within(zone).getByText("Choisissez une durée de conservation en vigueur.")).toBeInTheDocument();
    expect(within(zone).getByText("Choisissez un lieu de stockage du site.")).toBeInTheDocument();
    expect(within(zone).getByRole("group", { name: "Produit" })).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
  });

  it("propose « aucun surplus » quand il n'y en a pas à congeler", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new InventaireMemoire(contenuInventaire({ referencesCongelation: { ...REFERENCES_CONGELATION, surplus: [] } })),
      "inventaire.lire", "inventaire.ecrire");
    const zone = await formulaire();

    // Act
    await utilisateur.click(within(zone).getByRole("radio", { name: "Surplus de production (en portions)" }));

    // Assert
    expect(await within(zone).findByRole("option", { name: "Aucun surplus à congeler aujourd'hui" })).toBeInTheDocument();
  });

  it("sort des portions d'un surplus congelé, refuse au-delà du reste et rend le focus", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const inventaire = memoire();
    const { container } = rendre(inventaire, "inventaire.lire", "inventaire.ecrire");
    const commande = await screen.findByRole("button", { name: "Sortir des portions : Pâté chinois" });
    await utilisateur.click(commande);
    const modale = await screen.findByRole("dialog", { name: "Sortir du congélateur : Pâté chinois" });
    const portions = within(modale).getByLabelText("Portions sorties");
    expect(portions).toHaveValue("5");
    await utilisateur.clear(portions);
    await utilisateur.type(portions, "6");
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le retrait" }));
    expect(await within(modale).findByText("Cette quantité dépasse ce qui reste : réduisez-la.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.clear(portions);
    await utilisateur.type(portions, "2");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le retrait" }));

    // Assert
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(inventaire.retraits.at(-1)).toEqual({ congelationId: "g-1", quantite: "2" });
    await waitFor(() => expect(commande).toHaveFocus());
  });

  it("montre en alerte un refus hors du champ de la quantité", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const inventaire = new InventaireMemoire(contenuInventaire({ referencesCongelation: REFERENCES_CONGELATION,
      congelations: [{ ...PATE_CONGELE, id: "g-inconnue" }] }));
    rendre(inventaire, "inventaire.lire", "inventaire.ecrire");
    await utilisateur.click(await screen.findByRole("button", { name: "Sortir des portions : Pâté chinois" }));
    const modale = await screen.findByRole("dialog");
    inventaire.retirerCongelation = () => Promise.reject(new ErreurApi(404, "inventaire.congelation.introuvable"));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le retrait" }));

    // Assert
    expect(await within(modale).findByRole("alert")).toHaveTextContent("Cette congélation est introuvable.");
  });

  it("signale un registre illisible", async () => {
    // Act
    rendre(new RegistreEnPanne(contenuInventaire()), "inventaire.lire");

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });

  it("laisse l'onglet indisponible sans la permission de lire l'inventaire", async () => {
    // Act
    rendre(memoire());

    // Assert
    expect(await screen.findByRole("tab", { name: "Congélation" })).toHaveAttribute("aria-disabled", "true");
    expect(screen.getByText("Le registre de congélation n'est pas encore offert.")).toBeInTheDocument();
  });
});
