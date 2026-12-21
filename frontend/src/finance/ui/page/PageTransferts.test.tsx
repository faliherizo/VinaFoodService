import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { contenuFinance, permissionsFinance, REFERENCES_FINANCE } from "../../../test/donneesFinance";
import { FinanceMemoire } from "../../../test/FinanceMemoire";
import { rendreRoute } from "../../../test/rendu";

const TOUT = ["finance.lire", "finance.transferer", "finance.approuver", "finance.parametrer"];

type Utilisateur = ReturnType<typeof userEvent.setup>;

function rendre(finance: FinanceMemoire, permissions: readonly string[] = TOUT, chemin = "/site/transferts?site=camp") {
  return rendreRoute(chemin, { finance, configuration: permissionsFinance(...permissions) });
}

async function ouvrirNouveau(utilisateur: Utilisateur): Promise<HTMLElement> {
  await utilisateur.click(await screen.findByRole("button", { name: "Nouveau transfert" }));
  return screen.findByRole("dialog", { name: "Nouveau transfert" });
}

/** Doublure qui refuse l'envoi sur ses lignes et hors des champs. */
class LignesRefusees extends FinanceMemoire {
  override envoyer(): Promise<never> {
    return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ: "lignes[0].quantite", code: "finance.transfert.stock-insuffisant" },
      { champ: "lignes", code: "finance.transfert.lignes-invalides" }]));
  }
}

