import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ControlePrixMemoire, type DonneesControlePrix } from "../../../test/ControlePrixMemoire";
import { contenuControlePrix, DETAIL_ACCEPTEE_EN_PARTIE, DETAIL_EMISE, permissionsControle, REFERENCES_CONTROLE } from "../../../test/donneesControlePrix";
import { rendreRoute } from "../../../test/rendu";

const TOUT = ["finance.controle.lire", "finance.controle.saisir", "finance.controle.emettre", "finance.parametrer"];
const CHEMIN = "/finances/prix-factures?semaine=2026-W48";
const PANNE = new ErreurApi(503, "commun.service-indisponible");

type Utilisateur = ReturnType<typeof userEvent.setup>;

function rendre(donnees: DonneesControlePrix = contenuControlePrix(), permissions: readonly string[] = TOUT, chemin = CHEMIN) {
  const controlePrix = new ControlePrixMemoire(donnees);
  return { controlePrix, ...rendreRoute(chemin, { controlePrix, configuration: permissionsControle(...permissions) }) };
}

async function ongletDemandes(utilisateur: Utilisateur): Promise<HTMLElement> {
  await utilisateur.click(await screen.findByRole("tab", { name: "Demandes" }));
  return screen.findByRole("tabpanel", { name: "Demandes" });
}

async function ouvrirDemande(utilisateur: Utilisateur, numero: string): Promise<HTMLElement> {
  const panneau = await ongletDemandes(utilisateur);
  await utilisateur.click(await within(panneau).findByRole("button", { name: `Ouvrir ${numero}` }));
  return screen.findByRole("dialog", { name: `Demande ${numero}` });
}

