import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import type { Canal, Commande } from "../../domaine/modele/Commande";
import { violations } from "../../../test/accessibilite";
import { ApprovisionnementMemoire, type ContenuApprovisionnement } from "../../../test/ApprovisionnementMemoire";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { A_VALIDER, BROUILLON, ENVOYEE, LAIT, NORD } from "../../../test/donneesApprovisionnement";
import { rendreRoute } from "../../../test/rendu";

const UNITES = [{ id: "u-kg", code: "KG", libelles: { "fr-CA": "kg" } }, { id: "u-l", code: "L", libelles: {} }];

function avec(...permissions: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "approvisionnement.lire", ...permissions];
  return configuration;
}

function doublure(commande: Commande, contenu: ContenuApprovisionnement = {}): ApprovisionnementMemoire {
  return new ApprovisionnementMemoire({ sites: [NORD], unites: UNITES, commandes: [commande], ...contenu });
}

function chemin(commande: Commande): string {
  return `/approvisionnement/commandes/${commande.id}`;
}

/** Doublure dont la lecture du canal échoue (fournisseur hors portée). */
class CanalIllisible extends ApprovisionnementMemoire {
  override lireCanal(): Promise<Canal> {
    return Promise.reject(new ErreurApi(404, "commun.ressource.introuvable"));
  }
}

