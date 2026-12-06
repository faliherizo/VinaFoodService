import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire } from "../../../test/ConfigurationMemoire";
import { compteLocal, constatLocal, PAQUET } from "../../../test/donneesSynchronisation";
import { fileDeTest } from "../../../test/fileSynchronisation";
import { permissionsInventaire } from "../../../test/donneesInventaire";
import { rendreRoute, sessionLocataire } from "../../../test/rendu";
import type { OperationLocale, PaquetSite } from "../../domaine/modele/Synchronisation";

const CHEMIN = "/site/synchronisation";

async function preparer(options: { readonly operations?: readonly OperationLocale[]; readonly paquet?: PaquetSite | null;
  readonly enLigne?: boolean; readonly permission?: boolean } = {}) {
  const session = sessionLocataire();
  const contexte = fileDeTest({ session, enLigne: options.enLigne ?? false });
  await contexte.stockage().ecrire("operations", options.operations ?? []);
  if (options.paquet !== null) await contexte.stockage().ecrire("paquet", options.paquet ?? PAQUET);
  const configuration = options.permission === false ? new ConfigurationMemoire() : permissionsInventaire("synchronisation.synchroniser");
  const rendu = rendreRoute(CHEMIN, { session, configuration, synchronisation: contexte.file });
  return { ...contexte, ...rendu };
}

function bandeau(): HTMLElement {
  return screen.getByRole("region", { name: "État de la synchronisation" });
}

describe("PageSynchronisation — conflits", () => {
  it("présente le conflit en tête, focalisé, avec les deux valeurs, sans violation d'accessibilité", async () => {
    // Act
    const { container } = await preparer({ operations: [compteLocal("op-a", "CONFLIT"), constatLocal("op-b")] });

    // Assert
    const carte = await screen.findByRole("article", { name: "Farine tout usage" });
    await waitFor(() => { expect(carte).toHaveFocus(); });
    expect(carte).toHaveTextContent(/Ma valeur18 \(saisie le/);
    expect(carte).toHaveTextContent(/Valeur du serveuraucune valeur enregistrée — modifiée par Marc Tremblay le/);
    expect(bandeau()).toHaveTextContent("Conflit à résoudre (1). 1 saisie en attente.");
    expect(within(bandeau()).getByRole("link", { name: "Résoudre" })).toHaveAttribute("href", CHEMIN);
    expect(await violations(container)).toEqual([]);
  });

  it("rejoue ma valeur sous une nouvelle clé quand je la garde", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { gateway, reseau } = await preparer({ operations: [constatLocal("op-a", "CONFLIT", 1)] });
    const carte = await screen.findByRole("article", { name: "BC-2026-0042 — Farine tout usage" });
    reseau.basculer(true);

    // Act
    await utilisateur.click(within(carte).getByRole("button", { name: "Garder ma valeur" }));

    // Assert
    await waitFor(() => { expect(gateway.lots.flat().map((operation) => operation.id)).toEqual(["op-1"]); });
    expect(carte).toHaveTextContent(/modifiée le/);
  });

  it("abandonne ma saisie quand je garde celle du serveur", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    await preparer({ operations: [compteLocal("op-a", "CONFLIT")] });
    const carte = await screen.findByRole("article", { name: "Farine tout usage" });

    // Act
    await utilisateur.click(within(carte).getByRole("button", { name: "Garder celle du serveur" }));

    // Assert
    expect(await screen.findByText("Aucune saisie pour cette session.")).toBeInTheDocument();
  });
});

describe("PageSynchronisation — plusieurs conflits", () => {
  it("ne focalise que le premier et écrit un conflit sans auteur ni instant connus", async () => {
    // Arrange
    const sansDetail = { ...compteLocal("op-c", "CONFLIT"), conflit: null, charge: { type: "COMPTE_INVENTAIRE" as const,
      compte: { priseId: "prise-1", denreeId: "lait", quantite: 11, uniteId: "l", estConfirme: false, luLe: "2026-12-05T11:00:00Z" } } };

    // Act
    await preparer({ operations: [constatLocal("op-b", "CONFLIT"), sansDetail] });

    // Assert
    const constat = await screen.findByRole("article", { name: "BC-2026-0042 — Farine tout usage" });
    await waitFor(() => { expect(constat).toHaveFocus(); });
    expect(constat).toHaveTextContent(/Valeur du serveuraucune valeur enregistrée — modifiée le/);
    expect(screen.getByRole("article", { name: "Farine tout usage" })).toHaveTextContent(/Valeur du serveur12Garder/);
    expect(screen.getByRole("heading", { level: 2, name: "2 conflits à résoudre" })).toBeInTheDocument();
  });
});

