import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { CONNECTEUR_FINANCIER, ConnecteurFinancierMemoire } from "../../../test/ConnecteurFinancierMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/administration/connecteurs?onglet=financier";

function permissions(...ajoutees: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "integration.lire", ...ajoutees];
  return configuration;
}

function rendre(connecteurFinancier = new ConnecteurFinancierMemoire(), configuration = permissions("integration.connecter")) {
  const rendu = rendreRoute(CHEMIN, { connecteurFinancier, configuration });
  return { ...rendu, connecteurFinancier };
}

function region(nom: string): HTMLElement {
  return screen.getByRole("region", { name: nom });
}

describe("PageConnecteursReprise — connecteur financier", () => {
  it("ouvre l'onglet : état, fraîcheur en retard, correspondances, boîte d'envoi et chargements", async () => {
    // Act
    const { container } = rendre();

    // Assert
    expect(await screen.findByRole("tab", { name: "Connecteur financier", selected: true })).toBeInTheDocument();
    const resume = within(region("Connecteur financier"));
    expect(await resume.findByText(/En erreur — Le système comptable a refusé la demande/)).toBeInTheDocument();
    expect(resume.getByText(/l'échange suivant a échoué le/)).toBeInTheDocument();
    expect(resume.getByText("SAP BTP (OData v4)")).toBeInTheDocument();
    expect(await screen.findByText("1 correspondance")).toBeInTheDocument();
    expect(await screen.findByText("CAMP-NORD — Camp du nord")).toBeInTheDocument();
    expect(await screen.findByText("2 envois")).toBeInTheDocument();
    expect(await screen.findByText("1 chargement")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("sans la permission de connecter, tout se consulte et rien ne s'écrit", async () => {
    // Act
    rendre(new ConnecteurFinancierMemoire(), permissions());

    // Assert
    expect(await screen.findByText("2 envois")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: /Quarantaine du chargement/ })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /Régler|Tester|Charger|Relancer|Ajouter|Retirer/ })).not.toBeInTheDocument();
  });

  it("règle un premier connecteur de démonstration avec ses échanges et ses fréquences", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { connecteurFinancier } = rendre(new ConnecteurFinancierMemoire({ connecteur: null }));
    expect(await screen.findByText("Aucun connecteur financier n'est réglé.")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Tester la connexion" })).not.toBeInTheDocument();
    await utilisateur.click(screen.getByRole("button", { name: "Régler le connecteur financier" }));
    const modale = await screen.findByRole("dialog", { name: "Régler le connecteur financier" });
    await utilisateur.click(within(modale).getByLabelText("Paiements"));
    await utilisateur.clear(within(modale).getByLabelText("Fréquence de chargement des budgets, en heures"));
    await utilisateur.type(within(modale).getByLabelText("Fréquence de chargement des budgets, en heures"), "12");
    await utilisateur.clear(within(modale).getByLabelText("Fréquence de chargement des factures et paiements, en heures"));
    await utilisateur.click(within(modale).getByLabelText("Connecteur actif"));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le connecteur" }));

    // Assert
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(connecteurFinancier.reglages).toEqual([{ version: 0, reglage: { protocole: "demonstration", adresse: null, jeton: null,
      secret: null, capacites: ["BUDGETS", "FACTURES", "ENGAGEMENTS", "DEMANDES"], frequenceBudgetsHeures: 12, frequenceFacturesHeures: 0,
      actif: false } }]);
    expect(await screen.findByText(/Inactif/)).toBeInTheDocument();
  });

  it("refuse un réglage SAP sans nom de secret en nommant le champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Régler le connecteur financier" }));
    const modale = await screen.findByRole("dialog", { name: "Régler le connecteur financier" });
    await utilisateur.clear(within(modale).getByLabelText("Nom du secret client au coffre"));
    await utilisateur.selectOptions(within(modale).getByLabelText("Stratégie d'échange (obligatoire)"), "SAP BTP (OData v4)");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le connecteur" }));

    // Assert
    expect(await within(modale).findByText("Saisissez le nom de référence du secret client OAuth 2.0")).toBeInTheDocument();
    expect(within(modale).getByLabelText("Nom du secret client au coffre")).toHaveAttribute("aria-invalid", "true");
  });

  it("teste la connexion et annonce l'échec avec sa cause", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const connecteurFinancier = new ConnecteurFinancierMemoire();
    connecteurFinancier.prochainEssai = { type: "TEST", resultat: "ECHEC", code: "integration.comptable.authentification-refusee", lignes: null,
      enQuarantaine: null };
    rendre(connecteurFinancier);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Tester la connexion" }));

    // Assert
    expect(await screen.findByText("Connexion au système comptable en échec. Le système comptable a refusé l'identité du connecteur : "
      + "vérifiez le client OAuth et son secret")).toBeInTheDocument();
  });

  it("teste la connexion et annonce la réussite", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Tester la connexion" }));

    // Assert
    expect(await screen.findByText("Connexion au système comptable réussie.")).toBeInTheDocument();
  });

  it("charge les budgets à la demande et annonce les compteurs", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { connecteurFinancier } = rendre();

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Charger les budgets" }));

    // Assert
    expect(await screen.findByText("Budgets chargés : 2 lignes lues, 2 importées, 0 déjà présentes, 0 en quarantaine.")).toBeInTheDocument();
    expect(connecteurFinancier.charges).toEqual(["BUDGETS"]);
    expect(connecteurFinancier.complets).toEqual([false]);
    expect(await screen.findByText("2 chargements")).toBeInTheDocument();
  });

  it("recharge tout l'échange quand la case est cochée, pour reprendre la quarantaine", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { connecteurFinancier } = rendre();
    await utilisateur.click(await screen.findByRole("checkbox", { name: "Recharger tout l’échange" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Charger les budgets" }));

    // Assert
    expect(await screen.findByText(/Budgets chargés/u)).toBeInTheDocument();
    expect(connecteurFinancier.complets).toEqual([true]);
    expect(screen.getByRole("checkbox", { name: "Recharger tout l’échange" })).toHaveAccessibleDescription(/quarantaine/u);
  });

  it("annonce un chargement en échec avec sa cause", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const connecteurFinancier = new ConnecteurFinancierMemoire();
    connecteurFinancier.prochainEchec = "integration.comptable.refus-systeme";
    rendre(connecteurFinancier);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Charger les paiements" }));

    // Assert
    expect(await screen.findByText("Chargement « Paiements » en échec. Le système comptable a refusé la demande")).toBeInTheDocument();
  });

  it("ajoute une correspondance de fournisseur", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Ajouter une correspondance" }));
    const modale = await screen.findByRole("dialog", { name: "Ajouter une correspondance" });
    await utilisateur.selectOptions(within(modale).getByLabelText("Type (obligatoire)"), "Fournisseur");
    await utilisateur.type(within(modale).getByLabelText(/Code comptable/), "F-100");
    await utilisateur.selectOptions(within(modale).getByLabelText("Fournisseur (obligatoire)"), "DENREES-NORD — Denrées du nord");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer la correspondance" }));

    // Assert
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(await screen.findByText("2 correspondances")).toBeInTheDocument();
    expect(await screen.findByText("DENREES-NORD — Denrées du nord")).toBeInTheDocument();
  });

  it("désigne une denrée par son identifiant et l'affiche tel quel", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Ajouter une correspondance" }));
    const modale = await screen.findByRole("dialog", { name: "Ajouter une correspondance" });
    await utilisateur.selectOptions(within(modale).getByLabelText("Type (obligatoire)"), "Article");
    await utilisateur.type(within(modale).getByLabelText(/Code comptable/), "MAT-1");
    await utilisateur.type(within(modale).getByLabelText("Identifiant de la denrée (obligatoire)"), "denree-riz");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer la correspondance" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "denree-riz" })).toBeInTheDocument();
  });

  it("filtre les correspondances par type puis en retire une", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await utilisateur.selectOptions(await screen.findByLabelText("Type de correspondance"), "Fournisseur");
    expect(await screen.findByText("0 correspondance")).toBeInTheDocument();
    await utilisateur.selectOptions(screen.getByLabelText("Type de correspondance"), "Centre de coûts");

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Retirer la correspondance CC-100" }));

    // Assert
    expect(await screen.findByText("Correspondance CC-100 retirée.")).toBeInTheDocument();
    expect(await screen.findByText("0 correspondance")).toBeInTheDocument();
  });

  it("relance un envoi comptable abandonné et l'annonce", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    const envois = await screen.findByRole("region", { name: "Boîte d'envoi comptable" });
    expect(await within(envois).findByText(/Abandonné — Fournisseur comptable sans correspondance/)).toBeInTheDocument();

    // Act
    await utilisateur.click(within(envois).getByRole("button", { name: "Relancer l'envoi C-2026-0042" }));

    // Assert
    expect(await screen.findByText("Envoi C-2026-0042 relancé : il repart pour ses essais.")).toBeInTheDocument();
    expect(await within(envois).findByText("En attente")).toBeInTheDocument();
  });

  it("filtre la boîte d'envoi par état", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    const envois = await screen.findByRole("region", { name: "Boîte d'envoi comptable" });

    // Act
    await utilisateur.selectOptions(within(envois).getByLabelText("État de l'envoi"), "Envoyé");

    // Assert
    expect(await within(envois).findByText("1 envoi")).toBeInTheDocument();
    expect(within(envois).getByText("Demande de crédit")).toBeInTheDocument();
  });

  it("ouvre la quarantaine d'un chargement, motif qui dit quoi corriger, puis la referme", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await utilisateur.click(await screen.findByRole("button", { name: /Quarantaine du chargement Budgets/ }));
    expect(await screen.findByText("Centre de coûts sans correspondance : associez-le à un site dans l'onglet Connecteur financier"))
      .toBeInTheDocument();
    expect(screen.getByRole("cell", { name: "BUD-2026-CC99" })).toBeInTheDocument();
    expect(screen.getByText("La ligne reçue n'a pas de référence de document").closest("tr")).toHaveTextContent(/^4—/);

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Fermer la quarantaine" }));

    // Assert
    expect(screen.queryByText("BUD-2026-CC99")).not.toBeInTheDocument();
  });

  it("annonce une quarantaine illisible", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const connecteurFinancier = new ConnecteurFinancierMemoire();
    connecteurFinancier.rejetsIndisponibles = true;
    rendre(connecteurFinancier);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: /Quarantaine du chargement Budgets/ }));

    // Assert
    expect(await screen.findByText("Chargement comptable introuvable")).toBeInTheDocument();
  });

  it("refuse un code comptable invalide en nommant le champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Ajouter une correspondance" }));
    const modale = await screen.findByRole("dialog", { name: "Ajouter une correspondance" });
    await utilisateur.type(within(modale).getByLabelText(/Code comptable/), "?CC");
    await utilisateur.selectOptions(within(modale).getByLabelText("Site (obligatoire)"), "CAMP-NORD — Camp du nord");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer la correspondance" }));

    // Assert
    expect(await within(modale).findByText(/Code comptable invalide/)).toBeInTheDocument();
    expect(within(modale).getByRole("alert")).toBeInTheDocument();
  });

  it("annonce une panne de lecture", async () => {
    // Act
    rendre(new ConnecteurFinancierMemoire({ panne: new ErreurApi(500, "commun.erreur-interne") }));

    // Assert
    expect((await screen.findAllByRole("alert")).length).toBeGreaterThanOrEqual(4);
  });

  it("dit un connecteur jamais servi, à la demande, sans retard", async () => {
    // Arrange
    const connecteur = { ...CONNECTEUR_FINANCIER, sante: { ...CONNECTEUR_FINANCIER.sante, dernierSucces: null, dernierEchec: null,
      dernierCode: null }, prochains: { budgets: null, factures: null, paiements: null },
    fraicheur: { dernierChargement: null, dernierEchec: null, enRetard: false } };

    // Act
    rendre(new ConnecteurFinancierMemoire({ connecteur }));

    // Assert
    const resume = within(region("Connecteur financier"));
    expect(await resume.findByText("Jamais servi")).toBeInTheDocument();
    expect(resume.getByText("Aucun chargement réussi")).toBeInTheDocument();
    expect(resume.getByText("Budgets : à la demande · factures : à la demande · paiements : à la demande")).toBeInTheDocument();
  });
});
