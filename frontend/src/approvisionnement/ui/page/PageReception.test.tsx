import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import type { ArticleReception, Constat, Reception } from "../../domaine/modele/Reception";
import { ApprovisionnementMemoire, type ContenuApprovisionnement } from "../../../test/ApprovisionnementMemoire";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import {
  ARTICLE_LAIT, ARTICLE_POULET, AVIS_NORD, BROUILLON, EN_COURS, ENVOYEE, MOTIF_QUALITE, MOTIF_RETIRE, NORD,
} from "../../../test/donneesApprovisionnement";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/approvisionnement/receptions/c-2";
const ACTE = { par: "Alex Morin", le: "2026-12-07T14:00:00Z" };
const EXACT: Constat = { quantiteLivree: 1, quantiteRetournee: 0, quantiteAcceptee: 1, motifRetourId: null, substitution: null,
  peremptionLe: null, numeroLot: null, lieuStockageId: null, ecart: "EXACT", saisie: ACTE };
const RETOURNE: Constat = { quantiteLivree: 2, quantiteRetournee: 1, quantiteAcceptee: 1, motifRetourId: "m-qualite",
  substitution: { description: "Cuisses de poulet", prix: 80, estAcceptee: true, produit: null, ecart: null },
  peremptionLe: "2026-12-20", numeroLot: "L-2611", lieuStockageId: null, ecart: "EN_TROP", saisie: ACTE };

function constate(article: ArticleReception, constat: Constat): ArticleReception {
  return { ...article, constat };
}

function avec(...permissions: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "approvisionnement.lire", ...permissions];
  return configuration;
}

function doublure(contenu: ContenuApprovisionnement = {}): ApprovisionnementMemoire {
  return new ApprovisionnementMemoire({ sites: [NORD], commandes: [BROUILLON, ENVOYEE], motifsRetour: [MOTIF_QUALITE, MOTIF_RETIRE],
    ...contenu });
}

function rendre(approvisionnement: ApprovisionnementMemoire, ...permissions: readonly string[]) {
  return rendreRoute(CHEMIN, { approvisionnement, configuration: avec(...permissions) });
}

/** Refus d'un constat porté par la quantité retournée, masquée tant que l'article est conforme. */
class SubstitutionARetourner extends ApprovisionnementMemoire {
  override constaterArticle(): Promise<void> {
    return Promise.reject(new ErreurApi(400, "commun.validation.invalide",
      [{ champ: "quantiteRetournee", code: "approvisionnement.reception.substitution-a-retourner" }]));
  }
}

/** Constat refusé par le motif (affiché) puis par une panne. */
class ConstatRefuse extends ApprovisionnementMemoire {
  private essais = 0;

  override constaterArticle(): Promise<void> {
    this.essais += 1;
    if (this.essais === 1) {
      return Promise.reject(new ErreurApi(400, "commun.validation.invalide",
        [{ champ: "motifRetourId", code: "approvisionnement.reception.motif-requis" }]));
    }
    return Promise.reject(new ErreurApi(503, "commun.service.indisponible"));
  }
}

/** Attestation refusée : une autre personne a modifié la réception entre-temps. */
class AttestationConcurrente extends ApprovisionnementMemoire {
  override attesterReception(): Promise<void> {
    return Promise.reject(new ErreurApi(409, "commun.conflit.modification-concurrente", [],
      { auteur: "Camille Roy", modifieLe: "2026-12-07T15:30:00Z" }));
  }
}