describe("PagePrixFactures — contrôle de la semaine (EF-43)", () => {
  it("présente les indicateurs et chaque ligne avec son écart signé et sa suite", async () => {
    // Act
    const { container } = rendre();

    // Assert
    const tableau = await screen.findByRole("table");
    expect(screen.getByRole("heading", { level: 1, name: "Contrôle des prix facturés" })).toBeInTheDocument();
    expect(screen.getByText("Semaine du 23 novembre 2026 au 29 novembre 2026")).toBeInTheDocument();
    const indicateurs = screen.getByRole("list", { name: "Indicateurs de la semaine" });
    expect(indicateurs).toHaveTextContent("Factures contrôlées5");
    expect(indicateurs).toHaveTextContent("Lignes en écart4Seuil : 1 % ou 5,00 $");
    expect(indicateurs).toHaveTextContent("128,60 $");
    const saumon = within(tableau).getByRole("row", { name: /^F-77812 Distribution Boréal Saumon frais/ });
    expect(saumon).toHaveTextContent("19,80 $Contrat");
    expect(within(saumon).getByText("plus 48,00 $")).toBeInTheDocument();
    expect(within(saumon).getByRole("button", { name: "Demander un crédit — facture F-77812, Saumon frais" })).toBeInTheDocument();
    expect(tableau).toHaveTextContent("CR-2026-0001 · Émise");
    expect(tableau).toHaveTextContent("Sous le seuil");
    expect(tableau).toHaveTextContent("moins 4,50 $");
    expect(tableau).toHaveTextContent("Livré 20, facturé 40");
    expect(tableau).toHaveTextContent("Réception non attestée");
    expect(tableau).toHaveTextContent("Aucun prix convenu");
    expect(tableau).toHaveTextContent("Conforme");
    expect(within(tableau).getByRole("button", { name: "Demander une charge — facture F-77870, Œufs" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("filtre par fournisseur et par écarts, et parcourt les semaines dans l'adresse", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { controlePrix, routeur } = rendre();
    await screen.findByRole("table");
    await utilisateur.selectOptions(screen.getByLabelText("Fournisseur"), "Boucherie Nordique");
    await utilisateur.click(screen.getByRole("checkbox", { name: "Écarts seulement" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Semaine suivante" }));

    // Assert
    expect(await screen.findByLabelText("Semaine")).toHaveValue("2026-W49");
    expect(routeur.state.location.search).toBe("?semaine=2026-W49&fournisseur=nordique&ecarts=1");
    expect(controlePrix.lectures.at(-1)?.filtres).toEqual({ semaine: "2026-W49", fournisseurId: "nordique", ecartsSeulement: true });
    expect(await screen.findByText("Laitue romaine")).toBeInTheDocument();
    await utilisateur.click(screen.getByRole("button", { name: "Semaine précédente" }));
    expect(await screen.findByLabelText("Semaine")).toHaveValue("2026-W48");
  });

  it("applique une semaine tapée bien formée et signale une semaine mal formée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { controlePrix } = rendre();
    const semaine = await screen.findByLabelText("Semaine");
    await utilisateur.clear(semaine);

    // Act
    await utilisateur.type(semaine, "2026-W47");

    // Assert
    expect(controlePrix.lectures.at(-1)?.filtres.semaine).toBe("2026-W47");
    await utilisateur.type(semaine, "x");
    expect(semaine).toHaveAttribute("aria-invalid", "true");
    expect(screen.getByText("Semaine mal formée : la précédente reste affichée.")).toBeInTheDocument();
  });

  it("prend la semaine du jour sans semaine dans l'adresse et dit qu'aucune facture n'est contrôlée", async () => {
    // Act
    const { controlePrix } = rendre({ references: REFERENCES_CONTROLE }, TOUT, "/finances/prix-factures");

    // Assert
    expect(await screen.findByText("Aucune facture pour cette semaine.")).toBeInTheDocument();
    expect(controlePrix.lectures[0]?.filtres.semaine).toBe("2026-W48");
  });

  it("dit qu'aucun écart n'est à traiter quand les factures sont conformes", async () => {
    // Arrange
    const conformes = contenuControlePrix().lignes?.filter((ligne) => ligne.statut === "CONFORME") ?? [];

    // Act
    rendre({ ...contenuControlePrix(), lignes: conformes }, TOUT, `${CHEMIN}&ecarts=1`);

    // Assert
    expect(await screen.findByText("Aucun écart cette semaine.")).toBeInTheDocument();
  });

  it("annonce des références en panne", async () => {
    // Act
    rendre({ panneReferences: PANNE });

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
    expect(screen.queryByRole("tab")).not.toBeInTheDocument();
  });

  it("annonce un contrôle en panne", async () => {
    // Act
    rendre({ ...contenuControlePrix(), panneControle: PANNE });

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });

  it("laisse le fournisseur en lecture seule, sans saisie ni demande", async () => {
    // Act
    rendre({ ...contenuControlePrix(), references: { ...REFERENCES_CONTROLE, perimetre: "FOURNISSEUR" } }, ["finance.controle.lire",
      "finance.controle.saisir"]);

    // Assert
    const tableau = await screen.findByRole("table");
    expect(within(tableau).queryByRole("button")).not.toBeInTheDocument();
    expect(tableau).toHaveTextContent("En écart");
    expect(screen.queryByRole("button", { name: "Saisir une facture" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Paramètres de contrôle" })).not.toBeInTheDocument();
  });
});

describe("PagePrixFactures — demandes de crédit et de charge", () => {
  it("prépare un crédit motivé pour une ligne en écart et l'annonce", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { controlePrix } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Demander un crédit — facture F-77812, Saumon frais" }));
    const modale = await screen.findByRole("dialog", { name: "Demander un crédit — F-77812, Saumon frais" });
    expect(modale).toHaveTextContent("Montant proposé : 48,00 $");
    expect(modale).toHaveTextContent("Source du prixContrat");
    await utilisateur.click(within(modale).getByRole("button", { name: "Préparer la demande" }));
    expect(await within(modale).findByText("Saisissez un motif de 1 à 500 caractères")).toBeInTheDocument();
    expect(await violations(modale)).toEqual([]);
    await utilisateur.type(within(modale).getByLabelText("Motif"), "Prix au-dessus du contrat");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Préparer la demande" }));

    // Assert
    expect(await screen.findByText("Demande CR-2026-0002 préparée : émettez-la depuis l'onglet « Demandes ».")).toBeInTheDocument();
    expect(controlePrix.preparations).toEqual([{ factureId: "f1", denreeIds: ["saumon"], motif: "Prix au-dessus du contrat" }]);
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("intitule « charge » la demande d'une sous-facturation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Demander une charge — facture F-77870, Œufs" }));

    // Assert
    expect(await screen.findByRole("dialog", { name: "Demander une charge — F-77870, Œufs" })).toHaveTextContent("Écart de prix−30,00 $moins 30,00 $");
  });

  it("liste les demandes, filtre par état et dit qu'il n'y en a aucune", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    const panneau = await ongletDemandes(utilisateur);
    const tableau = await within(panneau).findByRole("table");
    expect(tableau).toHaveTextContent("CR-2026-0001CréditDistribution BoréalF-7781227,00 $Émise");
    expect(tableau).toHaveTextContent("CH-2026-0001Charge");

    // Act
    await utilisateur.selectOptions(within(panneau).getByLabelText("État"), "Réglée");

    // Assert
    expect(await within(panneau).findByText("Aucune demande.")).toBeInTheDocument();
  });

  it("annonce une liste de demandes en panne", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ ...contenuControlePrix(), panneDemandes: PANNE });

    // Act
    const panneau = await ongletDemandes(utilisateur);

    // Assert
    expect(await within(panneau).findByRole("alert")).toBeInTheDocument();
  });

  it("émet un brouillon sur la version lue", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { controlePrix } = rendre();
    const modale = await ouvrirDemande(utilisateur, "CH-2026-0001");
    expect(await within(modale).findAllByText("Aucun prix convenu", { selector: "dd" })).toHaveLength(2);
    expect(modale).toHaveTextContent("Quantité reçueRéception non attestée");
    expect(await violations(modale)).toEqual([]);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Émettre la demande" }));

    // Assert
    expect(await screen.findByText("Demande CH-2026-0001 émise.")).toBeInTheDocument();
    expect(controlePrix.transitions).toEqual([{ id: "d2", acte: "emettre", version: 0 }]);
  });

  it("refuse une émission par la préparatrice au-delà du seuil", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ ...contenuControlePrix(), refusTransition: new ErreurApi(409, "finance.demande.emission-par-l-auteur") });
    const modale = await ouvrirDemande(utilisateur, "CH-2026-0001");

    // Act
    await utilisateur.click(await within(modale).findByRole("button", { name: "Émettre la demande" }));

    // Assert
    expect(await within(modale).findByText(/une autre personne que celle qui a préparé la demande l'émet/)).toBeInTheDocument();
  });

  it("exige le motif d'un refus du fournisseur, puis consigne une acceptation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { controlePrix } = rendre();
    const modale = await ouvrirDemande(utilisateur, "CR-2026-0001");
    expect(await within(modale).findByText(/Émise par conseiller-b le/)).toBeInTheDocument();
    await utilisateur.click(within(modale).getByRole("button", { name: "Refusée" }));
    expect(await within(modale).findByText("Saisissez un motif de 1 à 500 caractères")).toBeInTheDocument();
    expect(within(modale).getByLabelText("Motif du refus")).toHaveAttribute("aria-invalid", "true");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Acceptée" }));

    // Assert
    expect(await screen.findByText("Réponse du fournisseur consignée pour CR-2026-0001.")).toBeInTheDocument();
    expect(controlePrix.transitions).toEqual([{ id: "d1", acte: "repondre", version: 1, reponse: { acceptee: true, motif: "" } }]);
  });

  it("consigne une acceptation partielle avec le montant accepté", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { controlePrix, container } = rendre();
    const modale = await ouvrirDemande(utilisateur, "CR-2026-0001");
    await utilisateur.type(await within(modale).findByLabelText("Montant accepté (facultatif)"), "20");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Acceptée" }));

    // Assert
    expect(await screen.findByText("Réponse du fournisseur consignée pour CR-2026-0001.")).toBeInTheDocument();
    expect(controlePrix.transitions).toEqual([{ id: "d1", acte: "repondre", version: 1,
      reponse: { acceptee: true, motif: "", montantAccepte: "20" } }]);
    expect(await violations(container)).toEqual([]);
  });

  it("transmet au serveur, pour qu'il le refuse, un montant accepté saisi avant de refuser la demande", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { controlePrix } = rendre();
    const modale = await ouvrirDemande(utilisateur, "CR-2026-0001");
    await utilisateur.type(await within(modale).findByLabelText("Montant accepté (facultatif)"), "20");
    await utilisateur.type(within(modale).getByLabelText("Motif du refus"), "Non");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Refusée" }));

    // Assert
    await vi.waitFor(() => expect(controlePrix.transitions).toEqual([{ id: "d1", acte: "repondre", version: 1,
      reponse: { acceptee: false, motif: "Non", montantAccepte: "20" } }]));
  });

  it("relie au champ le refus d'un montant accepté invalide", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ ...contenuControlePrix(), refusTransition: new ErreurApi(400, "commun.validation.invalide",
      [{ champ: "montantAccepte", code: "finance.demande.montant-accepte-invalide" }]) });
    const modale = await ouvrirDemande(utilisateur, "CR-2026-0001");
    await utilisateur.type(await within(modale).findByLabelText("Montant accepté (facultatif)"), "99");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Acceptée" }));

    // Assert
    expect(await within(modale).findByText(/Saisissez un montant accepté positif/)).toBeInTheDocument();
    expect(within(modale).getByLabelText("Montant accepté (facultatif)")).toHaveAttribute("aria-invalid", "true");
  });

  it("montre le montant accepté d'une demande acceptée en partie", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const donnees = contenuControlePrix();
    rendre({ ...donnees, details: [DETAIL_EMISE, DETAIL_ACCEPTEE_EN_PARTIE] });

    // Act
    const modale = await ouvrirDemande(utilisateur, "CR-2026-0002");

    // Assert
    expect(await within(modale).findByText("Montant accepté")).toBeInTheDocument();
    expect(within(modale).getByText("Montant accepté").nextElementSibling).toHaveTextContent("20,00 $");
  });

  it("consigne un refus motivé du fournisseur", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { controlePrix } = rendre();
    const modale = await ouvrirDemande(utilisateur, "CR-2026-0001");
    await utilisateur.type(await within(modale).findByLabelText("Motif du refus"), "Prix révisé");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Refusée" }));

    // Assert
    expect(await screen.findByText("Réponse du fournisseur consignée pour CR-2026-0001.")).toBeInTheDocument();
    expect(controlePrix.transitions).toEqual([{ id: "d1", acte: "repondre", version: 1, reponse: { acceptee: false, motif: "Prix révisé" } }]);
  });

  it("annonce le refus de champ d'un règlement", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ ...contenuControlePrix(), refusTransition: new ErreurApi(400, "commun.validation.invalide",
      [{ champ: "lignes", code: "finance.demande.lignes-invalides" }]) });
    const modale = await ouvrirDemande(utilisateur, "CR-2026-0002");

    // Act
    await utilisateur.click(await within(modale).findByRole("button", { name: "Constater le règlement" }));

    // Assert
    expect(await within(modale).findByText("Choisissez des lignes en écart de cette facture")).toBeInTheDocument();
  });

  it("constate le règlement d'une demande acceptée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { controlePrix } = rendre();
    const modale = await ouvrirDemande(utilisateur, "CR-2026-0002");

    // Act
    await utilisateur.click(await within(modale).findByRole("button", { name: "Constater le règlement" }));

    // Assert
    expect(await screen.findByText("Règlement de CR-2026-0002 constaté.")).toBeInTheDocument();
    expect(controlePrix.transitions).toEqual([{ id: "d3", acte: "regler", version: 2 }]);
  });

  it("montre le motif d'un refus sans aucune action, et une demande introuvable", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const donnees = contenuControlePrix();
    const refusee = donnees.details?.[3]?.demande;
    rendre({ ...donnees, demandes: [...(donnees.demandes ?? []), ...(refusee === undefined ? [] : [refusee]),
      { ...donnees.demandes?.[0], id: "perdue", numero: "CR-2026-0099" } as never] });

    // Act
    const modale = await ouvrirDemande(utilisateur, "CR-2026-0003");

    // Assert
    expect(await within(modale).findByText("Prix révisé au contrat")).toBeInTheDocument();
    expect(within(modale).queryByRole("button", { name: /Émettre|Constater|Acceptée/ })).not.toBeInTheDocument();
    await utilisateur.click(within(modale).getByRole("button", { name: "Fermer" }));
    const perdue = await ouvrirDemande(utilisateur, "CR-2026-0099").catch(() => screen.findByRole("dialog"));
    expect(await within(perdue).findByRole("alert")).toBeInTheDocument();
  });

  it("n'offre en lecture ni émission ni réponse", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(contenuControlePrix(), ["finance.controle.lire"]);

    // Act
    const modale = await ouvrirDemande(utilisateur, "CH-2026-0001");

    // Assert
    expect(await within(modale).findByText("Motif")).toBeInTheDocument();
    expect(within(modale).queryByRole("button", { name: "Émettre la demande" })).not.toBeInTheDocument();
  });
});