describe("PageCommande", () => {
  it("affiche l'en-tête, les indicateurs, la formule, le canal et les lignes en unité principale et en unités de commande", async () => {
    // Act
    const { container } = rendreRoute(chemin(BROUILLON), { approvisionnement: doublure(BROUILLON), configuration: avec() });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "C-2026-0001" })).toBeInTheDocument();
    expect(screen.getByText(/Distribution Nord · Camp Nord · livraison le 7 décembre 2026/)).toBeInTheDocument();
    expect(screen.getByText("Menus du 7 décembre 2026 au 13 décembre 2026")).toBeInTheDocument();
    expect(screen.getByText("Brouillon")).toBeInTheDocument();
    expect(screen.getByRole("list", { name: "Indicateurs de la commande" })).toHaveTextContent(/Montant estimé\s*110,90\s\$Lignes commandées2Jours de menus couverts7Préparée parAlex Morin/);
    expect(screen.getByText("Besoin = menus prévus × présences prévues − inventaire − commandes en attente.")).toBeInTheDocument();
    expect(await screen.findByText("le fournisseur consulte ses bons dans le portail.")).toBeInTheDocument();
    const lignes = screen.getByRole("table", { name: "Lignes de la commande, par denrée" });
    expect(await within(lignes).findByRole("row", { name: /Poitrine de poulet/ })).toHaveTextContent(/9 kg0 kg0 kg9 kg1\s*89,50\s\$/);
    expect(within(lignes).getByRole("row", { name: /Lait 2 %/ })).toHaveTextContent(/12 L0 L4 L8 L/);
    expect(screen.queryByRole("button", { name: "Soumettre au conseiller" })).not.toBeInTheDocument();
    expect(screen.queryByRole("textbox")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("ajuste une quantité, garde la proposition à côté, puis soumet au conseiller", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(chemin(BROUILLON), { approvisionnement: doublure(BROUILLON),
      configuration: avec("approvisionnement.ecrire") });
    const champ = await screen.findByLabelText("Quantité commandée, Poitrine de poulet, en caisses de 18 kg");
    await utilisateur.clear(champ);
    await utilisateur.type(champ, "2,5");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer la quantité de Poitrine de poulet" }));

    // Assert
    expect(await screen.findByText("Proposée : 1")).toBeInTheDocument();
    expect(screen.getByRole("list", { name: "Indicateurs de la commande" })).toHaveTextContent(/Montant estimé\s*245,15\s\$/);
    expect(await violations(container)).toEqual([]);
    await utilisateur.click(screen.getByRole("button", { name: "Soumettre au conseiller" }));
    expect(await screen.findByText("À valider")).toBeInTheDocument();
    expect(screen.queryByLabelText(/Quantité commandée/)).not.toBeInTheDocument();
    expect(screen.getByText("Soumise par moi")).toBeInTheDocument();
  });

  it("refuse une quantité hors règles avant l'envoi, en disant quoi corriger", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(chemin(BROUILLON), { approvisionnement: doublure(BROUILLON),
      configuration: avec("approvisionnement.ecrire") });
    const champ = await screen.findByLabelText("Quantité commandée, Lait 2 %, en caisses de 16 L");
    await utilisateur.clear(champ);
    await utilisateur.type(champ, "-2");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer la quantité de Lait 2 %" }));

    // Assert
    expect(await screen.findByText("Saisissez une quantité de 0 à 99 999, avec au plus 3 décimales.")).toBeInTheDocument();
    expect(champ).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
  });

  it("annonce une édition concurrente et relit la commande", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const approvisionnement = doublure(BROUILLON);
    rendreRoute(chemin(BROUILLON), { approvisionnement, configuration: avec("approvisionnement.ecrire") });
    await screen.findByRole("button", { name: "Soumettre au conseiller" });
    await approvisionnement.soumettreCommande(BROUILLON.id, 0);
    await utilisateur.click(screen.getByRole("button", { name: "Soumettre au conseiller" }));

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Recharger la version courante" }));

    // Assert
    expect(await screen.findByText("À valider")).toBeInTheDocument();
    await waitFor(() => expect(screen.queryByRole("button", { name: "Recharger la version courante" })).not.toBeInTheDocument());
  });

  it("valide et envoie la commande, puis télécharge le bon dans la langue de l'interface", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const approvisionnement = doublure(A_VALIDER);
    const { container } = rendreRoute(chemin(A_VALIDER), { approvisionnement, configuration: avec("approvisionnement.valider") });
    await utilisateur.click(await screen.findByRole("button", { name: "Valider et envoyer" }));

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Télécharger le bon de commande (PDF)" }));

    // Assert
    expect(screen.getByText("Envoyée")).toBeInTheDocument();
    expect(screen.getByText("Dernière décision par moi")).toBeInTheDocument();
    await waitFor(() => expect(approvisionnement.bons).toEqual(["fr-CA"]));
    expect(await violations(container)).toEqual([]);
  });

  it("refuse la validation par la personne qui a soumis la commande", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(chemin(A_VALIDER), { approvisionnement: doublure(A_VALIDER, { auteur: "Alex Morin" }),
      configuration: avec("approvisionnement.valider") });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Valider et envoyer" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent(
      "Une autre personne que celle qui l'a soumise valide ou retourne la commande.");
  });

  it("retourne la commande au chef avec ce qu'il faut corriger, qui s'affiche ensuite", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(chemin(A_VALIDER), { approvisionnement: doublure(A_VALIDER),
      configuration: avec("approvisionnement.valider") });
    await utilisateur.click(await screen.findByRole("button", { name: "Retourner au chef" }));
    const modale = screen.getByRole("dialog", { name: "Retourner la commande C-2026-0001 au chef" });

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Retourner au chef" }));

    // Assert
    expect(await within(modale).findByText("Expliquez le retour en 1 à 2 000 caractères.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(within(modale).getByLabelText("Ce qu'il faut corriger"), "Réduisez le lait.");
    await utilisateur.click(within(modale).getByRole("button", { name: "Retourner au chef" }));
    expect(await screen.findByText("Réduisez le lait.")).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(screen.getByText("Brouillon")).toBeInTheDocument();
  });

  it("annonce un retour refusé pour une autre raison que le commentaire", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const approvisionnement = doublure(A_VALIDER);
    rendreRoute(chemin(A_VALIDER), { approvisionnement, configuration: avec("approvisionnement.valider") });
    await utilisateur.click(await screen.findByRole("button", { name: "Retourner au chef" }));
    await approvisionnement.validerCommande(A_VALIDER.id, 1).catch(() => undefined);
    const modale = screen.getByRole("dialog");
    await utilisateur.type(within(modale).getByLabelText("Ce qu'il faut corriger"), "Réduisez le lait.");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Retourner au chef" }));

    // Assert
    expect(await within(modale).findByRole("alert")).toBeInTheDocument();
  });

  it("règle le canal d'envoi du fournisseur, refuse un courriel invalide et annonce le courriel enregistré", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(chemin(ENVOYEE), { approvisionnement: doublure(ENVOYEE),
      configuration: avec("approvisionnement.configurer") });
    await utilisateur.click(await screen.findByRole("button", { name: "Régler le canal d'envoi de Distribution Nord" }));
    const modale = screen.getByRole("dialog", { name: "Canal d'envoi de Distribution Nord" });
    const courriel = within(modale).getByLabelText("Courriel avisé des bons émis");
    await utilisateur.type(courriel, "commandes@nord");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le canal" }));

    // Assert
    expect(await within(modale).findByText("Saisissez une adresse courriel valide, ou laissez le champ vide pour le portail seulement.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(courriel, ".example");
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le canal" }));
    expect(await screen.findByText("avis par courriel à commandes@nord.example et bon dans le portail.")).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("annonce un canal modifié entre-temps et le relit", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const approvisionnement = doublure(ENVOYEE);
    rendreRoute(chemin(ENVOYEE), { approvisionnement, configuration: avec("approvisionnement.configurer") });
    await utilisateur.click(await screen.findByRole("button", { name: "Régler le canal d'envoi de Distribution Nord" }));
    await approvisionnement.reglerCanal("f-nord", "achats@nord.example", 0);
    const modale = screen.getByRole("dialog");
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le canal" }));

    // Act
    await utilisateur.click(await within(modale).findByRole("button", { name: "Recharger la version courante" }));

    // Assert
    expect(await screen.findByText("avis par courriel à achats@nord.example et bon dans le portail.")).toBeInTheDocument();
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
  });

  it("annonce une autre erreur du réglage du canal", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    class ReglageRefuse extends ApprovisionnementMemoire {
      override reglerCanal(): Promise<void> {
        return Promise.reject(new ErreurApi(403, "approvisionnement.canal.hors-portee"));
      }
    }
    rendreRoute(chemin(ENVOYEE), { approvisionnement: new ReglageRefuse({ commandes: [ENVOYEE] }),
      configuration: avec("approvisionnement.configurer") });
    await utilisateur.click(await screen.findByRole("button", { name: "Régler le canal d'envoi de Distribution Nord" }));

    // Act
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Enregistrer le canal" }));

    // Assert
    expect(await within(screen.getByRole("dialog")).findByRole("alert")).toHaveTextContent("Seule une personne qui gère tous les sites règle le canal d'envoi d'un fournisseur.");
  });

  it("annonce le portail quand le canal est illisible et nomme ce que l'organisation ne connaît plus", async () => {
    // Arrange
    const inconnue: Commande = { ...BROUILLON, site: "", fournisseur: "", lignesCommandees: [{ ...LAIT, denree: "",
      uniteId: "u-autre" }] };

    // Act
    rendreRoute(chemin(inconnue), { approvisionnement: new CanalIllisible({ commandes: [inconnue] }),
      configuration: avec("approvisionnement.configurer") });

    // Assert
    expect(await screen.findByText(/Inconnu · Inconnu · livraison/)).toBeInTheDocument();
    expect(await screen.findByText("le fournisseur consulte ses bons dans le portail.")).toBeInTheDocument();
    expect(screen.getByRole("row", { name: /^Inconnu/ })).toHaveTextContent(/12\s*0\s*4\s*8/);
    expect(screen.queryByRole("button", { name: /Régler le canal/ })).not.toBeInTheDocument();
  });

  it("annonce une commande introuvable et refuse le bon d'une commande non envoyée", async () => {
    // Act
    rendreRoute("/approvisionnement/commandes/absente", { approvisionnement: doublure(BROUILLON), configuration: avec() });

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Commande introuvable.");
    expect(screen.getByRole("heading", { level: 1, name: "Commande" })).toBeInTheDocument();
    await expect(doublure(BROUILLON).telechargerBon(BROUILLON.id, "fr-CA")).rejects.toThrow("approvisionnement.commande.bon-indisponible");
  });
});