describe("PageSynchronisation — saisie hors ligne", () => {
  it("met un constat en attente, chiffré sur la tablette, et l'annonce", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { stockage } = await preparer();
    await utilisateur.type(await screen.findByLabelText("Quantité livrée (unités de commande)"), "4");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer le constat" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "BC-2026-0042 — Farine tout usage" })).toBeInTheDocument();
    expect(screen.getByRole("cell", { name: "En attente" })).toBeInTheDocument();
    expect(bandeau()).toHaveTextContent(/Hors ligne — 1 saisie en attente\. Données du/);
    expect(await stockage().lire("operations")).toMatchObject([{ charge: { constat: { versionLue: 3, quantiteLivree: 4 } } }]);
  });

  it("exige le motif du retour d'un article non conforme", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    await preparer();
    await utilisateur.selectOptions(await screen.findByLabelText("Article"), "lait");
    await utilisateur.type(screen.getByLabelText("Quantité livrée (unités de commande)"), "5");
    await utilisateur.click(screen.getByLabelText("Article conforme"));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer le constat" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Choisissez le motif du retour d'un article non conforme.");
  });

  it("enregistre un retour avec son motif et sa quantité", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { stockage } = await preparer();
    await utilisateur.selectOptions(await screen.findByLabelText("Réception"), "cmd-1");
    await utilisateur.type(screen.getByLabelText("Quantité livrée (unités de commande)"), "4");
    await utilisateur.click(screen.getByLabelText("Article conforme"));
    await utilisateur.selectOptions(screen.getByLabelText("Motif du retour"), "Emballage brisé");
    await utilisateur.type(screen.getByLabelText("Quantité retournée"), "1");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer le constat" }));

    // Assert
    await waitFor(async () => {
      expect(await stockage().lire("operations")).toMatchObject([{ charge: { constat: { estConforme: false,
        motifRetourId: "motif-bris", quantiteRetournee: 1 } } }]);
    });
  });

  it("refuse une quantité absente", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    await preparer();

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Enregistrer le compte" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Indiquez une quantité positive ou nulle.");
  });

  it("envoie aussitôt un compte en ligne et en écrit le résultat", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    await preparer({ enLigne: true });
    await utilisateur.selectOptions(await screen.findByLabelText("Denrée"), "lait");
    await utilisateur.type(screen.getByLabelText("Quantité comptée"), "11");
    await utilisateur.click(screen.getByLabelText("Écart confirmé"));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer le compte" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "Appliquée" })).toBeInTheDocument();
    expect(screen.getByRole("cell", { name: "Lait 2 %" })).toBeInTheDocument();
  });

  it("suspend la saisie quand les données ont expiré", async () => {
    // Act
    await preparer({ paquet: { ...PAQUET, validite: { ...PAQUET.validite, valideJusquau: "2026-12-05T08:00:00Z" } } });

    // Assert
    expect(await screen.findByRole("heading", { name: "Saisie hors ligne" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Enregistrer le constat" })).not.toBeInTheDocument();
    expect(bandeau()).toHaveTextContent("Données expirées : reconnectez-vous et téléchargez à nouveau les données du site.");
  });

  it("indique l'absence de réception et de prise dans les données", async () => {
    // Act
    await preparer({ paquet: { ...PAQUET, receptions: [], prise: null } });

    // Assert
    expect(await screen.findByText("Aucune réception attendue dans les données du site.")).toBeInTheDocument();
    expect(screen.getByText("Aucune prise d'inventaire en cours dans les données du site.")).toBeInTheDocument();
  });

  it("refuse le constat d'une réception sans article et indique une prise sans ligne", async () => {
    // Act
    await preparer({ paquet: { ...PAQUET, receptions: [{ ...PAQUET.receptions[0], articles: [] } as PaquetSite["receptions"][number]],
      prise: { id: "prise-1", commenceeLe: "2026-12-05T10:30:00Z", lignes: [] } } });

    // Assert
    expect(await screen.findByRole("button", { name: "Enregistrer le constat" })).toBeDisabled();
    expect(screen.getByText("Aucune prise d'inventaire en cours dans les données du site.")).toBeInTheDocument();
  });

  it("refuse une quantité négative", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    await preparer();
    await utilisateur.type(await screen.findByLabelText("Quantité livrée (unités de commande)"), "-2");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer le constat" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Indiquez une quantité positive ou nulle.");
  });
});

