import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { contenuInventaire, permissionsInventaire } from "../../../test/donneesInventaire";
import { LOT_CONGELE, LOT_LOIN, LOT_PERIME, LOT_PROCHE, REFERENCES_CONGELATION } from "../../../test/donneesLots";
import { InventaireMemoire } from "../../../test/InventaireMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/site/inventaire?site=s-camp";

type Utilisateur = ReturnType<typeof userEvent.setup>;

function rendre(inventaire: InventaireMemoire, ...permissions: readonly string[]) {
  return rendreRoute(CHEMIN, { inventaire, configuration: permissionsInventaire("inventaire.lire", ...permissions) });
}

function memoire(): InventaireMemoire {
  return new InventaireMemoire(contenuInventaire({ lots: [LOT_PROCHE, LOT_LOIN, LOT_PERIME, LOT_CONGELE],
    referencesCongelation: REFERENCES_CONGELATION, parametres: { seuilEcart: 10, comptageAveugle: true, delaiEcheanceJours: 3, version: 4 } }));
}

async function ouvrirLots(utilisateur: Utilisateur): Promise<HTMLElement> {
  await utilisateur.click(await screen.findByRole("tab", { name: "Lots et péremption" }));
  return screen.findByRole("table", { name: "Lots restants au site, du premier périmé au dernier" });
}

