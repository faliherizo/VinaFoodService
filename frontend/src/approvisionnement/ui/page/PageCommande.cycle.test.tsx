import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import type { Commande } from "../../domaine/modele/Commande";
import { violations } from "../../../test/accessibilite";
import { ApprovisionnementMemoire, type ContenuApprovisionnement } from "../../../test/ApprovisionnementMemoire";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { A_RECEVOIR, ENVOYEE, NORD } from "../../../test/donneesApprovisionnement";
import { rendreRoute } from "../../../test/rendu";

const ACTE = { par: "Sam Tremblay", le: "2026-12-06T15:00:00Z" };
const EN_ECHEC: Commande = { ...ENVOYEE, statut: "ENVOI_EN_ECHEC",
  echecsEnvoi: [{ canal: "COURRIEL", le: ACTE.le }, { canal: "API", le: ACTE.le }] };
const AMENDEE: Commande = { ...ENVOYEE, etat: "CONFIRMEE", statut: "CONFIRMEE", avenant: 1,
  confirmation: { origine: "FOURNISSEUR", ...ACTE },
  avenants: [{ numero: 1, motif: "Moins de lait", ...ACTE, lignes: [{ denreeId: "d-lait", denree: "Lait 2 %", avant: 2, apres: 1 },
    { denreeId: "d-x", denree: "", avant: 1, apres: 0 }] }] };
const ANNULEE: Commande = { ...ENVOYEE, etat: "ANNULEE", statut: "ANNULEE", annulation: { motif: "Camp fermé", ...ACTE } };

function avec(...permissions: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "approvisionnement.lire", ...permissions];
  return configuration;
}

function doublure(commande: Commande, contenu: ContenuApprovisionnement = {}): ApprovisionnementMemoire {
  return new ApprovisionnementMemoire({ sites: [NORD], commandes: [commande], ...contenu });
}

function rendre(commande: Commande, approvisionnement: ApprovisionnementMemoire, ...permissions: readonly string[]) {
  return rendreRoute(`/approvisionnement/commandes/${commande.id}`, { approvisionnement, configuration: avec(...permissions) });
}