describe("PagePrixFactures — saisie d'une facture et paramètres", () => {
  it("exporte en CSV le contrôle filtré de la semaine", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { controlePrix } = rendre(contenuControlePrix(), ["finance.controle.lire"], `${CHEMIN}&ecarts=1`);
    await screen.findByRole("table");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Exporter (CSV)" }));

    // Assert
    await expect.poll(() => controlePrix.exports).toEqual([{ semaine: "2026-W48", fournisseurId: "", ecartsSeulement: true }]);
  });

  it("annonce un export en panne", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ ...contenuControlePrix(), panneExport: PANNE });
    await screen.findByRole("table");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Exporter (CSV)" }));

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });

  it("joint une pièce PDF à une demande ouverte, la liste et la télécharge", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { controlePrix } = rendre();
    const modale = await ouvrirDemande(utilisateur, "CR-2026-0001");
    expect(await within(modale).findByText("Aucune pièce jointe.")).toBeInTheDocument();
    expect(within(modale).getByLabelText("Fichier à joindre")).toHaveAccessibleDescription(/au plus 5 pièces/u);
    await utilisateur.upload(within(modale).getByLabelText("Fichier à joindre"),
      new File(["%PDF-1.7"], "bon-de-livraison.pdf", { type: "application/pdf" }));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Joindre la pièce" }));

    // Assert
    const telecharger = await within(modale).findByRole("button", { name: "Télécharger bon-de-livraison.pdf" });
    expect(controlePrix.jointes).toEqual([{ demandeId: "d1", nom: "bon-de-livraison.pdf" }]);
    await utilisateur.click(telecharger);
    await expect.poll(() => controlePrix.telechargees).toEqual(["d1/jointe-0"]);
    expect(await violations(modale)).toEqual([]);
  });

  it("exige un fichier, relie au champ le refus du serveur et ferme l'ajout d'une demande refusée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const donnees = contenuControlePrix();
    const refusee = donnees.details?.[3]?.demande;
    rendre({ ...donnees, refusPiece: new ErreurApi(400, "commun.validation.invalide", [{ champ: "fichier", code: "finance.piece-jointe.contenu-actif" }]),
      demandes: [...(donnees.demandes ?? []), ...(refusee === undefined ? [] : [refusee])] });
    const modale = await ouvrirDemande(utilisateur, "CR-2026-0001");
    await utilisateur.click(await within(modale).findByRole("button", { name: "Joindre la pièce" }));
    expect(await within(modale).findByText("Choisissez un fichier à joindre")).toBeInTheDocument();
    await utilisateur.upload(within(modale).getByLabelText("Fichier à joindre"), new File(["%PDF-"], "actif.pdf", { type: "application/pdf" }));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Joindre la pièce" }));

    // Assert
    expect(await within(modale).findByText(/contient du contenu actif/u)).toBeInTheDocument();
    expect(within(modale).getByLabelText("Fichier à joindre")).toHaveAttribute("aria-invalid", "true");
    await utilisateur.click(within(modale).getByRole("button", { name: "Fermer" }));
    const close = await ouvrirDemande(utilisateur, "CR-2026-0003");
    expect(await within(close).findByText("Aucune pièce jointe.")).toBeInTheDocument();
    expect(within(close).queryByLabelText("Fichier à joindre")).not.toBeInTheDocument();
  });

  it("charge la commande, préremplit les lignes et enregistre la facture", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { controlePrix } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Saisir une facture" }));
    const modale = await screen.findByRole("dialog", { name: "Saisir une facture fournisseur" });
    await utilisateur.type(within(modale).getByLabelText("Numéro de commande"), "C-2026-0003");
    await utilisateur.click(within(modale).getByRole("button", { name: "Charger la commande" }));
    expect(await within(modale).findByLabelText("Quantité facturée — Poitrine de poulet")).toHaveValue("2");
    expect(within(modale).getByLabelText("Prix unitaire facturé — Lait 2 %")).toHaveValue("21.4");
    expect(within(modale).getByLabelText("Devise")).toHaveValue("CAD");
    expect(modale).toHaveTextContent("Commandé : 1 ; reçu : non attesté.");
    expect(await violations(modale)).toEqual([]);
    await utilisateur.type(within(modale).getByLabelText("Numéro de facture"), "F-2026-0002");
    await utilisateur.clear(within(modale).getByLabelText("Prix unitaire facturé — Poitrine de poulet"));
    await utilisateur.type(within(modale).getByLabelText("Prix unitaire facturé — Poitrine de poulet"), "92");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer la facture" }));

    // Assert
    expect(await screen.findByText("Facture F-2026-0002 enregistrée.")).toBeInTheDocument();
    expect(controlePrix.factures).toEqual([{ numero: "F-2026-0002", dateFacture: "", commandeNumero: "C-2026-0003", devise: "CAD",
      lignes: [{ denreeId: "poulet", quantiteFacturee: "2", prixFacture: "92" }, { denreeId: "lait", quantiteFacturee: "1", prixFacture: "21.4" }] }]);
  });

  it("relie les refus aux champs de la facture et annonce une commande introuvable", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const refus = new ErreurApi(400, "commun.validation.invalide", [{ champ: "dateFacture", code: "finance.facture.date-invalide" },
      { champ: "lignes[0].prixFacture", code: "finance.facture.prix-invalide" }, { champ: "lignes", code: "finance.facture.lignes-invalides" }]);
    rendre({ ...contenuControlePrix(), refusFacture: refus, commandes: [{ ...contenuControlePrix().commandes?.[0], receptionAttestee: false } as never] });
    await utilisateur.click(await screen.findByRole("button", { name: "Saisir une facture" }));
    const modale = await screen.findByRole("dialog", { name: "Saisir une facture fournisseur" });
    await utilisateur.type(within(modale).getByLabelText("Numéro de commande"), "C-2026-9999");
    await utilisateur.click(within(modale).getByRole("button", { name: "Charger la commande" }));
    expect(await within(modale).findByText("Commande introuvable ou hors de votre portée")).toBeInTheDocument();
    await utilisateur.clear(within(modale).getByLabelText("Numéro de commande"));
    await utilisateur.type(within(modale).getByLabelText("Numéro de commande"), "C-2026-0003");
    await utilisateur.click(within(modale).getByRole("button", { name: "Charger la commande" }));
    expect(await within(modale).findByText(/Réception non attestée : la facture sera enregistrée/)).toBeInTheDocument();

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer la facture" }));

    // Assert
    expect(await within(modale).findByText("Saisissez la date de la facture")).toBeInTheDocument();
    expect(within(modale).getByLabelText("Prix unitaire facturé — Poitrine de poulet")).toHaveAccessibleDescription(
      "Saisissez un prix unitaire facturé positif, d'au plus 4 décimales");
    expect(within(modale).getByText("Facturez de 1 à 200 articles de la commande, une fois chacun")).toBeInTheDocument();
  });

  it("remplace les tolérances sur la version lue et relie un refus au champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { controlePrix } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres de contrôle" }));
    const modale = await screen.findByRole("dialog", { name: "Paramètres du contrôle des prix" });
    const seuil = await within(modale).findByLabelText("Seuil de double contrôle ($)");
    expect(seuil).toHaveValue("");
    await utilisateur.type(seuil, "1000");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer" }));

    // Assert
    expect(controlePrix.parametres).toEqual([{ saisie: { tolerancePourcentage: "1", toleranceMontant: "5", seuilDoubleControle: "1000",
      reponseDemandes: "LES_DEUX" }, version: 1 }]);
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("relie au champ un refus de tolérance et présente un seuil enregistré", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const refus = new ErreurApi(400, "commun.validation.invalide", [{ champ: "tolerancePourcentage", code: "finance.controle.tolerance-invalide" }]);
    rendre({ ...contenuControlePrix(), refusParametres: refus, parametres: { tolerancePourcentage: 1, toleranceMontant: 5, seuilDoubleControle: 1000,
      reponseDemandes: "LES_DEUX", version: 2 } });
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres de contrôle" }));
    const modale = await screen.findByRole("dialog", { name: "Paramètres du contrôle des prix" });
    expect(await within(modale).findByLabelText("Seuil de double contrôle ($)")).toHaveValue("1000");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer" }));

    // Assert
    expect(await within(modale).findByText(/Saisissez une tolérance de 0 à 100 %/)).toBeInTheDocument();
    expect(within(modale).queryByRole("alert")).not.toBeInTheDocument();
  });

  it("annonce une lecture des paramètres en panne", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ ...contenuControlePrix(), panneParametres: PANNE });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres de contrôle" }));

    // Assert
    expect(await within(await screen.findByRole("dialog")).findByRole("alert")).toBeInTheDocument();
  });

  it("refuse sur place un fichier vide, sans rien envoyer", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { controlePrix } = rendre();
    const modale = await ouvrirDemande(utilisateur, "CR-2026-0001");
    await utilisateur.upload(await within(modale).findByLabelText("Fichier à joindre"), new File([], "vide.pdf", { type: "application/pdf" }));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Joindre la pièce" }));

    // Assert
    expect(await within(modale).findByText("Joignez un fichier de 1 octet à 5 Mo")).toBeInTheDocument();
    expect(controlePrix.jointes).toEqual([]);
  });

  it("relie au champ le refus du nom de fichier, écrit une seule fois", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ ...contenuControlePrix(),
      refusPiece: new ErreurApi(400, "commun.validation.invalide", [{ champ: "nom", code: "finance.piece-jointe.nom-invalide" }]) });
    const modale = await ouvrirDemande(utilisateur, "CR-2026-0001");
    await utilisateur.upload(await within(modale).findByLabelText("Fichier à joindre"), new File(["%PDF-"], "nom.pdf", { type: "application/pdf" }));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Joindre la pièce" }));

    // Assert
    expect(await within(modale).findAllByText(/Le nom du fichier doit compter de 1 à 120 caractères/u)).toHaveLength(1);
    expect(within(modale).getByLabelText("Fichier à joindre")).toHaveAccessibleDescription(/Le nom du fichier doit compter/u);
  });

  it("annonce des pièces illisibles sans proposer d'en joindre", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ ...contenuControlePrix(), pannePieces: PANNE });

    // Act
    const modale = await ouvrirDemande(utilisateur, "CR-2026-0001");

    // Assert
    expect(await within(modale).findByRole("alert")).toBeInTheDocument();
    expect(within(modale).queryByLabelText("Fichier à joindre")).not.toBeInTheDocument();
  });

  it("annonce un téléchargement échoué et garde la pièce dans la liste", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ ...contenuControlePrix(), panneTelechargement: PANNE, pieces: { d1: [{ id: "p1", nom: "bon.pdf", typeMedia: "application/pdf",
      taille: 2048, empreinte: "0".repeat(64), deposeePar: "essai", deposeeLe: "2026-12-15T14:00:00Z" }] } });
    const modale = await ouvrirDemande(utilisateur, "CR-2026-0001");

    // Act
    await utilisateur.click(await within(modale).findByRole("button", { name: "Télécharger bon.pdf" }));

    // Assert
    expect(await within(modale).findByRole("alert")).toBeInTheDocument();
    expect(within(modale).getByRole("button", { name: "Télécharger bon.pdf" })).toBeEnabled();
  });

  it("retient les deux canaux de réponse si la page soumet un choix inconnu", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { controlePrix } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Paramètres de contrôle" }));
    const modale = await screen.findByRole("dialog", { name: "Paramètres du contrôle des prix" });
    const choix = await within(modale).findByRole<HTMLSelectElement>("combobox");
    choix.append(new Option("Inconnu", "INCONNU"));
    choix.value = "INCONNU";

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer" }));

    // Assert
    expect(controlePrix.parametres.map(({ saisie }) => saisie.reponseDemandes)).toEqual(["LES_DEUX"]);
  });
});