describe("PageReception", () => {
  it("sans la permission de recevoir, annonce une réception non commencée et garde les autres étapes fermées", async () => {
    // Act
    const { container } = rendre(doublure());

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "C-2026-0002" })).toBeInTheDocument();
    expect(screen.getByText("La réception n'est pas commencée.")).toBeInTheDocument();
    expect(screen.getByText("Étape 1 sur 4 : Bon de livraison")).toBeInTheDocument();
    const etapes = screen.getByRole("navigation", { name: "Étapes de la réception" });
    expect(within(etapes).getByRole("button", { name: "Bon de livraison" })).toBeEnabled();
    expect(within(etapes).getByRole("button", { name: "Articles" })).toBeDisabled();
    expect(screen.getByRole("button", { name: "Étape précédente" })).toBeDisabled();
    expect(screen.getByRole("button", { name: "Étape suivante" })).toBeDisabled();
    expect(screen.getByRole("link", { name: "Terminer plus tard" })).toHaveAttribute("href", "/approvisionnement/receptions");
    expect(screen.queryByRole("button", { name: "Commencer la réception" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("refuse un bon incomplet sous ses champs, puis commence la réception et passe aux articles", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(doublure(), "approvisionnement.recevoir");
    await utilisateur.click(await screen.findByRole("button", { name: "Commencer la réception" }));
    expect(await screen.findByText("Saisissez le numéro du bon de livraison, de 1 à 40 caractères.")).toBeInTheDocument();
    expect(screen.getByText("Saisissez le jour de la livraison, au plus tard aujourd'hui.")).toBeInTheDocument();
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(screen.getByLabelText("Numéro du bon de livraison"), " BL-88412 ");
    await utilisateur.type(screen.getByLabelText("Jour de la livraison"), "2026-12-07");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Commencer la réception" }));

    // Assert
    expect(await screen.findByText("Réception commencée.")).toBeInTheDocument();
    expect(screen.getByRole("heading", { level: 2, name: "Articles" })).toBeInTheDocument();
    expect(screen.getByText("Article 1 sur 2")).toBeInTheDocument();
    expect(await screen.findByText("En cours")).toBeInTheDocument();
    await utilisateur.click(screen.getByRole("button", { name: "Étape précédente" }));
    expect(screen.getByText("Bon BL-88412, livré le 7 décembre 2026 ; réception commencée par moi.")).toBeInTheDocument();
    expect(screen.getByText("Écart au bon de commande : 0 article(s) manquant(s), 0 article(s) en trop.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("constate un article non conforme avec retour, substitution et péremption après avoir refusé une saisie hors règles", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(doublure({ receptions: [EN_COURS] }), "approvisionnement.recevoir");
    await utilisateur.click(await screen.findByRole("button", { name: "Constater Lait 2 %" }));
    const modale = within(screen.getByRole("dialog", { name: "Constat de Lait 2 %" }));
    await utilisateur.clear(modale.getByLabelText("Quantité livrée, en caisses de 16 L"));
    await utilisateur.type(modale.getByLabelText("Quantité livrée, en caisses de 16 L"), "abc");
    await utilisateur.click(modale.getByRole("radio", { name: "Non conforme" }));
    await utilisateur.selectOptions(modale.getByLabelText("Motif du retour"), "m-qualite");
    await utilisateur.type(modale.getByLabelText("Quantité retournée, en caisses de 16 L"), "-1");
    await utilisateur.click(modale.getByRole("checkbox", { name: "Un autre produit a été livré à la place" }));
    await utilisateur.type(modale.getByLabelText("Produit livré à la place"), "Lait 3,25 %");
    await utilisateur.type(modale.getByLabelText("Prix par unité de commande"), "0");
    await utilisateur.click(modale.getByRole("button", { name: "Enregistrer le constat" }));
    expect(modale.getAllByText(/Saisissez une quantité de 0 à 99 999/)).toHaveLength(2);
    expect(modale.getByText("Saisissez un prix positif, d'au plus 999 999 $, avec au plus 4 décimales.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.clear(modale.getByLabelText("Quantité livrée, en caisses de 16 L"));
    await utilisateur.type(modale.getByLabelText("Quantité livrée, en caisses de 16 L"), "2");
    await utilisateur.clear(modale.getByLabelText("Quantité retournée, en caisses de 16 L"));
    await utilisateur.type(modale.getByLabelText("Quantité retournée, en caisses de 16 L"), "2");
    await utilisateur.clear(modale.getByLabelText("Prix par unité de commande"));
    await utilisateur.type(modale.getByLabelText("Prix par unité de commande"), "22,5");
    await utilisateur.click(modale.getByRole("radio", { name: "Refuser et retourner" }));
    await utilisateur.type(modale.getByLabelText("Date de péremption (facultative)"), "2026-12-20");

    // Act
    await utilisateur.click(modale.getByRole("button", { name: "Enregistrer le constat" }));

    // Assert
    expect(await screen.findByText("Constat de Lait 2 % enregistré.")).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    const carte = screen.getByRole("region", { name: "Lait 2 %" });
    expect(carte).toHaveTextContent("Livré 2, gardé 0, retourné 2");
    expect(carte).toHaveTextContent("Quantité en trop");
    expect(carte).toHaveTextContent("Substitution : Lait 3,25 %, refusée");
    expect(carte).toHaveTextContent("Péremption le 20 décembre 2026");
    await utilisateur.click(screen.getByRole("button", { name: "Étape suivante" }));
    expect(screen.getByRole("row", { name: /Lait 2 %/ })).toHaveTextContent(/Mauvaise qualité2\s*45,00\s\$/);
    expect(screen.getByText(/Remboursement demandé : 45,00\s\$/)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("garde un constat conforme sans retour, et passe d'un article à l'autre", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(doublure({ receptions: [EN_COURS] }), "approvisionnement.recevoir");
    await utilisateur.click(await screen.findByRole("button", { name: "Article suivant" }));
    expect(screen.getByText("Article 2 sur 2")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Article suivant" })).toBeDisabled();
    await utilisateur.click(screen.getByRole("button", { name: "Constater Poitrine de poulet" }));
    const modale = within(screen.getByRole("dialog"));

    // Act
    await utilisateur.click(modale.getByRole("button", { name: "Enregistrer le constat" }));

    // Assert
    expect(await screen.findByText("Constat de Poitrine de poulet enregistré.")).toBeInTheDocument();
    expect(screen.getByRole("region", { name: "Poitrine de poulet" })).toHaveTextContent("Livré 1, gardé 1, retourné 0");
    await utilisateur.click(screen.getByRole("button", { name: "Article précédent" }));
    expect(screen.getByText("Article 1 sur 2")).toBeInTheDocument();
    const liste = within(screen.getByRole("list", { name: "Articles de la commande" }));
    await utilisateur.click(liste.getByRole("button", { name: /Poitrine de poulet/ }));
    expect(liste.getByRole("button", { name: /Poitrine de poulet/ })).toHaveAttribute("aria-current", "true");
    await utilisateur.click(within(screen.getByRole("navigation", { name: "Étapes de la réception" }))
      .getByRole("button", { name: "Retours" }));
    expect(screen.getByText("Aucun retour.")).toBeInTheDocument();
  });

  it("annonce en alerte le refus porté par un champ masqué, sous le champ celui d'un champ affiché, et une panne", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(new SubstitutionARetourner({ commandes: [ENVOYEE], receptions: [EN_COURS] }), "approvisionnement.recevoir");
    await utilisateur.click(await screen.findByRole("button", { name: "Constater Lait 2 %" }));
    const modale = within(screen.getByRole("dialog"));

    // Act
    await utilisateur.click(modale.getByRole("button", { name: "Enregistrer le constat" }));

    // Assert
    expect(await modale.findByRole("alert")).toHaveTextContent("Une substitution refusée est retournée en entier");
    expect(screen.queryByText("Constat de Lait 2 % enregistré.")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("affiche sous le motif le refus du serveur, puis annonce une panne", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new ConstatRefuse({ commandes: [ENVOYEE], receptions: [EN_COURS], motifsRetour: [MOTIF_QUALITE] }), "approvisionnement.recevoir");
    await utilisateur.click(await screen.findByRole("button", { name: "Constater Lait 2 %" }));
    const modale = within(screen.getByRole("dialog"));
    await utilisateur.click(modale.getByRole("radio", { name: "Non conforme" }));
    await utilisateur.type(modale.getByLabelText("Quantité retournée, en caisses de 16 L"), "1");

    // Act
    await utilisateur.click(modale.getByRole("button", { name: "Enregistrer le constat" }));

    // Assert
    expect(await modale.findByText("Choisissez le motif de la non-conformité.")).toBeInTheDocument();
    expect(modale.queryByRole("alert")).not.toBeInTheDocument();
    await utilisateur.click(modale.getByRole("button", { name: "Enregistrer le constat" }));
    expect(await modale.findByRole("alert")).toBeInTheDocument();
  });

  it("reprend un constat : motif retiré encore proposé, substitution sans prix, et ferme sans enregistrer", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const repris = constate(ARTICLE_LAIT, { ...RETOURNE, motifRetourId: "m-retire",
      substitution: { description: "Lait 1 %", prix: null, estAcceptee: false, produit: null, ecart: null } });
    rendre(doublure({ receptions: [{ ...EN_COURS, articles: [repris, ARTICLE_POULET] }] }), "approvisionnement.recevoir");

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Constater Lait 2 %" }));

    // Assert
    const modale = within(screen.getByRole("dialog"));
    expect(modale.getByLabelText("Quantité livrée, en caisses de 16 L")).toHaveValue("2");
    expect(modale.getByLabelText("Motif du retour")).toHaveValue("m-retire");
    expect(modale.getByLabelText("Quantité retournée, en caisses de 16 L")).toHaveValue("1");
    expect(modale.getByLabelText("Produit livré à la place")).toHaveValue("Lait 1 %");
    expect(modale.getByLabelText("Prix par unité de commande")).toHaveValue("");
    expect(modale.getByRole("radio", { name: "Refuser et retourner" })).toBeChecked();
    expect(modale.getByLabelText("Date de péremption (facultative)")).toHaveValue("2026-12-20");
    await utilisateur.click(modale.getByRole("checkbox", { name: "Un autre produit a été livré à la place" }));
    expect(modale.queryByLabelText("Produit livré à la place")).not.toBeInTheDocument();
    await utilisateur.click(modale.getByRole("radio", { name: "Conforme" }));
    expect(modale.queryByLabelText("Motif du retour")).not.toBeInTheDocument();
    await utilisateur.click(modale.getByRole("button", { name: "Fermer" }));
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    await utilisateur.click(screen.getByRole("button", { name: "Retours" }));
    expect(screen.getByRole("row", { name: /Lait 2 %/ })).toHaveTextContent(/Ancien motif1\s*21,40\s\$/);
  });

  it("signale l'avis du fournisseur et propose ses quantité, lot et péremption sans rien enregistrer avant la saisie", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(doublure({ receptions: [{ ...EN_COURS, avis: AVIS_NORD }] }), "approvisionnement.recevoir");
    const avis = await screen.findByRole("region", { name: "Avis de livraison du fournisseur" });
    expect(avis).toHaveTextContent("Avis ASN-2026-0412 reçu le 6 décembre 2026, livraison prévue le 7 décembre 2026.");
    expect(avis).toHaveTextContent("L'avis annonce 3 écarts à la commande.");
    expect(within(avis).getByRole("listitem")).toHaveTextContent("N-990 : 2");
    const carte = screen.getByRole("region", { name: "Lait 2 %" });
    expect(carte).toHaveTextContent("Annoncé par le fournisseur : 0,5 × caisses de 16 L");
    expect(carte).toHaveTextContent("Quantité différente");
    expect(carte).toHaveTextContent("Lot annoncé : L-2611");
    expect(carte).toHaveTextContent("Péremption annoncée : 15 janvier 2027");
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Constater Lait 2 %" }));

    // Assert
    const modale = within(screen.getByRole("dialog", { name: "Constat de Lait 2 %" }));
    expect(modale.getByText("Proposé par l'avis du fournisseur ASN-2026-0412 : vérifiez et corrigez au besoin.")).toBeInTheDocument();
    expect(modale.getByText("Lot annoncé : L-2611")).toBeInTheDocument();
    expect(modale.getByLabelText("Quantité livrée, en caisses de 16 L")).toHaveValue("0.5");
    expect(modale.getByLabelText("Date de péremption (facultative)")).toHaveValue("2027-01-15");
    expect(modale.getByLabelText("Lot du fournisseur (facultatif)")).toHaveValue("L-2611");
    expect(modale.getByRole("checkbox", { name: "Un autre produit a été livré à la place" })).not.toBeChecked();
    expect(await violations(container)).toEqual([]);
    await utilisateur.click(modale.getByRole("button", { name: "Fermer" }));
    expect(screen.getByRole("region", { name: "Lait 2 %" })).toHaveTextContent("À constater");
    await utilisateur.click(screen.getByRole("button", { name: "Constater Lait 2 %" }));
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Enregistrer le constat" }));
    expect(await screen.findByText("Constat de Lait 2 % enregistré.")).toBeInTheDocument();
    expect(screen.getByRole("region", { name: "Lait 2 %" })).toHaveTextContent("Livré 0,5, gardé 0,5, retourné 0");
    expect(screen.getByRole("region", { name: "Lait 2 %" })).toHaveTextContent("Lot du fournisseur : L-2611");
  });

  it("propose zéro pour un article annoncé manquant, et coche la substitution annoncée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const substitution = { ...AVIS_NORD, constats: [{ type: "SUBSTITUTION" as const, commandee: { codeProduit: "N-204", denree: "Lait 2 %",
      quantite: 1 }, annoncee: { codeProduit: "N-777", quantite: 1, lot: null, peremptionLe: null } }, ...AVIS_NORD.constats.slice(2)] };
    rendre(doublure({ receptions: [{ ...EN_COURS, avis: substitution }] }), "approvisionnement.recevoir");
    await utilisateur.click(await screen.findByRole("button", { name: "Constater Lait 2 %" }));
    const lait = within(screen.getByRole("dialog"));
    expect(lait.getByRole("checkbox", { name: "Un autre produit a été livré à la place" })).toBeChecked();
    expect(lait.getByLabelText("Produit livré à la place")).toHaveValue("Produit N-777 annoncé par le fournisseur");
    expect(lait.queryByText(/Lot annoncé/)).not.toBeInTheDocument();
    await utilisateur.click(lait.getByRole("button", { name: "Fermer" }));
    expect(screen.getByRole("region", { name: "Lait 2 %" })).toHaveTextContent("Produit annoncé à la place : N-777");
    expect(screen.getByRole("region", { name: "Avis de livraison du fournisseur" })).not.toHaveTextContent("Annoncés sans être commandés");
    await utilisateur.click(screen.getByRole("button", { name: "Article suivant" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Constater Poitrine de poulet" }));

    // Assert
    const poulet = within(screen.getByRole("dialog"));
    expect(poulet.getByLabelText("Quantité livrée, en caisses de 18 kg")).toHaveValue("0");
    expect(poulet.getByLabelText("Date de péremption (facultative)")).toHaveValue("");
  });

  it("garde le constat déjà saisi plutôt que la proposition, et annonce un avis conforme sans date prévue", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const conforme = { ...AVIS_NORD, livraisonPrevue: null, estConforme: true, constats: [{ type: "CONFORME" as const,
      commandee: { codeProduit: "N-204", denree: "Lait 2 %", quantite: 1 }, annoncee: { codeProduit: "N-204", quantite: 1, lot: "L-1",
        peremptionLe: "2027-02-01" } }] };
    rendre(doublure({ receptions: [{ ...EN_COURS, articles: [constate(ARTICLE_LAIT, EXACT), ARTICLE_POULET], avis: conforme }] }),
      "approvisionnement.recevoir");
    const avis = await screen.findByRole("region", { name: "Avis de livraison du fournisseur" });
    expect(avis).toHaveTextContent("Avis ASN-2026-0412 reçu le 6 décembre 2026.");
    expect(avis).toHaveTextContent("L'avis est conforme à la commande.");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Constater Lait 2 %" }));

    // Assert
    const modale = within(screen.getByRole("dialog"));
    expect(modale.queryByText(/Proposé par l'avis/)).not.toBeInTheDocument();
    expect(modale.getByLabelText("Quantité livrée, en caisses de 16 L")).toHaveValue("1");
    expect(modale.getByLabelText("Date de péremption (facultative)")).toHaveValue("");
    expect(modale.getByLabelText("Lot du fournisseur (facultatif)")).toHaveValue("");
    await utilisateur.click(modale.getByRole("button", { name: "Fermer" }));
    await utilisateur.click(screen.getByRole("button", { name: "Article suivant" }));
    expect(screen.getByRole("region", { name: "Poitrine de poulet" })).not.toHaveTextContent("Annoncé par le fournisseur");
  });

  it("refuse sous son champ un lot du fournisseur hors de sa forme, puis garde le lot corrigé (VF-55)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(doublure({ receptions: [EN_COURS] }), "approvisionnement.recevoir");
    await utilisateur.click(await screen.findByRole("button", { name: "Constater Lait 2 %" }));
    const modale = within(screen.getByRole("dialog", { name: "Constat de Lait 2 %" }));
    const lot = modale.getByLabelText("Lot du fournisseur (facultatif)");
    await utilisateur.type(lot, "#L-77");
    await utilisateur.click(modale.getByRole("button", { name: "Enregistrer le constat" }));
    expect(await modale.findByText(/Numéro de lot du fournisseur invalide/)).toBeInTheDocument();
    expect(lot).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
    await utilisateur.clear(lot);
    await utilisateur.type(lot, " L-77 ");

    // Act
    await utilisateur.click(modale.getByRole("button", { name: "Enregistrer le constat" }));

    // Assert
    expect(await screen.findByText("Constat de Lait 2 % enregistré.")).toBeInTheDocument();
    expect(screen.getByRole("region", { name: "Lait 2 %" })).toHaveTextContent("Lot du fournisseur : L-77");
    await utilisateur.click(screen.getByRole("button", { name: "Constater Lait 2 %" }));
    expect(within(screen.getByRole("dialog")).getByLabelText("Lot du fournisseur (facultatif)")).toHaveValue("L-77");
  });

  it("exige la case d'attestation, puis annonce les articles encore à constater", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(doublure({ receptions: [{ ...EN_COURS, articles: [constate(ARTICLE_LAIT, EXACT), ARTICLE_POULET] }] }),
      "approvisionnement.recevoir");
    await utilisateur.click(await screen.findByRole("button", { name: "Attestation" }));
    expect(screen.getByText("1 article(s) constaté(s) sur 2 ; 0 article(s) retourné(s).")).toBeInTheDocument();
    expect(screen.getByText("Constatez chaque article avant d'attester.")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Étape suivante" })).toBeDisabled();
    await utilisateur.click(screen.getByRole("button", { name: "Attester la réception" }));
    expect(screen.getByText("Cochez « J'atteste la réception de cette commande » pour attester.")).toBeInTheDocument();
    expect(screen.getByRole("checkbox", { name: "J'atteste la réception de cette commande" })).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
    await utilisateur.click(screen.getByRole("checkbox", { name: "J'atteste la réception de cette commande" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Attester la réception" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Constatez chaque article commandé");
    expect(await violations(container)).toEqual([]);
  });

  it("atteste une réception toute constatée et émet la demande de remboursement des retours", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const articles = [constate(ARTICLE_LAIT, EXACT), constate(ARTICLE_POULET, RETOURNE)];
    const { container } = rendre(doublure({ receptions: [{ ...EN_COURS, articles, montantRetours: 80 }] }), "approvisionnement.recevoir");
    expect(await screen.findByText("Étape 4 sur 4 : Attestation")).toBeInTheDocument();
    await utilisateur.click(screen.getByRole("checkbox", { name: "J'atteste la réception de cette commande" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Attester la réception" }));

    // Assert
    expect(await screen.findByText("Réception attestée.")).toBeInTheDocument();
    expect(await screen.findByText(/Réception attestée par moi le 5 décembre 2026/)).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Attester la réception" })).not.toBeInTheDocument();
    await utilisateur.click(screen.getByRole("button", { name: "Retours" }));
    expect(screen.getByRole("row", { name: /Poitrine de poulet/ })).toHaveTextContent(/Mauvaise qualité1\s*80,00\s\$/);
    expect(screen.getByText("Demande de remboursement R-2026-0002, émise le 5 décembre 2026.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("annonce une attestation concurrente et relit la réception", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const articles = [constate(ARTICLE_LAIT, EXACT), constate(ARTICLE_POULET, EXACT)];
    rendre(new AttestationConcurrente({ commandes: [ENVOYEE], receptions: [{ ...EN_COURS, articles }] }), "approvisionnement.recevoir");
    await utilisateur.click(await screen.findByRole("checkbox", { name: "J'atteste la réception de cette commande" }));
    await utilisateur.click(screen.getByRole("button", { name: "Attester la réception" }));

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Recharger la version courante" }));

    // Assert
    await waitFor(() => expect(screen.queryByRole("button", { name: "Recharger la version courante" })).not.toBeInTheDocument());
  });

  it("présente une réception attestée en lecture seule, motif inconnu compris", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const articles = [constate(ARTICLE_LAIT, { ...RETOURNE, motifRetourId: "m-disparu" }), constate(ARTICLE_POULET, EXACT)];
    const attestee: Reception = { ...EN_COURS, etat: "ATTESTEE", articles, attestee: ACTE, montantRetours: 80, remboursement: null };
    const { container } = rendre(doublure({ receptions: [attestee] }), "approvisionnement.recevoir");
    expect(await screen.findByText(/Réception attestée par Alex Morin le 7 décembre 2026/)).toBeInTheDocument();

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Articles" }));

    // Assert
    expect(screen.queryByRole("button", { name: /^Constater/ })).not.toBeInTheDocument();
    await utilisateur.click(screen.getByRole("button", { name: "Retours" }));
    expect(screen.getByRole("row", { name: /Lait 2 %/ })).toHaveTextContent(/Inconnu1\s*80,00\s\$/);
    expect(await violations(container)).toEqual([]);
  });

  it("présente le bon d'une réception d'état inconnu sans bon incomplet", async () => {
    // Act
    rendre(doublure({ receptions: [{ ...EN_COURS, etat: "INCONNU", numeroBonLivraison: null, livreeLe: null, commencee: null,
      articles: [constate(ARTICLE_LAIT, { ...EXACT, ecart: "MANQUANT" }), ARTICLE_POULET] }] }), "approvisionnement.recevoir");

    // Assert
    expect(await screen.findByText("Écart au bon de commande : 1 article(s) manquant(s), 0 article(s) en trop.")).toBeInTheDocument();
    expect(screen.queryByText(/livré le/)).not.toBeInTheDocument();
  });

  it("n'affiche aucun article d'une réception sans ligne commandée", async () => {
    // Act
    rendre(doublure({ receptions: [{ ...EN_COURS, articles: [ARTICLE_POULET].slice(1) }] }));

    // Assert
    expect(await screen.findByRole("heading", { level: 2, name: "Attestation" })).toBeInTheDocument();
    await userEvent.setup().click(screen.getByRole("button", { name: "Articles" }));
    expect(screen.queryByText(/Article \d sur/)).not.toBeInTheDocument();
  });

  it("annonce une commande non envoyée comme introuvable", async () => {
    // Act
    const { container } = rendreRoute(`/approvisionnement/receptions/${BROUILLON.id}`, { approvisionnement: doublure(), configuration: avec() });

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Réception introuvable.");
    expect(screen.getByRole("heading", { level: 1, name: "Réception" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });
});
