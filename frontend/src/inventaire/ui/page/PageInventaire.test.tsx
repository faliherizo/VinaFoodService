import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { contenuInventaire, FARINE, permissionsInventaire, SYNTHESE } from "../../../test/donneesInventaire";
import { InventaireMemoire } from "../../../test/InventaireMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/site/inventaire";
const CAMP = "CAMP-NORD — Camp Nord";

type Utilisateur = ReturnType<typeof userEvent.setup>;

async function choisirSite(utilisateur: Utilisateur): Promise<void> {
  const site = screen.getByLabelText("Site");
  await within(site).findByRole("option", { name: CAMP });
  await utilisateur.selectOptions(site, CAMP);
}

/** Doublure dont les paramètres ont changé depuis leur lecture : tout remplacement est refusé (409). */
class ParametresConcurrents extends InventaireMemoire {
  override remplacerParametres(): Promise<void> {
    return Promise.reject(new ErreurApi(409, "commun.conflit.modification-concurrente", [], { auteur: "Julie Gagnon", modifieLe: "2026-12-04T15:00:00Z" }));
  }
}

/** Doublure dont les écritures sont refusées hors des champs (portée). */
class EcrituresRefusees extends InventaireMemoire {
  override ajuster(): Promise<string> {
    return Promise.reject(new ErreurApi(404, "inventaire.site.introuvable"));
  }

  override remplacerParametres(): Promise<void> {
    return Promise.reject(new ErreurApi(403, "inventaire.parametres.hors-portee"));
  }
}

/** Doublure dont le site se lit mais pas ses denrées, ses mouvements ni son bilan. */
class DetailEnPanne extends InventaireMemoire {
  override listerPositions(): Promise<never> {
    return Promise.reject(new ErreurApi(503, "commun.service-indisponible"));
  }

  override listerMouvements(): Promise<never> {
    return Promise.reject(new ErreurApi(503, "commun.service-indisponible"));
  }
}

/** Doublure qui refuse la denrée ajustée sur son champ (retirée du catalogue entre la lecture et l'envoi). */
class DenreeRetiree extends InventaireMemoire {
  override ajuster(): Promise<string> {
    return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ: "denreeId", code: "inventaire.denree.inconnue" }]));
  }
}

