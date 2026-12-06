import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { EchangesMemoire } from "../../../test/EchangesMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/administration/connecteurs";

function permissions(...ajoutees: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "integration.lire", ...ajoutees];
  return configuration;
}

function rendre(echanges = new EchangesMemoire(), configuration = permissions("integration.connecter")) {
  const rendu = rendreRoute(CHEMIN, { echanges, configuration });
  return { ...rendu, echanges };
}

function region(nom: string): HTMLElement {
  return screen.getByRole("region", { name: nom });
}

describe("PageConnecteursReprise — connecteurs fournisseurs", () => {
  it("ouvre l'onglet Connecteurs : hôtes, connecteurs et leur état écrit, journal, envois et avis", async () => {
    // Act
    const { container } = rendre();

    // Assert
    expect(await screen.findByRole("tab", { name: "Connecteurs", selected: true })).toBeInTheDocument();
    expect(await screen.findByText("api.fournisseur-fictif.example")).toBeInTheDocument();
    expect(await screen.findByText("1 connecteur")).toBeInTheDocument();
    const rangee = within(region("Connecteurs des fournisseurs")).getByRole("cell", { name: "Denrées du nord" }).closest("tr") as HTMLElement;
    expect(rangee).toHaveTextContent(/API REST JSONListes de prix, Bons de commande, Avis de livraisonEn erreur — Fournisseur injoignable/);
    expect(await screen.findByText("2 échanges")).toBeInTheDocument();
    expect(await screen.findByText("2 envois")).toBeInTheDocument();
    expect(await screen.findByText("2 avis")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("sans la permission de connecter, tout se consulte et rien ne s'écrit", async () => {
    // Act
    rendre(new EchangesMemoire(), permissions());

    // Assert
    expect(await screen.findByText("1 connecteur")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Journal de Denrées du nord" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /Régler|Tirer|Tester|Relancer|Relier|Modifier les hôtes/ })).not.toBeInTheDocument();
  });

  it("tire les prix et annonce lignes et quarantaine", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { echanges } = rendre();

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Tirer les prix de Denrées du nord" }));

    // Assert
    expect(await screen.findByText("Prix de Denrées du nord tirés : 120 lignes, dont 3 en quarantaine.")).toBeInTheDocument();
    expect(echanges.tirages).toEqual(["frn-nord"]);
  });

  it("teste un connecteur et annonce l'échec avec sa cause", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const echanges = new EchangesMemoire();
    echanges.prochainResultat = { type: "TEST", resultat: "ECHEC", code: "integration.echanges.delai-depasse", lignes: null, enQuarantaine: null };
    rendre(echanges);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Tester le connecteur de Denrées du nord" }));

    // Assert
    expect(await screen.findByText("Connexion à Denrées du nord en échec. Le fournisseur n'a pas répondu dans le délai")).toBeInTheDocument();
  });

  it("refuse de relier un fournisseur à un hôte non autorisé en nommant le champ, puis l'accepte sur un hôte autorisé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { echanges } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Relier un fournisseur" }));
    const modale = await screen.findByRole("dialog", { name: "Relier un fournisseur" });
    await utilisateur.selectOptions(within(modale).getByLabelText("Fournisseur (obligatoire)"), "Distribution du sud");
    await utilisateur.selectOptions(within(modale).getByLabelText("Stratégie d'échange (obligatoire)"), "API REST JSON");
    await utilisateur.type(within(modale).getByLabelText("Adresse de base"), "https://autre.example/v1");
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le connecteur" }));
    expect(await within(modale).findByText("Cet hôte n'est pas dans la liste des hôtes autorisés du tenant")).toBeInTheDocument();
    await utilisateur.clear(within(modale).getByLabelText("Adresse de base"));
    await utilisateur.type(within(modale).getByLabelText("Adresse de base"), "https://api.fournisseur-fictif.example/v2");
    await utilisateur.click(within(modale).getByLabelText("Bons de commande"));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le connecteur" }));

    // Assert
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(echanges.reglages).toEqual([{ fournisseur: "frn-sud", version: 0, reglage: { protocole: "rest-json",
      adresse: "https://api.fournisseur-fictif.example/v2", secret: null, capacites: ["PRIX", "BONS"], frequenceHeures: 0, actif: true } }]);
    expect(await screen.findByText("2 connecteurs")).toBeInTheDocument();
  });

  it("règle un connecteur existant sur sa version lue", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { echanges } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Régler le connecteur de Denrées du nord" }));
    const modale = await screen.findByRole("dialog", { name: "Régler le connecteur de Denrées du nord" });
    await utilisateur.clear(within(modale).getByLabelText("Fréquence de tirage des prix, en heures"));
    await utilisateur.type(within(modale).getByLabelText("Fréquence de tirage des prix, en heures"), "12");
    await utilisateur.click(within(modale).getByLabelText("Connecteur actif"));
    await utilisateur.clear(within(modale).getByLabelText("Nom du secret au coffre"));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le connecteur" }));

    // Assert
    await waitFor(() => expect(echanges.reglages).toHaveLength(1));
    expect(echanges.reglages[0]).toMatchObject({ fournisseur: "frn-nord", version: 2,
      reglage: { frequenceHeures: 12, actif: false, secret: null } });
  });

  it("remplace la liste des hôtes autorisés", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier les hôtes autorisés" }));
    const modale = await screen.findByRole("dialog", { name: "Modifier les hôtes autorisés" });
    await utilisateur.type(within(modale).getByLabelText("Hôtes autorisés, un par ligne"), "\n*.Autre-Fictif.example");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les hôtes" }));

    // Assert
    expect(await screen.findByText("*.autre-fictif.example")).toBeInTheDocument();
  });

  it("dit le conflit quand la liste des hôtes a changé depuis sa lecture", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const echanges = new EchangesMemoire();
    rendre(echanges);
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier les hôtes autorisés" }));
    await echanges.definirHotes(["autre.example"], 1);

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer les hôtes" }));

    // Assert
    expect(await within(screen.getByRole("dialog")).findByRole("alert")).toBeInTheDocument();
  });

  it("relance un envoi abandonné et l'annonce", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Relancer l'envoi du bon C-2026-0042" }));

    // Assert
    expect(await screen.findByText("Envoi du bon C-2026-0042 relancé : il repart pour ses essais.")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Relancer l'envoi du bon C-2026-0041" })).not.toBeInTheDocument();
  });

  it("filtre les envois par état", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await screen.findByText("2 envois");

    // Act
    await utilisateur.selectOptions(screen.getByLabelText("État de l'envoi"), "Envoyé");

    // Assert
    expect(await screen.findByText("1 envoi")).toBeInTheDocument();
  });

  it("montre les écarts expliqués d'un avis de livraison, puis les referme", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Écarts de l'avis ASN-0001" }));
    const detail = await screen.findByRole("region", { name: "Avis ASN-0001 comparé à sa commande" });

    // Act
    await utilisateur.click(within(detail).getByRole("button", { name: "Fermer les écarts" }));

    // Assert
    expect(screen.queryByRole("region", { name: "Avis ASN-0001 comparé à sa commande" })).not.toBeInTheDocument();
  });

  it("explique chaque écart par ses lignes commandée et annoncée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Écarts de l'avis ASN-0001" }));

    // Assert
    const detail = await screen.findByRole("region", { name: "Avis ASN-0001 comparé à sa commande" });
    expect(detail).toHaveTextContent("Écarts avec la commande C-2026-0041 ; livraison prévue : 2026-12-08.");
    expect(detail).toHaveTextContent(/Quantité différenteDN-44120 — Poitrine de poulet \(3\)DN-44120 \(2\)-1/);
    expect(detail).toHaveTextContent(/SubstitutionDN-20410 — Riz \(1\)DN-90000 \(1\)0/);
    expect(detail).toHaveTextContent(/ManquantDN-30000 — Lentilles \(2\)——/);
    expect(detail).toHaveTextContent(/Non commandé—DN-77000 \(1\)—/);
  });

  it("dit un avis conforme à sa commande, sans livraison prévue", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Écarts de l'avis ASN-0002" }));

    // Assert
    const detail = await screen.findByRole("region", { name: "Avis ASN-0002 comparé à sa commande" });
    expect(detail).toHaveTextContent("Conforme à la commande C-2026-0040 ; livraison prévue : —.");
  });

  it("refuse plus de vingt hôtes en nommant le champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier les hôtes autorisés" }));
    const modale = await screen.findByRole("dialog", { name: "Modifier les hôtes autorisés" });
    await utilisateur.click(within(modale).getByLabelText("Hôtes autorisés, un par ligne"));
    await utilisateur.paste(Array.from({ length: 21 }, (_, rang) => `h${String(rang)}.example`).join("\n"));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les hôtes" }));

    // Assert
    expect(await within(modale).findByText("Au plus 20 hôtes autorisés")).toBeInTheDocument();
  });

  it("parcourt les onglets au clavier : Fin, Début, et ignore une autre touche", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    (await screen.findByRole("tab", { name: "Connecteurs" })).focus();
    await utilisateur.keyboard("{End}");
    await utilisateur.keyboard("{Home}");

    // Act
    await utilisateur.keyboard("a");

    // Assert
    expect(screen.getByRole("tab", { name: "Connecteurs", selected: true })).toHaveFocus();
  });

  it("filtre les avis par numéro de commande", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await screen.findByText("2 avis");

    // Act
    await utilisateur.type(screen.getByLabelText("Numéro de commande"), "C-2026-0040");

    // Assert
    expect(await screen.findByText("1 avis")).toBeInTheDocument();
  });

  it("lit le journal d'un fournisseur puis revient à tous", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Journal de Denrées du nord" }));
    expect(await screen.findByRole("heading", { name: "Journal des échanges de Denrées du nord" })).toBeInTheDocument();

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Voir tous les fournisseurs" }));

    // Assert
    expect(await screen.findByRole("heading", { name: "Journal des échanges" })).toBeInTheDocument();
  });

  it("passe à l'onglet de la reprise au clavier, le dernier depuis le premier", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    const onglet = await screen.findByRole("tab", { name: "Connecteurs" });
    onglet.focus();

    // Act
    await utilisateur.keyboard("{ArrowLeft}");

    // Assert
    expect(screen.getByRole("tab", { name: "Reprise des données", selected: true })).toHaveFocus();
    expect(await screen.findByRole("heading", { name: "Lots de reprise" })).toBeInTheDocument();
  });

  it("ouvre l'onglet de la reprise d'un clic et le garde dans l'adresse", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendre();

    // Act
    await utilisateur.click(await screen.findByRole("tab", { name: "Reprise des données" }));

    // Assert
    expect(await screen.findByRole("heading", { name: "Lots de reprise" })).toBeInTheDocument();
    expect(routeur.state.location.search).toBe("?onglet=reprise");
  });

  it("annonce une panne de lecture", async () => {
    // Act
    rendre(new EchangesMemoire({ panne: new ErreurApi(503, "commun.erreur-interne") }));

    // Assert
    expect((await screen.findAllByRole("alert")).length).toBeGreaterThan(0);
  });

  it("dit qu'aucun hôte n'est autorisé et un connecteur inactif, à la demande", async () => {
    // Arrange
    const echanges = new EchangesMemoire({ hotes: [] });
    await echanges.reglerConnecteur("frn-sud", { protocole: "demonstration", adresse: null, secret: null, capacites: ["AVIS"],
      frequenceHeures: 0, actif: false }, 0);

    // Act
    rendre(echanges);

    // Assert
    expect(await screen.findByText("Aucun hôte autorisé : seul le connecteur de démonstration, sans réseau, peut être réglé.")).toBeInTheDocument();
    const rangee = (await screen.findByRole("cell", { name: "Distribution du sud" })).closest("tr") as HTMLElement;
    expect(rangee).toHaveTextContent(/Inactif/);
    expect(rangee).toHaveTextContent(/À la demande/);
    expect(within(rangee).queryByRole("button", { name: /Tirer/ })).not.toBeInTheDocument();
  });
});