describe("PageCommande — cycle de vie (VF-92)", () => {
  it("confirme la réception du bon par le fournisseur, consignée par la personne connectée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(ENVOYEE, doublure(ENVOYEE), "approvisionnement.valider");

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Confirmer la réception du bon par le fournisseur" }));

    // Assert
    expect(await screen.findByText(/Réception du bon confirmée par le fournisseur, consignée par moi le/)).toBeInTheDocument();
    expect(screen.getByText("Confirmée")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Confirmer la réception du bon par le fournisseur" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("n'offre aucune action du cycle sans la permission de valider", async () => {
    // Act
    rendre(EN_ECHEC, doublure(EN_ECHEC));

    // Assert
    expect(await screen.findByRole("heading", { name: "Envoi en échec" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /Renvoyer/ })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Établir un avenant" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Annuler la commande" })).not.toBeInTheDocument();
  });

  it("annonce l'envoi en échec par canal et renvoie le bon", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(EN_ECHEC, doublure(EN_ECHEC), "approvisionnement.valider");
    const bandeau = (await screen.findByRole("heading", { name: "Envoi en échec" })).closest("section");
    expect(bandeau).toHaveTextContent(/Courriel : en échec depuis le .*API du fournisseur : en échec depuis le/);
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Renvoyer le bon C-2026-0002" }));

    // Assert
    expect(await screen.findByText("Envoyée")).toBeInTheDocument();
    expect(screen.queryByRole("heading", { name: "Envoi en échec" })).not.toBeInTheDocument();
  });

  it("annule la commande avec un motif, vérifié avant l'envoi, puis l'écrit sous l'en-tête", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(ENVOYEE, doublure(ENVOYEE), "approvisionnement.valider");
    await utilisateur.click(await screen.findByRole("button", { name: "Annuler la commande" }));
    const modale = screen.getByRole("dialog", { name: "Annuler la commande C-2026-0002" });
    await utilisateur.click(within(modale).getByRole("button", { name: "Annuler la commande" }));
    expect(within(modale).getByLabelText("Motif de l'annulation")).toHaveAccessibleDescription(
      "De 1 à 500 caractères. Expliquez l'annulation en 1 à 500 caractères.");
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(within(modale).getByLabelText("Motif de l'annulation"), "Camp fermé");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Annuler la commande" }));

    // Assert
    expect(await screen.findByText(/Annulée par moi le/)).toBeInTheDocument();
    expect(screen.getByText("Motif : Camp fermé")).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /Télécharger le bon/ })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Annuler la commande" })).not.toBeInTheDocument();
  });

  it("annonce le refus d'annuler une commande dont la réception est commencée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(ENVOYEE, doublure(ENVOYEE, { receptions: [{ ...A_RECEVOIR, etat: "EN_COURS" }] }), "approvisionnement.valider");
    await utilisateur.click(await screen.findByRole("button", { name: "Annuler la commande" }));
    const modale = screen.getByRole("dialog");
    await utilisateur.type(within(modale).getByLabelText("Motif de l'annulation"), "Camp fermé");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Annuler la commande" }));

    // Assert
    expect(await within(modale).findByRole("alert")).toHaveTextContent(
      "La réception de cette commande est commencée : soldez le reliquat à la réception.");
  });

  it("établit un avenant sur les seules quantités changées, puis montre son historique", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(ENVOYEE, doublure(ENVOYEE), "approvisionnement.valider");
    await utilisateur.click(await screen.findByRole("button", { name: "Établir un avenant" }));
    const modale = screen.getByRole("dialog", { name: "Établir un avenant à la commande C-2026-0002" });
    const lait = within(modale).getByLabelText("Nouvelle quantité de Lait 2 %");
    expect(lait).toHaveAccessibleDescription("En vigueur : 1 (caisses de 16 L)");
    await utilisateur.clear(lait);
    await utilisateur.type(lait, "3");
    await utilisateur.type(within(modale).getByLabelText("Motif de l'avenant"), "Plus de travailleurs");
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Établir l'avenant" }));

    // Assert
    expect(await screen.findByText("Avenant 1 en vigueur : il remplace le bon précédent.")).toBeInTheDocument();
    const historique = screen.getByRole("region", { name: "Avenants" });
    expect(within(historique).getByRole("heading", { name: "Avenant 1" })).toBeInTheDocument();
    expect(within(historique).getByText("Motif : Plus de travailleurs")).toBeInTheDocument();
    expect(within(historique).getByRole("row", { name: /Lait 2 %/ })).toHaveTextContent(/13/);
    expect(await violations(container)).toEqual([]);
  });

  it.each([
    { cas: "une quantité invalide", quantite: "abc", motif: "Plus", message: "Saisissez une quantité de 0 à 99 999" },
    { cas: "un motif vide", quantite: "3", motif: "   ", message: "Expliquez l'avenant en 1 à 500 caractères." },
    { cas: "aucun changement", quantite: "1", motif: "Rien", message: "Changez au moins une quantité." },
  ])("refuse un avenant avec $cas, en disant quoi corriger", async ({ quantite, motif, message }) => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(ENVOYEE, doublure(ENVOYEE), "approvisionnement.valider");
    await utilisateur.click(await screen.findByRole("button", { name: "Établir un avenant" }));
    const modale = screen.getByRole("dialog");
    const lait = within(modale).getByLabelText("Nouvelle quantité de Lait 2 %");
    await utilisateur.clear(lait);
    await utilisateur.type(lait, quantite);
    await utilisateur.type(within(modale).getByLabelText("Motif de l'avenant"), motif);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Établir l'avenant" }));

    // Assert
    expect(await within(modale).findByText(message, { exact: false })).toBeInTheDocument();
  });

  it("signale sur chaque quantité une saisie invalide de l'avenant, sans rien envoyer", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const approvisionnement = doublure(ENVOYEE);
    const { container } = rendre(ENVOYEE, approvisionnement, "approvisionnement.valider");
    await utilisateur.click(await screen.findByRole("button", { name: "Établir un avenant" }));
    const modale = screen.getByRole("dialog");
    const lait = within(modale).getByLabelText("Nouvelle quantité de Lait 2 %");
    await utilisateur.clear(lait);
    await utilisateur.type(lait, "-1");
    await utilisateur.type(within(modale).getByLabelText("Motif de l'avenant"), "Plus de travailleurs");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Établir l'avenant" }));

    // Assert
    expect(lait).toHaveAttribute("aria-invalid", "true");
    expect(lait).toHaveAccessibleDescription(/Saisissez une quantité de 0 à 99 999, avec au plus 3 décimales\./);
    expect(screen.getByRole("dialog")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("annonce un avenant qui viderait la commande", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(ENVOYEE, doublure(ENVOYEE), "approvisionnement.valider");
    await utilisateur.click(await screen.findByRole("button", { name: "Établir un avenant" }));
    const modale = screen.getByRole("dialog");
    await utilisateur.clear(within(modale).getByLabelText("Nouvelle quantité de Lait 2 %"));
    await utilisateur.type(within(modale).getByLabelText("Nouvelle quantité de Lait 2 %"), "0");
    await utilisateur.clear(within(modale).getByLabelText("Nouvelle quantité de Poitrine de poulet"));
    await utilisateur.type(within(modale).getByLabelText("Nouvelle quantité de Poitrine de poulet"), "0");
    await utilisateur.type(within(modale).getByLabelText("Motif de l'avenant"), "Tout retirer");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Établir l'avenant" }));

    // Assert
    expect(await within(modale).findByRole("alert")).toHaveTextContent("Toutes les quantités sont à zéro");
  });

  it("montre la confirmation du fournisseur, l'avenant en vigueur et l'historique d'une commande confirmée", async () => {
    // Act
    const { container } = rendre(AMENDEE, doublure(AMENDEE), "approvisionnement.valider");

    // Assert
    expect(await screen.findByText(/Réception du bon confirmée par le fournisseur le/)).toBeInTheDocument();
    expect(screen.getByText("Confirmée")).toBeInTheDocument();
    const historique = screen.getByRole("region", { name: "Avenants" });
    expect(within(historique).getByText("Établi par Sam Tremblay le", { exact: false })).toBeInTheDocument();
    expect(within(historique).getByRole("row", { name: /Inconnu/ })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Confirmer la réception du bon par le fournisseur" })).not.toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Établir un avenant" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("montre une commande annulée, son motif, sans action ni bon", async () => {
    // Act
    const { container } = rendre(ANNULEE, doublure(ANNULEE), "approvisionnement.valider");

    // Assert
    expect(await screen.findByText("Motif : Camp fermé")).toBeInTheDocument();
    expect(screen.getByText("Annulée")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Annuler la commande" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Établir un avenant" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });
});