describe("PageSynchronisation — données du site et file", () => {
  it("télécharge les données du site choisi", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    await preparer({ paquet: null, enLigne: true });
    expect(await screen.findByText(/Aucune donnée de site sur cette tablette/)).toBeInTheDocument();
    await utilisateur.selectOptions(await screen.findByLabelText("Site à télécharger"), "Chantier Sud");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Télécharger les données du site" }));

    // Assert
    expect(await screen.findByText(/durée fixée par votre organisation : 72 heures/)).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Télécharger à nouveau les données du site" })).toBeEnabled();
  });

  it("écrit l'échec d'un téléchargement", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { gateway } = await preparer({ enLigne: true });
    gateway.echecTelechargement = new ErreurApi(404, "synchronisation.site.introuvable");

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Télécharger à nouveau les données du site" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Ce site est introuvable ou hors de votre portée.");
  });

  it("demande le réseau pour télécharger", async () => {
    // Act
    await preparer();

    // Assert
    expect(await screen.findByText("Le téléchargement demande le réseau.")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Télécharger à nouveau les données du site" })).toBeDisabled();
  });

  it("écrit le refus sans code et le site d'une saisie faite ailleurs", async () => {
    // Act
    await preparer({ operations: [{ ...compteLocal("op-c", "REFUSEE"), siteId: "site-sud" }] });

    // Assert
    expect(await screen.findByRole("cell", { name: "site-sud" })).toBeInTheDocument();
    expect(screen.getByText(/Refusée : /)).toBeInTheDocument();
  });

  it("annonce hors ligne l'absence de données de site", async () => {
    // Act
    await preparer({ paquet: null });

    // Assert
    expect(await screen.findByRole("region", { name: "État de la synchronisation" })).toHaveTextContent("Hors ligne — Aucune saisie en attente.Réessayer");
  });

  it("garde la file ouverte au renouvellement du jeton", async () => {
    // Arrange
    const { session, reseau } = await preparer({ operations: [compteLocal("op-a")] });
    await screen.findByRole("region", { name: "État de la synchronisation" });

    // Act
    session.ouvrir();

    // Assert
    expect(await screen.findByRole("cell", { name: "En attente" })).toBeInTheDocument();
    expect(reseau.abonnes()).toBe(1);
  });

  it("écrit le refus d'une saisie et permet de la retirer", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    await preparer({ operations: [constatLocal("op-a", "REFUSEE")] });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Retirer la saisie refusée « BC-2026-0042 — Farine tout usage »" }));

    // Assert
    expect(await screen.findByText("Aucune saisie pour cette session.")).toBeInTheDocument();
  });

  it("réessaie hors ligne sans rien envoyer ni rien perdre", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { gateway } = await preparer({ operations: [compteLocal("op-a")] });
    const region = await screen.findByRole("region", { name: "État de la synchronisation" });

    // Act
    await utilisateur.click(within(region).getByRole("button", { name: "Réessayer" }));

    // Assert
    expect(gateway.lots).toHaveLength(0);
    expect(screen.getByRole("cell", { name: "En attente" })).toBeInTheDocument();
    expect(screen.getByText(/Réseau : hors ligne/)).toBeInTheDocument();
  });

  it("synchronise depuis le bandeau en ligne et en date la dernière synchronisation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { gateway } = await preparer({ enLigne: true });
    gateway.echec = new TypeError("Failed to fetch");
    await screen.findByRole("button", { name: "Enregistrer le compte" });
    await utilisateur.type(screen.getByLabelText("Quantité comptée"), "3");
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer le compte" }));
    expect(await screen.findByRole("alert")).toHaveTextContent(/Le réseau est indisponible/);

    // Act
    await utilisateur.click(within(bandeau()).getByRole("button", { name: "Synchroniser" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "Appliquée" })).toBeInTheDocument();
    expect(bandeau()).toHaveTextContent(/En ligne — Aucune saisie en attente\. Dernière synchronisation :/);
  });

  it("n'affiche pas l'indicateur sans la permission de synchroniser", async () => {
    // Act
    await preparer({ permission: false });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Synchronisation" })).toBeInTheDocument();
    expect(screen.queryByRole("region", { name: "État de la synchronisation" })).not.toBeInTheDocument();
  });

  it("ferme la file à la déconnexion et efface les données sans saisie en attente", async () => {
    // Arrange
    const { session, stockage } = await preparer();
    await screen.findByRole("region", { name: "État de la synchronisation" });

    // Act
    session.fermer("deconnexion");

    // Assert
    await waitFor(() => { expect(stockage().effacements).toBe(1); });
  });
});