describe("PageInventaire", () => {
  it("invite à choisir un site et donne la valeur de chaque site de la portée (EF-31)", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { inventaire: new InventaireMemoire(contenuInventaire()) });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Inventaire" })).toBeInTheDocument();
    expect(screen.getByText("Choisissez un site pour consulter son inventaire.")).toBeInTheDocument();
    const valeurs = await screen.findByRole("table", { name: "Valeur de l'inventaire de chaque site" });
    expect(valeurs).toHaveTextContent("CAMP-NORD — Camp Nord348 215,50 $");
    expect(screen.queryByRole("button", { name: "Paramètres de l'inventaire" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("montre les indicateurs et le théorique par denrée du site choisi (EF-33)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { inventaire: new InventaireMemoire(contenuInventaire()) });

    // Act
    await choisirSite(utilisateur);

    // Assert
    const tableau = await screen.findByRole("table", { name: "Inventaire théorique par denrée" });
    const indicateurs = screen.getByRole("list", { name: "Indicateurs de l'inventaire du site" });
    expect(indicateurs).toHaveTextContent("-2,36 $");
    expect(indicateurs).toHaveTextContent("Prise du 30 novembre 2026");
    expect(indicateurs).toHaveTextContent("1 en stock négatif, 1 avec un écart de plus de 10 %");
    expect(indicateurs).toHaveTextContent("Aucune prise n'est commencée.");
    const [, farine, saumon, beurre] = within(tableau).getAllByRole("row");
    expect(farine).toHaveTextContent("3 kg");
    expect(farine).toHaveTextContent("5 kg le 30 novembre 2026");
    expect(farine).toHaveTextContent("-2 kg (-40,0 %)");
    expect(farine).toHaveTextContent("Écart à expliquer");
    expect(saumon).toHaveTextContent("Jamais comptée");
    expect(saumon).toHaveTextContent("Stock négatif");
    expect(beurre).toHaveTextContent("Aucune");
    expect(within(tableau).getByRole("link", { name: "Farine tout usage" })).toHaveAttribute("href", "/approvisionnement/catalogue/d-farine");
    expect(screen.getByRole("link", { name: "Prises d'inventaire de ce site" })).toHaveAttribute("href", "/site/prises-inventaire?site=s-camp");
    expect(screen.queryByRole("button", { name: "Ajuster avec un motif" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("dit qu'une prise est en cours et qui l'a commencée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const synthese = { ...SYNTHESE, dernierePrise: null, priseEnCours: { id: "p-2", periodiciteId: "p-hebdo", commenceeLe: "2026-12-04T12:40:00Z",
      commenceePar: null } };
    rendreRoute(CHEMIN, { inventaire: new InventaireMemoire(contenuInventaire({ synthese })) });

    // Act
    await choisirSite(utilisateur);

    // Assert
    const indicateurs = await screen.findByRole("list", { name: "Indicateurs de l'inventaire du site" });
    expect(indicateurs).toHaveTextContent("Aucune prise terminée");
    expect(indicateurs).toHaveTextContent(/Commencée le .* par Personne inconnue/);
  });

  it("montre le journal des mouvements et relit la période choisie", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const inventaire = new InventaireMemoire(contenuInventaire());
    const { container } = rendreRoute(CHEMIN, { inventaire });
    await choisirSite(utilisateur);
    await utilisateur.click(await screen.findByRole("tab", { name: "Mouvements" }));
    await screen.findByRole("table", { name: "Mouvements de l'inventaire, du plus récent au plus ancien" });

    // Act
    await utilisateur.type(screen.getByLabelText("Du"), "2026-11-01");

    // Assert
    const tableau = await screen.findByRole("table", { name: "Mouvements de l'inventaire, du plus récent au plus ancien" });
    const [, ajustement, entree, autre, perte] = within(tableau).getAllByRole("row");
    expect(ajustement).toHaveTextContent("Ajustement");
    expect(ajustement).toHaveTextContent("-1,5 kg");
    expect(ajustement).toHaveTextContent("-1,77 $");
    expect(ajustement).toHaveTextContent("Bris · Sac percé");
    expect(ajustement).toHaveTextContent("Marc Tremblay");
    expect(entree).toHaveTextContent("Entrée (réception)");
    expect(entree).toHaveTextContent("Denrée retirée du catalogue");
    expect(entree).toHaveTextContent("+79,20 $");
    expect(entree).toHaveTextContent("Réception");
    expect(entree).toHaveTextContent("Personne inconnue");
    expect(autre).toHaveTextContent("Autre mouvement");
    expect(autre).toHaveTextContent("Autre origine");
    expect(perte).toHaveTextContent("—");
    expect(inventaire.periodes.at(-1)).toEqual({ du: "2026-11-01", au: "" });
    expect(await violations(container)).toEqual([]);
  });

  it("apparie les quantités entrées et utilisées avec leur valeur (EF-35), et dit quoi corriger d'une période inversée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { inventaire: new InventaireMemoire(contenuInventaire()) });
    await choisirSite(utilisateur);
    await utilisateur.click(await screen.findByRole("tab", { name: "Bilan" }));
    const bilan = await screen.findByRole("table", { name: "Quantités entrées et utilisées, et leur valeur" });
    expect(bilan).toHaveTextContent("10 kg11,80 $5 kg5,90 $-2 kg-2,36 $");
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(screen.getByLabelText("Au"), "2026-10-01");

    // Act
    await utilisateur.type(screen.getByLabelText("Du"), "2026-11-01");

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Corrigez la période");
  });

  it("dit qu'aucune denrée, aucun mouvement ni aucun bilan n'existe au site", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { inventaire: new InventaireMemoire(contenuInventaire({ positions: [], mouvements: [], bilan: [] })) });
    await choisirSite(utilisateur);
    expect(await screen.findByText("Aucune denrée n'a de mouvement à ce site.")).toBeInTheDocument();
    await utilisateur.click(screen.getByRole("tab", { name: "Mouvements" }));
    expect(await screen.findByText("Aucun mouvement pour cette période.")).toBeInTheDocument();

    // Act
    await utilisateur.click(screen.getByRole("tab", { name: "Bilan" }));

    // Assert
    expect(await screen.findByText("Aucun mouvement pour cette période.")).toBeInTheDocument();
  });

  it("ajuste avec un motif : refus écrits sur les champs, puis ajout au journal (CA-5)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const inventaire = new InventaireMemoire(contenuInventaire());
    const { container } = rendreRoute(CHEMIN, { inventaire, configuration: permissionsInventaire("inventaire.lire", "inventaire.ecrire") });
    await choisirSite(utilisateur);
    await utilisateur.click(await screen.findByRole("button", { name: "Ajuster avec un motif" }));
    const modale = screen.getByRole("dialog", { name: "Ajuster l'inventaire" });
    expect(within(modale).getByLabelText("Unité")).toHaveValue("u-kg");
    expect(within(within(modale).getByLabelText("Motif")).queryByRole("option", { name: "Don" })).not.toBeInTheDocument();
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer l'ajustement" }));
    expect(await within(modale).findByText(/Saisissez une quantité/)).toBeInTheDocument();
    expect(within(modale).getByText("Choisissez un motif d'ajustement en vigueur.")).toBeInTheDocument();
    expect(within(modale).getByLabelText("Quantité")).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
    await utilisateur.selectOptions(within(modale).getByLabelText("Denrée"), "Saumon frais");
    await utilisateur.type(within(modale).getByLabelText("Quantité"), "-2,5");
    await utilisateur.selectOptions(within(modale).getByLabelText("Motif"), "Bris");
    await utilisateur.type(within(modale).getByLabelText(/Commentaire/), "Bac échappé");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer l'ajustement" }));

    // Assert
    expect(await screen.findByRole("table", { name: "Inventaire théorique par denrée" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(inventaire.ajustements.at(-1)).toEqual({ denreeId: "d-saumon", quantite: "-2,5", uniteId: "u-kg", motifId: "m-bris",
      commentaire: "Bac échappé" });
  });

  it("annonce que les denrées et les mouvements du site ne peuvent être lus", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(`${CHEMIN}?site=s-camp`, { inventaire: new DetailEnPanne(contenuInventaire()) });
    expect(await screen.findByRole("alert")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(screen.getByRole("tab", { name: "Mouvements" }));

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
    expect(screen.queryByRole("table", { name: "Mouvements de l'inventaire, du plus récent au plus ancien" })).not.toBeInTheDocument();
  });

  it("relie le refus de la denrée ajustée à son champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(`${CHEMIN}?site=s-camp`, { inventaire: new DenreeRetiree(contenuInventaire()), configuration: permissionsInventaire("inventaire.ecrire") });
    await utilisateur.click(await screen.findByRole("button", { name: "Ajuster avec un motif" }));
    const modale = screen.getByRole("dialog");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer l'ajustement" }));

    // Assert
    expect(await within(modale).findByText("Choisissez une denrée active du catalogue.")).toBeInTheDocument();
    expect(within(modale).getByLabelText("Denrée")).toHaveAttribute("aria-invalid", "true");
    expect(within(modale).queryByRole("alert")).not.toBeInTheDocument();
  });

  it("annonce un refus d'ajustement qui ne vise aucun champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { inventaire: new EcrituresRefusees(contenuInventaire()), configuration: permissionsInventaire("inventaire.ecrire") });
    await choisirSite(utilisateur);
    await utilisateur.click(await screen.findByRole("button", { name: "Ajuster avec un motif" }));
    const modale = screen.getByRole("dialog");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer l'ajustement" }));

    // Assert
    expect(await within(modale).findByRole("alert")).toHaveTextContent("Ce site est introuvable ou hors de votre portée.");
  });

  it("refuse un commentaire trop long sur son champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const inventaire = new InventaireMemoire(contenuInventaire({ positions: [FARINE] }));
    rendreRoute(CHEMIN, { inventaire, configuration: permissionsInventaire("inventaire.ecrire") });
    await choisirSite(utilisateur);
    await utilisateur.click(await screen.findByRole("button", { name: "Ajuster avec un motif" }));
    const modale = screen.getByRole("dialog");
    await utilisateur.type(within(modale).getByLabelText("Quantité"), "1");
    await utilisateur.selectOptions(within(modale).getByLabelText("Motif"), "Bris");
    const commentaire = within(modale).getByLabelText(/Commentaire/);
    commentaire.removeAttribute("maxlength");
    await utilisateur.click(commentaire);
    await utilisateur.paste("x".repeat(501));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer l'ajustement" }));

    // Assert
    expect(await within(modale).findByText("Le commentaire compte au plus 500 caractères.")).toBeInTheDocument();
    expect(commentaire).toHaveAttribute("aria-invalid", "true");
  });

  it("modifie les paramètres du tenant : seuil refusé sur son champ, puis enregistré (CA-11)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const inventaire = new InventaireMemoire(contenuInventaire());
    const { container } = rendreRoute(CHEMIN, { inventaire, configuration: permissionsInventaire("inventaire.configurer") });
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres de l'inventaire" }));
    const modale = screen.getByRole("dialog", { name: "Paramètres de l'inventaire" });
    const seuil = await within(modale).findByLabelText("Seuil d'écart (%)");
    expect(seuil).toHaveValue("10");
    await utilisateur.clear(seuil);
    await utilisateur.type(seuil, "150");
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les paramètres" }));
    expect(await within(modale).findByText("Saisissez un seuil entier de 1 à 100 %.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.clear(seuil);
    await utilisateur.type(seuil, "15");
    await utilisateur.click(within(modale).getByLabelText(/Comptage à l'aveugle/));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Inventaire" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(inventaire.parametresEnregistres.at(-1)).toEqual({ saisie: { seuilEcart: "15", comptageAveugle: false }, version: 0 });
  });

  it("nomme l'auteur d'une modification concurrente des paramètres et relit la version courante", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { inventaire: new ParametresConcurrents(contenuInventaire()), configuration: permissionsInventaire("inventaire.configurer") });
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres de l'inventaire" }));
    const modale = screen.getByRole("dialog");
    await utilisateur.click(await within(modale).findByRole("button", { name: "Enregistrer les paramètres" }));
    expect(await within(modale).findByRole("alert")).toHaveTextContent("Julie Gagnon");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: /Recharger/ }));

    // Assert
    expect(within(modale).queryByRole("alert")).not.toBeInTheDocument();
  });

  it("annonce un refus des paramètres hors de la portée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { inventaire: new EcrituresRefusees(contenuInventaire()), configuration: permissionsInventaire("inventaire.configurer") });
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres de l'inventaire" }));
    const modale = screen.getByRole("dialog");

    // Act
    await utilisateur.click(await within(modale).findByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    expect(await within(modale).findByRole("alert")).toHaveTextContent("Seule une personne qui gère tous les sites");
  });

  it("annonce que l'inventaire ne peut être lu", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const panne = new InventaireMemoire({ ...contenuInventaire(), panne: new ErreurApi(503, "commun.service-indisponible") });
    const { container } = rendreRoute(`${CHEMIN}?site=s-camp`, { inventaire: panne, configuration: permissionsInventaire("inventaire.configurer") });
    expect((await screen.findAllByRole("alert")).length).toBeGreaterThanOrEqual(2);
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Paramètres de l'inventaire" }));

    // Assert
    expect(await within(screen.getByRole("dialog")).findByRole("alert")).toBeInTheDocument();
  });

  it("annonce un site hors de la portée et revient à l'invitation quand on le désélectionne", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(`${CHEMIN}?site=s-autre`, { inventaire: new InventaireMemoire(contenuInventaire()) });
    expect(await screen.findByText("Ce site est introuvable ou hors de votre portée.")).toBeInTheDocument();

    // Act
    await utilisateur.selectOptions(screen.getByLabelText("Site"), "Choisissez un site");

    // Assert
    expect(await screen.findByText("Choisissez un site pour consulter son inventaire.")).toBeInTheDocument();
  });

  it("dit qu'aucun site n'est dans la portée", async () => {
    // Act
    rendreRoute(CHEMIN, { inventaire: new InventaireMemoire(contenuInventaire({ valeurs: [] })) });

    // Assert
    expect(await screen.findByText("Aucun site dans votre portée.")).toBeInTheDocument();
  });

  it("s'affiche en anglais", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { inventaire: new InventaireMemoire(contenuInventaire()), langue: "en-CA" });
    const site = screen.getByLabelText("Site");
    await within(site).findByRole("option", { name: CAMP });

    // Act
    await utilisateur.selectOptions(site, CAMP);

    // Assert
    expect(await screen.findByRole("table", { name: "Theoretical inventory by food item" })).toBeInTheDocument();
    expect(screen.getByRole("tab", { name: "By food item" })).toBeInTheDocument();
  });
});
