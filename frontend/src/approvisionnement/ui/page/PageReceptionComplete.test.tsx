import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import type { ArticleReception, Constat, LieuStockage, Reception, SaisieConstat, Substitut } from "../../domaine/modele/Reception";
import { ApprovisionnementMemoire, type ContenuApprovisionnement } from "../../../test/ApprovisionnementMemoire";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import {
  ARTICLE_LAIT, ARTICLE_POULET, BROUILLON, EN_COURS, ENVOYEE, MOTIF_QUALITE, NORD,
} from "../../../test/donneesApprovisionnement";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/approvisionnement/receptions/c-2";
const ACTE = { par: "Alex Morin", le: "2026-12-07T14:00:00Z" };
const CHAMBRE: LieuStockage = { id: "l-chambre", code: "CF-1", nom: "Chambre froide" };
const SEC: LieuStockage = { id: "l-sec", code: "SEC", nom: "" };
const LAIT_325: Substitut = { articleId: "a-lait325", denreeId: "d-lait325", denree: "Lait 3,25 %", uniteId: "u-l", codeProduit: "N-205",
  format: "caisses de 16 L", facteur: 16, prix: 23.9 };
const EXACT: Constat = { quantiteLivree: 1, quantiteRetournee: 0, quantiteAcceptee: 1, motifRetourId: null, substitution: null,
  peremptionLe: null, numeroLot: null, lieuStockageId: null, ecart: "EXACT", saisie: ACTE };
const RETOURNE: Constat = { ...EXACT, quantiteRetournee: 1, quantiteAcceptee: 0, motifRetourId: "m-qualite" };
const PARTIEL: Constat = { ...EXACT, quantiteLivree: 0.5, quantiteAcceptee: 0.5, ecart: "MANQUANT" };
const PHOTO = { id: "ph-absente", typeMedia: "image/jpeg", taille: 2048, deposeeLe: "2026-12-07T13:30:00Z" };
const ATTESTEE: Reception = { ...EN_COURS, etat: "ATTESTEE", attestee: ACTE,
  articles: [{ ...ARTICLE_LAIT, restante: 0.5, constat: PARTIEL }, { ...ARTICLE_POULET, restante: 0, constat: EXACT }] };
const RELIQUAT_ATTENDU: Reception = { ...ATTESTEE, reliquat: "ATTENDU" };
const PARTIELLE: readonly ArticleReception[] = [{ ...ARTICLE_LAIT, restante: 0.5, constat: PARTIEL },
  { ...ARTICLE_POULET, restante: 0, constat: EXACT }];

function avec(...permissions: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "approvisionnement.lire", ...permissions];
  return configuration;
}

function doublure(contenu: ContenuApprovisionnement = {}): ApprovisionnementMemoire {
  return new ApprovisionnementMemoire({ sites: [NORD], commandes: [BROUILLON, ENVOYEE], motifsRetour: [MOTIF_QUALITE],
    lieux: [CHAMBRE, SEC], substituts: [LAIT_325], ...contenu });
}

function rendre(approvisionnement: ApprovisionnementMemoire, ...permissions: readonly string[]) {
  return rendreRoute(CHEMIN, { approvisionnement, configuration: avec(...permissions) });
}

function enCours(...articles: readonly ArticleReception[]): ContenuApprovisionnement {
  return { receptions: [{ ...EN_COURS, articles }] };
}

function photo(octets: number, type = "image/jpeg"): File {
  return new File([new Uint8Array(octets)], "constat.jpg", { type });
}

/** Substitut refusé par le serveur : l'article choisi n'est plus au catalogue du fournisseur. */
class SubstitutRetire extends ApprovisionnementMemoire {
  override constaterArticle(_commandeId: string, _denreeId: string, saisie: SaisieConstat): Promise<void> {
    return Promise.reject(new ErreurApi(400, "commun.validation.invalide", saisie.substitution?.produit === null ? []
      : [{ champ: "substitution.articleId", code: "approvisionnement.reception.substitut-inconnu" }]));
  }
}