describe("PageTransferts", () => {
  it("invite à choisir un site et annonce le seuil d'approbation du tenant (EF-54)", async () => {
    // Act
    const { container } = rendre(new FinanceMemoire(contenuFinance()), TOUT, "/site/transferts");

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Transactions intersites" })).toBeInTheDocument();
    expect(await screen.findByText(/Au-delà de 500,00 \$/)).toBeInTheDocument();
    expect(screen.getByText("Choisissez un site pour consulter ses transferts.")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Nouveau transfert" })).not.toBeInTheDocument();
    expect(within(screen.getByLabelText("Site de travail")).queryByRole("option", { name: "FERME — Site fermé" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("liste les transferts envoyés, reçus et à approuver du site choisi", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(new FinanceMemoire(contenuFinance()));

    // Act
    const tableau = await screen.findByRole("table");

    // Assert
    expect(within(tableau).getByRole("rowheader", { name: "T-2026-0001" })).toBeInTheDocument();
    expect(tableau).toHaveTextContent("Transfert de denréesFarine tout usage — 5 kg et 1 autre ligne");
    expect(tableau).toHaveTextContent("Production centraliséePoulet à la crème — 300 portions");
    expect(tableau).toHaveTextContent("En transit");
    expect(await screen.findByRole("tab", { name: "À approuver (1)" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.click(screen.getByRole("tab", { name: "Reçus" }));
    const recus = await screen.findByRole("table");
    expect(recus).toHaveTextContent("T-2026-0003");
    expect(recus).toHaveTextContent("7,20 $");
    expect(recus).toHaveTextContent("Reçu");
  });

  it("dit qu'aucun transfert n'est reçu et cache la décision à qui n'approuve pas", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new FinanceMemoire({ ...contenuFinance(), transferts: [] }), ["finance.lire"]);

    // Act
    await utilisateur.click(await screen.findByRole("tab", { name: "Reçus" }));

    // Assert
    expect(await screen.findByText("Aucun transfert reçu.")).toBeInTheDocument();
    expect(screen.queryByRole("tab", { name: /À approuver/ })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Nouveau transfert" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Seuil d'approbation" })).not.toBeInTheDocument();
  });

  it("envoie un transfert de denrées et annonce son numéro", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const finance = new FinanceMemoire(contenuFinance());
    rendre(finance);
    const modale = await ouvrirNouveau(utilisateur);
    await utilisateur.selectOptions(within(modale).getByLabelText("Site destinataire"), "CAF — Cafétéria");
    await utilisateur.selectOptions(within(modale).getByLabelText("Type de charge interne"), "Transfert de denrées");
    await utilisateur.type(within(modale).getByLabelText("Rechercher une denrée"), "far");
    await within(modale).findByRole("option", { name: "Farine tout usage" });
    await utilisateur.selectOptions(within(modale).getByLabelText("Denrée"), "Farine tout usage");
    await utilisateur.click(within(modale).getByRole("button", { name: "Ajouter la ligne" }));
    await utilisateur.type(within(modale).getByLabelText("Quantité — Farine tout usage"), "2,5");
    expect(await violations(modale)).toEqual([]);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Envoyer le transfert" }));

    // Assert
    expect(await screen.findByText("Transfert T-2026-0001 envoyé : il est en transit.")).toBeInTheDocument();
    expect(finance.envois).toEqual([{ nature: "DENREES", siteEmetteurId: "camp", siteBeneficiaireId: "caf", typeChargeId: "type-denrees",
      lignes: [{ objetId: "farine", quantite: "2,5", lots: [] }] }]);
  });

  it("nomme les champs d'en-tête manquants d'un envoi de mets et retire une ligne", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new FinanceMemoire(contenuFinance()));
    const modale = await ouvrirNouveau(utilisateur);
    await utilisateur.selectOptions(within(modale).getByLabelText("Nature"), "Production centralisée");
    await within(modale).findByRole("option", { name: "Sauté" });
    await utilisateur.selectOptions(within(modale).getByLabelText("Mets"), "Sauté");
    await utilisateur.click(within(modale).getByRole("button", { name: "Ajouter la ligne" }));
    expect(within(modale).getByText("Unité : portions")).toBeInTheDocument();

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Envoyer le transfert" }));

    // Assert
    expect(await within(modale).findByText("Choisissez un site ouvert du tenant")).toBeInTheDocument();
    expect(within(modale).getByText("Choisissez un type de charge interne en vigueur")).toBeInTheDocument();
    await utilisateur.click(within(modale).getByRole("button", { name: "Retirer Sauté" }));
    expect(within(modale).getByText("Aucune ligne : ajoutez une denrée ou un mets.")).toBeInTheDocument();
  });

  it("relie au champ le refus d'une ligne et annonce le refus général", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new LignesRefusees(contenuFinance()));
    const modale = await ouvrirNouveau(utilisateur);
    await utilisateur.type(within(modale).getByLabelText("Rechercher une denrée"), "lait");
    await within(modale).findByRole("option", { name: "Lait 2 %" });
    await utilisateur.selectOptions(within(modale).getByLabelText("Denrée"), "Lait 2 %");
    await utilisateur.click(within(modale).getByRole("button", { name: "Ajouter la ligne" }));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Envoyer le transfert" }));

    // Assert
    expect(await within(modale).findByText("La quantité dépasse le stock théorique du site émetteur")).toBeInTheDocument();
    expect(within(modale).getByLabelText("Quantité — Lait 2 %")).toHaveAttribute("aria-invalid", "true");
    expect(within(modale).getByRole("alert")).toHaveTextContent("Ajoutez de 1 à 100 lignes");
    expect(await violations(modale)).toEqual([]);
  });

  it("annonce un refus d'envoi sans erreur de champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new FinanceMemoire({ ...contenuFinance(), refusEnvoi: new ErreurApi(404, "finance.site.introuvable") }));
    const modale = await ouvrirNouveau(utilisateur);
    await utilisateur.type(within(modale).getByLabelText("Rechercher une denrée"), "far");
    await within(modale).findByRole("option", { name: "Farine tout usage" });
    await utilisateur.selectOptions(within(modale).getByLabelText("Denrée"), "Farine tout usage");
    await utilisateur.click(within(modale).getByRole("button", { name: "Ajouter la ligne" }));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Envoyer le transfert" }));

    // Assert
    expect(await within(modale).findByRole("alert")).toHaveTextContent("Site introuvable ou hors de votre portée");
  });

  it("reçoit un transfert en transit avec un écart motivé (charge interne)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const finance = new FinanceMemoire(contenuFinance());
    rendre(finance, TOUT, "/site/transferts?site=caf");
    await utilisateur.click(await screen.findByRole("tab", { name: "Reçus" }));
    await utilisateur.click(await screen.findByRole("button", { name: "Recevoir T-2026-0001" }));
    const modale = await screen.findByRole("dialog", { name: "Recevoir le transfert T-2026-0001" });
    const farine = await within(modale).findByLabelText("Quantité reçue — Farine tout usage");
    await utilisateur.clear(farine);
    await utilisateur.type(farine, "4");
    expect(within(modale).getByLabelText("Motif d'écart (requis)")).toBeInTheDocument();
    await utilisateur.type(within(modale).getByLabelText("Motif d'écart (requis)"), "Sac percé");
    expect(await violations(modale)).toEqual([]);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Confirmer la réception" }));

    // Assert
    expect(await screen.findByRole("tab", { name: "Reçus" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(finance.receptions).toEqual([{ id: "t1", saisie: { quantitesRecues: ["4", "2"], motif: "Sac percé" }, version: 0 }]);
  });

  it("annonce le refus d'une réception devenue concurrente", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new FinanceMemoire({ ...contenuFinance(), refusReception: new ErreurApi(409, "finance.transfert.transition-invalide") }), TOUT,
      "/site/transferts?site=caf");
    await utilisateur.click(await screen.findByRole("tab", { name: "Reçus" }));
    await utilisateur.click(await screen.findByRole("button", { name: "Recevoir T-2026-0001" }));
    const modale = await screen.findByRole("dialog", { name: "Recevoir le transfert T-2026-0001" });
    await within(modale).findByLabelText("Quantité reçue — Farine tout usage");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Confirmer la réception" }));

    // Assert
    expect(await within(modale).findByRole("alert")).toHaveTextContent("Ce transfert n'est plus dans un état qui permet cette action");
  });

  it("approuve un transfert au-delà du seuil depuis l'onglet « À approuver »", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const finance = new FinanceMemoire(contenuFinance());
    rendre(finance);
    await utilisateur.click(await screen.findByRole("tab", { name: "À approuver (1)" }));
    await utilisateur.click(await screen.findByRole("button", { name: "Approuver ou refuser T-2026-0002" }));
    const modale = await screen.findByRole("dialog", { name: "Approuver ou refuser le transfert T-2026-0002" });
    expect(await within(modale).findByText("Poulet à la crème — 300 portions — 630,00 $")).toBeInTheDocument();
    expect(await violations(modale)).toEqual([]);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Approuver et expédier" }));

    // Assert
    expect(await screen.findByText("Aucun transfert n'attend d'approbation.")).toBeInTheDocument();
    expect(finance.decisions).toEqual([{ id: "t2", version: 0 }]);
  });

  it("exige le motif d'un refus puis refuse le transfert", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const finance = new FinanceMemoire(contenuFinance());
    rendre(finance);
    await utilisateur.click(await screen.findByRole("button", { name: "Approuver ou refuser T-2026-0002" }));
    const modale = await screen.findByRole("dialog", { name: "Approuver ou refuser le transfert T-2026-0002" });
    await utilisateur.click(await within(modale).findByRole("button", { name: "Refuser" }));
    expect(await within(modale).findByText("Saisissez un motif de 1 à 500 caractères")).toBeInTheDocument();
    await utilisateur.type(within(modale).getByLabelText("Motif du refus"), "Budget atteint");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Refuser" }));

    // Assert
    expect(await screen.findByRole("tab", { name: "À approuver (0)" })).toBeInTheDocument();
    expect(finance.decisions).toEqual([{ id: "t2", version: 0, motifRefus: "Budget atteint" }]);
  });

  it("annonce le refus d'une décision par son auteur", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new FinanceMemoire({ ...contenuFinance(), refusDecision: new ErreurApi(409, "finance.transfert.approbation-par-l-auteur") }));
    await utilisateur.click(await screen.findByRole("button", { name: "Approuver ou refuser T-2026-0002" }));
    const modale = await screen.findByRole("dialog", { name: "Approuver ou refuser le transfert T-2026-0002" });

    // Act
    await utilisateur.click(await within(modale).findByRole("button", { name: "Approuver et expédier" }));

    // Assert
    expect(await within(modale).findByRole("alert")).toHaveTextContent("La personne qui a envoyé un transfert ne peut ni l'approuver ni le refuser");
  });

  it("dit qu'un transfert disparu est introuvable", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new FinanceMemoire({ ...contenuFinance(), details: [] }));

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Approuver ou refuser T-2026-0002" }));

    // Assert
    const modale = await screen.findByRole("dialog");
    expect(await within(modale).findByRole("alert")).toHaveTextContent("Transfert introuvable");
  });

  it("dit qu'un transfert à recevoir a disparu", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new FinanceMemoire({ ...contenuFinance(), details: [] }), TOUT, "/site/transferts?site=caf");
    await utilisateur.click(await screen.findByRole("tab", { name: "Reçus" }));

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Recevoir T-2026-0001" }));

    // Assert
    expect(await within(await screen.findByRole("dialog")).findByRole("alert")).toHaveTextContent("Transfert introuvable");
  });

  it("remplace le seuil d'approbation sur la version lue", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const finance = new FinanceMemoire(contenuFinance());
    rendre(finance);
    await utilisateur.click(await screen.findByRole("button", { name: "Seuil d'approbation" }));
    const modale = await screen.findByRole("dialog", { name: "Seuil d'approbation des transferts" });
    const seuil = await within(modale).findByLabelText("Seuil ($)");
    await utilisateur.clear(seuil);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 1 })).toBeInTheDocument();
    expect(finance.seuils).toEqual([{ seuil: "", version: 1 }]);
  });

  it("annonce une lecture des références en panne et l'absence de seuil", async () => {
    // Act
    rendre(new FinanceMemoire({ panneReferences: new ErreurApi(503, "commun.service-indisponible") }));

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
    expect(screen.queryByText(/Au-delà de/)).not.toBeInTheDocument();
  });

  it("annonce qu'aucun seuil n'est fixé", async () => {
    // Act
    rendre(new FinanceMemoire({ ...contenuFinance(), references: { ...REFERENCES_FINANCE, seuilApprobation: null } }));

    // Assert
    expect(await screen.findByText("Aucun seuil d'approbation : un transfert quitte le site dès son envoi.")).toBeInTheDocument();
  });

  it("garde dans l'adresse le site choisi, puis revient à l'invitation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new FinanceMemoire(contenuFinance()), TOUT, "/site/transferts");
    const site = await screen.findByLabelText("Site de travail");
    await screen.findByRole("option", { name: "CAMP — Camp nord" });
    await utilisateur.selectOptions(site, "camp");
    expect(await screen.findByRole("button", { name: "Nouveau transfert" })).toBeInTheDocument();

    // Act
    await utilisateur.selectOptions(site, "");

    // Assert
    expect(await screen.findByText("Choisissez un site pour consulter ses transferts.")).toBeInTheDocument();
  });

  it("annonce une liste de transferts en panne", async () => {
    // Act
    rendre(new FinanceMemoire({ ...contenuFinance(), panneTransferts: new ErreurApi(503, "commun.service-indisponible") }));

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });

  it("relie au motif et à la quantité le refus d'une réception", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const refus = new ErreurApi(400, "commun.validation.invalide", [{ champ: "motif", code: "finance.transfert.motif-requis" },
      { champ: "lignes[0].quantiteRecue", code: "finance.transfert.quantite-recue-invalide" }]);
    rendre(new FinanceMemoire({ ...contenuFinance(), refusReception: refus }), TOUT, "/site/transferts?site=caf");
    await utilisateur.click(await screen.findByRole("tab", { name: "Reçus" }));
    await utilisateur.click(await screen.findByRole("button", { name: "Recevoir T-2026-0001" }));
    const modale = await screen.findByRole("dialog", { name: "Recevoir le transfert T-2026-0001" });
    await within(modale).findByLabelText("Quantité reçue — Farine tout usage");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Confirmer la réception" }));

    // Assert
    expect(await within(modale).findByText("Motivez l'écart entre les quantités envoyées et reçues")).toBeInTheDocument();
    expect(within(modale).getByLabelText("Motif d'écart (facultatif)")).toHaveAttribute("aria-invalid", "true");
    expect(within(modale).getByLabelText("Quantité reçue — Farine tout usage")).toHaveAccessibleDescription(
      "Saisissez une quantité reçue entre 0 et la quantité envoyée");
    expect(within(modale).queryByRole("alert")).not.toBeInTheDocument();
  });

  it("relie au champ le refus d'un seuil invalide", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const refus = new ErreurApi(400, "commun.validation.invalide", [{ champ: "seuilApprobation", code: "finance.parametres.seuil-invalide" }]);
    rendre(new FinanceMemoire({ ...contenuFinance(), refusParametres: refus }));
    await utilisateur.click(await screen.findByRole("button", { name: "Seuil d'approbation" }));
    const modale = await screen.findByRole("dialog", { name: "Seuil d'approbation des transferts" });
    await within(modale).findByLabelText("Seuil ($)");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer" }));

    // Assert
    expect(await within(modale).findByText("Saisissez un seuil entre 0 et 10 000 000 $, au cent")).toBeInTheDocument();
    expect(within(modale).queryByRole("alert")).not.toBeInTheDocument();
  });

  it("présente un seuil vide quand le tenant n'en a fixé aucun", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new FinanceMemoire({ ...contenuFinance(), parametres: { seuilApprobation: null, version: 0 } }));

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Seuil d'approbation" }));

    // Assert
    expect(await within(await screen.findByRole("dialog")).findByLabelText("Seuil ($)")).toHaveValue("");
  });

  it("annonce une lecture du seuil en panne", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new FinanceMemoire({ ...contenuFinance(), panneParametres: new ErreurApi(503, "commun.service-indisponible") }));

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Seuil d'approbation" }));

    // Assert
    expect(await within(await screen.findByRole("dialog")).findByRole("alert")).toBeInTheDocument();
  });
});