describe("PageInventaire — lots et péremption (VF-12, EF-34)", () => {
  it("montre les lots du premier périmé, leur échéance écrite, leur lieu et leur congélation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(memoire());

    // Act
    const tableau = await ouvrirLots(utilisateur);

    // Assert
    const lignes = within(tableau).getAllByRole("row");
    expect(lignes[1]).toHaveTextContent("Farine tout usageL-44715 décembre 20266 kgCongélateur C-1—Approche de la péremption");
    expect(lignes[2]).toHaveTextContent("sans numéro15 février 202710 kg——");
    expect(lignes[3]).toHaveTextContent("Denrée retirée du catalogue");
    expect(lignes[3]).toHaveTextContent("Péremption dépassée");
    expect(lignes[4]).toHaveTextContent("1 décembre 2026");
    expect(await violations(container)).toEqual([]);
  });

  it("filtre les lots qui approchent de leur péremption, et le dit quand il n'y en a aucun", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const inventaire = new InventaireMemoire(contenuInventaire({ lots: [LOT_LOIN] }));
    rendre(inventaire);
    await ouvrirLots(utilisateur);

    // Act
    await utilisateur.click(screen.getByRole("checkbox", { name: "Seulement les lots qui approchent de leur péremption ou l'ont passée" }));

    // Assert
    expect(await screen.findByText("Aucun lot n'approche de sa péremption.")).toBeInTheDocument();
    expect(inventaire.filtresLots.at(-1)).toBe(true);
  });

  it("retrouve un lot par son numéro de fournisseur, le dit quand aucun ne le porte, puis efface la recherche (VF-55)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const inventaire = memoire();
    const { container } = rendre(inventaire);
    await ouvrirLots(utilisateur);
    const recherche = screen.getByRole("search");
    await utilisateur.type(within(recherche).getByLabelText("Numéro de lot du fournisseur"), " l-44 ");

    // Act
    await utilisateur.click(within(recherche).getByRole("button", { name: "Chercher" }));

    // Assert
    const tableau = () => screen.getByRole("table", { name: "Lots restants au site, du premier périmé au dernier" });
    await waitFor(() => {
      expect(within(tableau()).getAllByRole("row")).toHaveLength(3);
    });
    expect(within(tableau()).getAllByRole("row").slice(1).map((ligne) => ligne.textContent)).toEqual([
      expect.stringContaining("L-4471"), expect.stringContaining("L-4471")]);
    expect(inventaire.numerosLots.at(-1)).toBe("l-44");
    expect(await violations(container)).toEqual([]);
    const champ = within(screen.getByRole("search")).getByLabelText("Numéro de lot du fournisseur");
    await utilisateur.clear(champ);
    await utilisateur.type(champ, "ZZ-9");
    await utilisateur.click(within(screen.getByRole("search")).getByRole("button", { name: "Chercher" }));
    expect(await screen.findByText("Aucun lot en stock ne porte le numéro « ZZ-9 ».")).toBeInTheDocument();
    await utilisateur.click(within(screen.getByRole("search")).getByRole("button", { name: "Effacer la recherche" }));
    expect(await screen.findByRole("table", { name: "Lots restants au site, du premier périmé au dernier" })).toBeInTheDocument();
    expect(inventaire.numerosLots.at(-1)).toBe("");
    expect(within(screen.getByRole("search")).getByLabelText("Numéro de lot du fournisseur")).toHaveValue("");
  });

  it("dit sous le champ qu'un numéro cherché est trop long", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(memoire());
    await ouvrirLots(utilisateur);
    await utilisateur.type(within(screen.getByRole("search")).getByLabelText("Numéro de lot du fournisseur"), "L".repeat(41));

    // Act
    await utilisateur.click(within(screen.getByRole("search")).getByRole("button", { name: "Chercher" }));

    // Assert
    expect(await screen.findAllByText("Le numéro de lot dépasse 40 caractères : raccourcissez-le.")).not.toHaveLength(0);
    expect(within(screen.getByRole("search")).getByLabelText("Numéro de lot du fournisseur")).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
  });

  it("dit qu'aucun lot n'existe encore au site", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new InventaireMemoire(contenuInventaire()));

    // Act
    await utilisateur.click(await screen.findByRole("tab", { name: "Lots et péremption" }));

    // Assert
    expect(await screen.findByText("Aucun lot au site : les livraisons reçues avec une péremption en créent.")).toBeInTheDocument();
  });

  it("inscrit en lot une partie du stock hors lot avec sa péremption, son numéro et son lieu", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const inventaire = memoire();
    const { container } = rendre(inventaire, "inventaire.ecrire");
    await utilisateur.click(await screen.findByRole("button", { name: "Inscrire un lot" }));
    const modale = await screen.findByRole("dialog", { name: "Inscrire un lot" });
    await within(modale).findByRole("option", { name: "C-1 — Congélateur C-1" });
    expect(await violations(container)).toEqual([]);
    await utilisateur.selectOptions(within(modale).getByLabelText("Denrée"), "Beurre non salé");
    await utilisateur.type(within(modale).getByLabelText("Quantité"), "2,5");
    await utilisateur.type(within(modale).getByLabelText("Péremption"), "2026-12-20");
    await utilisateur.type(within(modale).getByLabelText("Lot du fournisseur (facultatif)"), "B-12");
    await utilisateur.selectOptions(within(modale).getByLabelText("Lieu de stockage (facultatif)"), "C-1 — Congélateur C-1");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Inscrire le lot" }));

    // Assert
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(inventaire.lotsInscrits).toEqual([{ denreeId: "d-beurre", quantite: "2,5", uniteId: "u-kg", peremption: "2026-12-20", numero: "B-12",
      lieuId: "c-1" }]);
  });

  it("montre sous leurs champs les refus d'une inscription incomplète", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(memoire(), "inventaire.ecrire");
    await utilisateur.click(await screen.findByRole("button", { name: "Inscrire un lot" }));
    const modale = await screen.findByRole("dialog", { name: "Inscrire un lot" });

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Inscrire le lot" }));

    // Assert
    expect(await within(modale).findByText("Indiquez la date de péremption du lot.")).toBeInTheDocument();
    expect(within(modale).getByLabelText("Quantité")).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
  });

  it("ne propose pas d'inscrire un lot sans la permission d'écrire", async () => {
    // Act
    rendre(memoire());

    // Assert
    expect(await screen.findByRole("tab", { name: "Lots et péremption" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Inscrire un lot" })).not.toBeInTheDocument();
  });

  it("règle le délai d'échéance du tenant dans les paramètres et en montre le refus", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const inventaire = memoire();
    rendre(inventaire, "inventaire.configurer");
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres de l'inventaire" }));
    const modale = await screen.findByRole("dialog", { name: "Paramètres de l'inventaire" });
    const delai = await within(modale).findByLabelText("Délai d'échéance (jours)");
    await utilisateur.clear(delai);
    await utilisateur.type(delai, "91");
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les paramètres" }));
    expect(await within(modale).findByText("Indiquez un délai entier de 1 à 90 jours.")).toBeInTheDocument();
    await utilisateur.clear(delai);
    await utilisateur.type(delai, "7");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(inventaire.parametresEnregistres.at(-1)).toEqual({ saisie: { seuilEcart: "10", comptageAveugle: true, delaiEcheanceJours: "7" },
      version: 4 });
  });

  it("n'envoie pas le délai quand il ne change pas", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const inventaire = memoire();
    rendre(inventaire, "inventaire.configurer");
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres de l'inventaire" }));
    const modale = await screen.findByRole("dialog", { name: "Paramètres de l'inventaire" });
    expect(await within(modale).findByLabelText("Délai d'échéance (jours)")).toHaveValue("3");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    await waitFor(() => expect(inventaire.parametresEnregistres).toHaveLength(1));
    expect(inventaire.parametresEnregistres[0]?.saisie).toEqual({ seuilEcart: "10", comptageAveugle: true });
  });
});