/** Recherche de substituts en panne. */
class RecherchePanne extends ApprovisionnementMemoire {
  override rechercherSubstituts(): Promise<readonly Substitut[]> {
    return Promise.reject(new ErreurApi(503, "commun.service.indisponible"));
  }
}

/** Lieux de stockage illisibles. */
class LieuxPanne extends ApprovisionnementMemoire {
  override listerLieuxReception(): Promise<readonly LieuStockage[]> {
    return Promise.reject(new ErreurApi(503, "commun.service.indisponible"));
  }
}

/** Photo refusée sans champ : le plafond est atteint entre-temps. */
class PlafondPhotos extends ApprovisionnementMemoire {
  override joindrePhotoConstat(): Promise<void> {
    return Promise.reject(new ErreurApi(409, "approvisionnement.reception.plafond-photos"));
  }
}

/** Solde refusé : une autre personne a déjà soldé le reliquat. */
class DejaSolde extends ApprovisionnementMemoire {
  override solderReliquat(): Promise<void> {
    return Promise.reject(new ErreurApi(409, "approvisionnement.reception.aucun-reliquat"));
  }
}

describe("PageReception — réception complète (VF-91)", () => {
  it("constate une livraison par une autre denrée du fournisseur, rangée dans un lieu, avec l'écart de prix", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(doublure(enCours(ARTICLE_LAIT, ARTICLE_POULET)), "approvisionnement.recevoir");
    await utilisateur.click(await screen.findByRole("button", { name: "Constater Lait 2 %" }));
    const modale = within(screen.getByRole("dialog", { name: "Constat de Lait 2 %" }));
    await utilisateur.click(modale.getByRole("checkbox", { name: "Un autre produit a été livré à la place" }));
    expect(modale.getByRole("group", { name: "Autre denrée livrée à la place (facultatif)" })).toBeInTheDocument();
    await utilisateur.type(modale.getByRole("searchbox", { name: "Rechercher une denrée du catalogue" }), "l");
    expect(modale.getByText("Saisissez au moins 2 caractères pour rechercher.")).toBeInTheDocument();
    await utilisateur.type(modale.getByRole("searchbox", { name: "Rechercher une denrée du catalogue" }), "ait");
    expect(await modale.findByText("1 denrée trouvée.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.click(modale.getByRole("button", { name: /^Choisir Lait 3,25 % \(N-205, caisses de 16 L\) à 23,90\s\$$/ }));
    expect(modale.getByText(/^Écart de prix avec l'article commandé : 2,50\s\$$/)).toBeInTheDocument();
    expect(modale.getByText("Précisions facultatives sur le produit livré à la place.")).toBeInTheDocument();
    await utilisateur.click(modale.getByRole("button", { name: "Retirer la denrée choisie" }));
    await utilisateur.click(await modale.findByRole("button", { name: /^Choisir Lait 3,25 %/ }));
    await utilisateur.selectOptions(await modale.findByLabelText("Lieu de stockage (facultatif)"), "l-chambre");
    expect(modale.getByRole("option", { name: "SEC" })).toBeInTheDocument();
    await utilisateur.type(modale.getByLabelText("Lot du fournisseur (facultatif)"), "L-88");
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(modale.getByRole("button", { name: "Enregistrer le constat" }));

    // Assert
    expect(await screen.findByText("Constat de Lait 2 % enregistré.")).toBeInTheDocument();
    expect(screen.getByText("Remplacé par Lait 3,25 % (N-205, caisses de 16 L)")).toBeInTheDocument();
    expect(screen.getByText(/^Écart de prix : 2,50\s\$ par unité de commande \(23,90\s\$ contre 21,40\s\$ convenu\)/)).toBeInTheDocument();
    expect(screen.getByText("Rangé à : Chambre froide")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("reprend la denrée substituée et le lieu du dernier constat", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const produit = { denreeId: LAIT_325.denreeId, denree: LAIT_325.denree, articleId: LAIT_325.articleId, codeProduit: "N-205",
      format: "caisses de 16 L", facteur: 16, uniteId: "u-l", prixConvenu: 23.9 };
    const substitue: Constat = { ...EXACT, lieuStockageId: "l-sec", substitution: { description: "Lait 3,25 %", prix: null, estAcceptee: true,
      produit, ecart: null } };
    rendre(doublure(enCours({ ...ARTICLE_LAIT, constat: substitue }, ARTICLE_POULET)), "approvisionnement.recevoir");
    expect(await screen.findByText("Rangé à : SEC")).toBeInTheDocument();

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Constater Lait 2 %" }));

    // Assert
    const modale = within(screen.getByRole("dialog", { name: "Constat de Lait 2 %" }));
    expect(modale.getByText(/^Livré à la place : Lait 3,25 % \(N-205, caisses de 16 L\) à 23,90\s\$$/)).toBeInTheDocument();
    expect(await modale.findByLabelText("Lieu de stockage (facultatif)")).toHaveValue("l-sec");
  });

  it("refuse sous son champ un lieu donné sans péremption ni lot", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(doublure(enCours(ARTICLE_LAIT, ARTICLE_POULET)), "approvisionnement.recevoir");
    await utilisateur.click(await screen.findByRole("button", { name: "Constater Lait 2 %" }));
    const modale = within(screen.getByRole("dialog", { name: "Constat de Lait 2 %" }));
    await utilisateur.click(modale.getByRole("radio", { name: "Non conforme" }));
    await utilisateur.selectOptions(modale.getByLabelText("Motif du retour"), "m-qualite");
    await utilisateur.type(modale.getByLabelText("Quantité retournée, en caisses de 16 L"), "1");
    await utilisateur.selectOptions(await modale.findByLabelText("Lieu de stockage (facultatif)"), "l-chambre");

    // Act
    await utilisateur.click(modale.getByRole("button", { name: "Enregistrer le constat" }));

    // Assert
    expect(await modale.findByText("Un lieu de stockage exige une date de péremption ou un numéro de lot.")).toBeInTheDocument();
    expect(modale.queryByRole("alert")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("annonce sous la recherche une denrée substituée retirée du catalogue, en alerte un refus sans champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(new SubstitutRetire({ commandes: [ENVOYEE], substituts: [LAIT_325], lieux: [],
      ...enCours(ARTICLE_LAIT, ARTICLE_POULET) }), "approvisionnement.recevoir");
    await utilisateur.click(await screen.findByRole("button", { name: "Constater Lait 2 %" }));
    const modale = within(screen.getByRole("dialog", { name: "Constat de Lait 2 %" }));
    await utilisateur.click(modale.getByRole("checkbox", { name: "Un autre produit a été livré à la place" }));
    await utilisateur.type(modale.getByRole("searchbox", { name: "Rechercher une denrée du catalogue" }), "lait");
    await utilisateur.click(await modale.findByRole("button", { name: /^Choisir Lait 3,25 %/ }));

    // Act
    await utilisateur.click(modale.getByRole("button", { name: "Enregistrer le constat" }));

    // Assert
    expect(await modale.findByText("Cette denrée n'est pas au catalogue du fournisseur.")).toBeInTheDocument();
    expect(modale.getByRole("group", { name: "Autre denrée livrée à la place (facultatif)" })).toHaveAccessibleDescription(
      "Cette denrée n'est pas au catalogue du fournisseur.");
    expect(await violations(container)).toEqual([]);
    await utilisateur.click(modale.getByRole("button", { name: "Retirer la denrée choisie" }));
    await utilisateur.click(modale.getByRole("button", { name: "Enregistrer le constat" }));
    expect(await modale.findByRole("alert")).toBeInTheDocument();
  });

  it("annonce aucune denrée trouvée, puis une recherche en panne", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new RecherchePanne({ commandes: [ENVOYEE], lieux: [], ...enCours(ARTICLE_LAIT) }), "approvisionnement.recevoir");
    await utilisateur.click(await screen.findByRole("button", { name: "Constater Lait 2 %" }));
    const modale = within(screen.getByRole("dialog", { name: "Constat de Lait 2 %" }));
    await utilisateur.click(modale.getByRole("checkbox", { name: "Un autre produit a été livré à la place" }));

    // Act
    await utilisateur.type(modale.getByRole("searchbox", { name: "Rechercher une denrée du catalogue" }), "crème");

    // Assert
    expect(await modale.findByRole("alert")).toBeInTheDocument();
  });

  it("annonce zéro denrée trouvée sans liste", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(doublure(enCours(ARTICLE_LAIT)), "approvisionnement.recevoir");
    await utilisateur.click(await screen.findByRole("button", { name: "Constater Lait 2 %" }));
    const modale = within(screen.getByRole("dialog", { name: "Constat de Lait 2 %" }));
    await utilisateur.click(modale.getByRole("checkbox", { name: "Un autre produit a été livré à la place" }));

    // Act
    await utilisateur.type(modale.getByRole("searchbox", { name: "Rechercher une denrée du catalogue" }), "crème");

    // Assert
    expect(await modale.findByText("0 denrée trouvée.")).toBeInTheDocument();
    expect(modale.queryByRole("list")).not.toBeInTheDocument();
  });

  it("annonce des lieux de stockage illisibles dans le constat", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new LieuxPanne({ commandes: [ENVOYEE], ...enCours(ARTICLE_LAIT) }), "approvisionnement.recevoir");

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Constater Lait 2 %" }));

    // Assert
    const modale = within(screen.getByRole("dialog", { name: "Constat de Lait 2 %" }));
    expect(await modale.findByRole("alert")).toBeInTheDocument();
    expect(modale.queryByLabelText("Lieu de stockage (facultatif)")).not.toBeInTheDocument();
  });

  it("refuse localement une photo absente puis trop lourde, joint une photo et l'affiche en vignette", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(doublure(enCours({ ...ARTICLE_LAIT, constat: RETOURNE }, ARTICLE_POULET)), "approvisionnement.recevoir");
    const section = within(await screen.findByRole("region", { name: "Photos de la non-conformité de Lait 2 %" }));
    await utilisateur.click(section.getByRole("button", { name: "Joindre la photo" }));
    expect(section.getByText("Choisissez une photo.")).toBeInTheDocument();
    expect(section.getByLabelText("Photo de la non-conformité de Lait 2 %")).toHaveAttribute("aria-invalid", "true");
    await utilisateur.upload(section.getByLabelText("Photo de la non-conformité de Lait 2 %"), photo(5 * 1024 * 1024 + 1));
    await utilisateur.click(section.getByRole("button", { name: "Joindre la photo" }));
    expect(section.getByText("La photo dépasse 5 Mo ou est vide.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.upload(section.getByLabelText("Photo de la non-conformité de Lait 2 %"), photo(2048, "image/png"));

    // Act
    await utilisateur.click(section.getByRole("button", { name: "Joindre la photo" }));

    // Assert
    expect(await screen.findByText("Photo jointe au constat de Lait 2 %.")).toBeInTheDocument();
    expect(await screen.findByRole("img", { name: "Photo 1 de Lait 2 %" })).toHaveAttribute("src", "blob:fichier-exporte");
    expect(screen.queryByText("La photo dépasse 5 Mo ou est vide.")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("affiche sous le champ le refus du serveur sur la photo", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(doublure(enCours({ ...ARTICLE_LAIT, constat: RETOURNE }, ARTICLE_POULET)), "approvisionnement.recevoir");
    const section = within(await screen.findByRole("region", { name: "Photos de la non-conformité de Lait 2 %" }));
    await utilisateur.upload(section.getByLabelText("Photo de la non-conformité de Lait 2 %"), photo(0));

    // Act
    await utilisateur.click(section.getByRole("button", { name: "Joindre la photo" }));

    // Assert
    expect(await section.findByText("Choisissez une photo JPEG ou PNG.")).toBeInTheDocument();
    expect(section.queryByRole("alert")).not.toBeInTheDocument();
  });

  it("annonce en alerte un refus de la photo sans champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new PlafondPhotos({ commandes: [ENVOYEE], ...enCours({ ...ARTICLE_LAIT, constat: RETOURNE }, ARTICLE_POULET) }),
      "approvisionnement.recevoir");
    const section = within(await screen.findByRole("region", { name: "Photos de la non-conformité de Lait 2 %" }));
    await utilisateur.upload(section.getByLabelText("Photo de la non-conformité de Lait 2 %"), photo(2048));

    // Act
    await utilisateur.click(section.getByRole("button", { name: "Joindre la photo" }));

    // Assert
    expect(await section.findByRole("alert")).toHaveTextContent("Cet article a déjà 3 photos.");
  });

  it("présente les photos d'une réception attestée sans permettre d'en joindre, une photo illisible annoncée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const articles = [{ ...ARTICLE_LAIT, constat: RETOURNE, photos: [PHOTO] }, { ...ARTICLE_POULET, constat: EXACT }];
    rendre(doublure({ receptions: [{ ...EN_COURS, etat: "ATTESTEE", attestee: ACTE, articles }] }), "approvisionnement.recevoir");

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Articles" }));

    // Assert
    const section = within(screen.getByRole("region", { name: "Photos de la non-conformité de Lait 2 %" }));
    expect(await section.findByRole("alert")).toHaveTextContent("Cette photo est introuvable.");
    expect(section.queryByRole("button", { name: "Joindre la photo" })).not.toBeInTheDocument();
  });

  it("atteste une livraison partielle en gardant le reliquat attendu", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(doublure(enCours(...PARTIELLE)), "approvisionnement.recevoir");
    expect(await screen.findByText("1 article n'est pas livré en entier.")).toBeInTheDocument();
    await utilisateur.click(screen.getByRole("checkbox", { name: /^Attendre le reliquat/ }));
    await utilisateur.click(screen.getByRole("checkbox", { name: "J'atteste la réception de cette commande" }));
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Attester la réception" }));

    // Assert
    expect(await screen.findByText("Réception attestée.")).toBeInTheDocument();
    expect(await screen.findByText("Reliquat attendu", { selector: ".pastille" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Recevoir la livraison suivante" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("atteste une livraison partielle en soldant la commande", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(doublure(enCours(...PARTIELLE)), "approvisionnement.recevoir");
    await utilisateur.click(await screen.findByRole("checkbox", { name: "J'atteste la réception de cette commande" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Attester la réception" }));

    // Assert
    expect(await screen.findByText("Réception attestée.")).toBeInTheDocument();
    expect(await screen.findByText("Attestée", { selector: ".pastille" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Recevoir la livraison suivante" })).not.toBeInTheDocument();
  });

  it("reçoit la livraison suivante d'un reliquat attendu : nouveau bon, articles restants, livraisons précédentes", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(doublure({ receptions: [RELIQUAT_ATTENDU] }), "approvisionnement.recevoir");
    expect(await screen.findByText("Reliquat attendu : le reste de la commande sera livré plus tard.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.click(screen.getByRole("button", { name: "Recevoir la livraison suivante" }));
    expect(screen.getByText("Livraison 2 : saisissez le bon de la livraison du reliquat.")).toBeInTheDocument();
    await utilisateur.type(screen.getByLabelText("Numéro du bon de livraison"), "BL-88990");
    await utilisateur.type(screen.getByLabelText("Jour de la livraison"), "2026-12-09");
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Recevoir cette livraison" }));

    // Assert
    expect(await screen.findByText("Réception commencée.")).toBeInTheDocument();
    expect(await screen.findByText("Livraison 2")).toBeInTheDocument();
    expect(screen.getByText("Article 1 sur 1")).toBeInTheDocument();
    expect(screen.getByText("Commandé à l'origine : 1")).toBeInTheDocument();
    await utilisateur.click(screen.getByRole("button", { name: "Bon de livraison" }));
    expect(screen.getByRole("heading", { level: 3, name: "Livraisons précédentes" })).toBeInTheDocument();
    expect(screen.getByText("Livraison 1 : bon BL-88412, livrée le 7 décembre 2026")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("exige le motif du solde, puis solde le reliquat et ferme la commande", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(doublure({ receptions: [RELIQUAT_ATTENDU] }), "approvisionnement.recevoir");
    await utilisateur.click(await screen.findByRole("button", { name: "Solder le reliquat" }));
    const modale = within(screen.getByRole("dialog", { name: "Solder le reliquat" }));
    await utilisateur.click(modale.getByRole("button", { name: "Solder le reliquat" }));
    expect(modale.getByText("Saisissez le motif du solde, de 1 à 500 caractères.")).toBeInTheDocument();
    expect(modale.queryByRole("alert")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(modale.getByLabelText("Motif du solde"), "Rupture chez le fournisseur");

    // Act
    await utilisateur.click(modale.getByRole("button", { name: "Solder le reliquat" }));

    // Assert
    expect(await screen.findByText("Reliquat soldé : la commande est close.")).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(await screen.findByText("Reliquat soldé par moi le 5 décembre 2026 : Rupture chez le fournisseur")).toBeInTheDocument();
    expect(screen.getByText("Reliquat soldé", { selector: ".pastille" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Solder le reliquat" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("annonce en alerte un reliquat déjà soldé, et ferme la modale sans solder", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new DejaSolde({ commandes: [ENVOYEE], receptions: [RELIQUAT_ATTENDU] }), "approvisionnement.recevoir");
    await utilisateur.click(await screen.findByRole("button", { name: "Solder le reliquat" }));
    const modale = within(screen.getByRole("dialog", { name: "Solder le reliquat" }));
    await utilisateur.type(modale.getByLabelText("Motif du solde"), "Rupture");
    await utilisateur.click(modale.getByRole("button", { name: "Solder le reliquat" }));
    expect(await modale.findByRole("alert")).toHaveTextContent("Aucun reliquat n'est attendu pour cette commande.");

    // Act
    await utilisateur.click(modale.getByRole("button", { name: "Fermer" }));

    // Assert
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(screen.queryByText("Reliquat soldé : la commande est close.")).not.toBeInTheDocument();
  });

  it("présente en lecture seule une deuxième livraison au reliquat attendu, lieu choisi sans son nom", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const articles = [{ ...ARTICLE_LAIT, commandee: 0.5, commandeeInitiale: 1, restante: 0.25,
      constat: { ...PARTIEL, quantiteLivree: 0.25, quantiteAcceptee: 0.25, lieuStockageId: "l-chambre" } }];
    const reception: Reception = { ...RELIQUAT_ATTENDU, rang: 2, articles,
      livraisonsPrecedentes: [{ rang: 1, numeroBonLivraison: "BL-88400", livreeLe: "2026-12-05", attestee: ACTE }] };
    const { container } = rendre(doublure({ receptions: [reception] }));
    expect(await screen.findByText("Livraison 2")).toBeInTheDocument();
    expect(screen.getByText("Reliquat attendu : le reste de la commande sera livré plus tard.")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Recevoir la livraison suivante" })).not.toBeInTheDocument();

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Articles" }));

    // Assert
    expect(screen.getByText("Commandé à l'origine : 1")).toBeInTheDocument();
    expect(screen.getByText("Reste à livrer : 0,25 × caisses de 16 L")).toBeInTheDocument();
    expect(screen.getByText("Rangé à : lieu de stockage choisi")).toBeInTheDocument();
    await utilisateur.click(screen.getByRole("button", { name: "Bon de livraison" }));
    expect(screen.getByText("Livraison 1 : bon BL-88400, livrée le 5 décembre 2026")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Recevoir cette livraison" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });
});
