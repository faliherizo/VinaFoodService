import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConnexionMemoire, jetonDeTest } from "../../../test/ConnexionMemoire";
import { ConnexionLocaleMemoire } from "../../../test/ConnexionLocaleMemoire";
import { FournisseurIdentiteMemoire } from "../../../test/FournisseurIdentiteMemoire";
import { rendreRoute } from "../../../test/rendu";
import { sessionOnglet } from "../../../test/sessionOnglet";

const ATTENTE = { timeout: 5000 };
const CIBLE = { emetteur: "https://login.exemple.test/a/v2.0", client: "client-a", etendue: "api://a/acces_application" };

function retour(connexion: ConnexionMemoire) {
  const identite = new FournisseurIdentiteMemoire();
  identite.jetonEchange = jetonDeTest({ iss: CIBLE.emetteur, exp: 4_102_444_800 });
  identite.retour = "/administration/catalogues";
  return rendreRoute("/connexion/organisation?code=c-1&state=e-1", { session: sessionOnglet(""), connexion, fournisseurIdentite: identite });
}

describe("Connexion par le lien direct d'une organisation (MT-12 a)", () => {
  afterEach(() => { vi.unstubAllGlobals(); });

  it("redirige vers le fournisseur de l'organisation avec son étendue d'API", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    vi.stubGlobal("location", { assign: vi.fn(), origin: "http://localhost" });
    const connexion = new ConnexionMemoire();
    connexion.organisationsConnues = [{ code: "cisss", nom: "CISSS de l'Outaouais", cible: CIBLE }];
    const identite = new FournisseurIdentiteMemoire();
    const { container } = rendreRoute("/connexion?organisation=cisss&retour=%2Falertes", { session: sessionOnglet(""), connexion,
      fournisseurIdentite: identite });
    const bouton = await screen.findByRole("button", { name: "Se connecter avec le compte de l'organisation" }, ATTENTE);
    expect(screen.getByRole("heading", { level: 2, name: "CISSS de l'Outaouais" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(bouton);

    // Assert
    expect(identite.cibles).toEqual([CIBLE]);
    expect(identite.demandes).toEqual(["/alertes"]);
  });

  it("répond de même à un code inconnu, sans rien proposer", async () => {
    // Act
    rendreRoute("/connexion?organisation=inconnue", { session: sessionOnglet(""), connexion: new ConnexionMemoire(),
      fournisseurIdentite: new FournisseurIdentiteMemoire() });

    // Assert
    expect(await screen.findByRole("alert", undefined, ATTENTE)).toHaveTextContent("Organisation introuvable");
    expect(screen.queryByRole("button", { name: "Se connecter avec le compte de l'organisation" })).not.toBeInTheDocument();
  });

  it("dit à une personne sans compte qu'elle n'a accès à rien, puis la rattache par invitation (CA-4, CA-8)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const connexion = new ConnexionMemoire();
    connexion.estCompteRattache = false;
    const { container } = retour(connexion);
    const formulaire = await screen.findByRole("heading", { name: "Aucun compte dans l'application" }, ATTENTE);
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(screen.getByLabelText("Code d'invitation"), "perime");
    await utilisateur.click(screen.getByRole("button", { name: "Utiliser l'invitation" }));
    expect(await screen.findByText(/Invitation invalide, déjà utilisée ou expirée/u)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.clear(screen.getByLabelText("Code d'invitation"));
    await utilisateur.type(screen.getByLabelText("Code d'invitation"), " valide ");

    // Act
    await utilisateur.click(within(formulaire.closest("section") ?? document.body).getByRole("button", { name: "Utiliser l'invitation" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Catalogues et correspondances" }, ATTENTE)).toBeInTheDocument();
    expect(connexion.codesInvitation).toEqual(["perime", "valide"]);
  });

  it("ouvre directement la page demandée pour une personne rattachée", async () => {
    // Act
    retour(new ConnexionMemoire());

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Catalogues et correspondances" }, ATTENTE)).toBeInTheDocument();
  });

  it("propose les seules organisations visibles, puis mène au lien direct de celle choisie (MT-12 b, CA-5, CA-6)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const connexion = new ConnexionMemoire();
    connexion.organisationsConnues = [{ code: "cisss", nom: "CISSS de l'Outaouais", cible: CIBLE },
      { code: "masquee", nom: "Organisation masquée", cible: CIBLE }];
    connexion.visibles = ["cisss"];
    const { container } = rendreRoute("/connexion?retour=%2Falertes", { session: sessionOnglet(""), connexion,
      fournisseurIdentite: new FournisseurIdentiteMemoire() });
    const liste = await screen.findByLabelText("Organisation", {}, ATTENTE);
    expect(within(liste).queryByRole("option", { name: "Organisation masquée" })).not.toBeInTheDocument();
    await utilisateur.click(screen.getByRole("button", { name: "Continuer" }));
    expect(await violations(container)).toEqual([]);
    await utilisateur.selectOptions(liste, "CISSS de l'Outaouais");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Continuer" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 2, name: "CISSS de l'Outaouais" }, ATTENTE)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("ne propose aucune liste quand aucune organisation n'est visible", async () => {
    // Act
    rendreRoute("/connexion", { session: sessionOnglet(""), connexion: new ConnexionMemoire(), fournisseurIdentite: new FournisseurIdentiteMemoire() });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Connexion" }, ATTENTE)).toBeInTheDocument();
    expect(screen.queryByLabelText("Organisation")).not.toBeInTheDocument();
  });

  it("annonce un fournisseur injoignable et permet de réessayer", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const connexion = new ConnexionMemoire();
    connexion.organisationsConnues = [{ code: "cisss", nom: "CISSS de l'Outaouais", cible: CIBLE }];
    const identite = new FournisseurIdentiteMemoire();
    identite.estAdresseRefusee = true;
    const { container } = rendreRoute("/connexion?organisation=cisss", { session: sessionOnglet(""), connexion, fournisseurIdentite: identite });
    const bouton = await screen.findByRole("button", { name: "Se connecter avec le compte de l'organisation" }, ATTENTE);

    // Act
    await utilisateur.click(bouton);

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Le fournisseur d'identité de votre organisation ne répond pas.");
    expect(bouton).toBeEnabled();
    expect(await violations(container)).toEqual([]);
  });

  it("explique une panne de l'API à la lecture de l'organisation", async () => {
    // Act
    rendreRoute("/connexion?organisation=panne", { session: sessionOnglet(""), connexion: new ConnexionMemoire(),
      fournisseurIdentite: new FournisseurIdentiteMemoire() });

    // Assert
    expect(await screen.findByRole("alert", undefined, ATTENTE)).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Se connecter avec le compte de l'organisation" })).not.toBeInTheDocument();
  });
});

describe("Connexion par compte local (VM-02, CA-1, CA-2, CA-9)", () => {
  it("ouvre la session du compte local, mot de passe collé, puis revient à la page demandée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/connexion?retour=%2Fadministration%2Fcatalogues", { session: sessionOnglet(""), connexion: new ConnexionMemoire(),
      connexionLocale: new ConnexionLocaleMemoire(), fournisseurIdentite: new FournisseurIdentiteMemoire() });
    const section = (await screen.findByRole("heading", { level: 2, name: "Compte local" }, ATTENTE)).closest("section") ?? document.body;
    const motDePasse = within(section).getByLabelText("Mot de passe");
    expect(motDePasse).toHaveAttribute("type", "password");
    expect(motDePasse).toHaveAttribute("autocomplete", "current-password");
    expect(within(section).getByLabelText("Identifiant")).toHaveAttribute("autocomplete", "username");
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(within(section).getByLabelText("Code de l'organisation"), "cisss");
    await utilisateur.type(within(section).getByLabelText("Identifiant"), "mtremblay");
    await utilisateur.click(motDePasse);
    await utilisateur.paste("Secret-123");

    // Act
    await utilisateur.click(within(section).getByRole("button", { name: "Se connecter avec le compte local" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Catalogues et correspondances" }, ATTENTE)).toBeInTheDocument();
  });

  it("refuse d'un message unique, sans dire si le compte existe", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/connexion?organisation=cisss", { session: sessionOnglet(""), connexion: new ConnexionMemoire(),
      connexionLocale: new ConnexionLocaleMemoire(), fournisseurIdentite: new FournisseurIdentiteMemoire() });
    const section = (await screen.findByRole("heading", { level: 2, name: "Compte local" }, ATTENTE)).closest("section") ?? document.body;
    await utilisateur.type(within(section).getByLabelText("Identifiant"), "mtremblay");
    await utilisateur.type(within(section).getByLabelText("Mot de passe"), "Mauvais-123");

    // Act
    await utilisateur.click(within(section).getByRole("button", { name: "Se connecter avec le compte local" }));

    // Assert
    expect(await within(section).findByRole("alert")).toHaveTextContent("Connexion refusée : vérifiez l'organisation, l'identifiant et le mot de passe.");
    expect(within(section).getByRole("button", { name: "Se connecter avec le compte local" })).toBeEnabled();
    expect(await violations(container)).toEqual([]);
  });

  it("dit chaque erreur sous son champ, liée et signalée, et place le focus sur le premier champ en erreur (WCAG 3.3.1)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/connexion", { session: sessionOnglet(""), connexion: new ConnexionMemoire(),
      connexionLocale: new ConnexionLocaleMemoire(), fournisseurIdentite: new FournisseurIdentiteMemoire() });
    const section = (await screen.findByRole("heading", { level: 2, name: "Compte local" }, ATTENTE)).closest("section") ?? document.body;
    await utilisateur.type(within(section).getByLabelText("Code de l'organisation"), "CISSS !");

    // Act
    await utilisateur.click(within(section).getByRole("button", { name: "Se connecter avec le compte local" }));

    // Assert
    expect(await within(section).findByRole("alert")).toHaveTextContent("Certaines valeurs sont invalides.");
    const [organisation, identifiant, motDePasse] = ["Code de l'organisation", "Identifiant", "Mot de passe"]
      .map((libelle) => within(section).getByLabelText(libelle));
    expect([organisation, identifiant, motDePasse].map((champ) => champ?.getAttribute("aria-invalid"))).toEqual(["true", "true", "true"]);
    expect(organisation).toHaveAccessibleDescription("Saisissez le code de votre organisation : lettres minuscules, chiffres et trait d'union.");
    expect(identifiant).toHaveAccessibleDescription("Saisissez l'identifiant de connexion, sans espace.");
    expect(motDePasse).toHaveAccessibleDescription("Saisissez un mot de passe.");
    expect(organisation).toHaveFocus();
    expect(await violations(container)).toEqual([]);
  });

  it.each([["debit", "Trop de tentatives : réessayez dans quelques instants."],
    ["saturee", "Service momentanément saturé : réessayez dans quelques instants."]])(
    "explique un refus temporaire de l'organisation %s sans désigner de champ", async (organisation, message) => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(`/connexion?organisation=${organisation}`, { session: sessionOnglet(""), connexion: new ConnexionMemoire(),
      connexionLocale: new ConnexionLocaleMemoire(), fournisseurIdentite: new FournisseurIdentiteMemoire() });
    const section = (await screen.findByRole("heading", { level: 2, name: "Compte local" }, ATTENTE)).closest("section") ?? document.body;
    await utilisateur.type(within(section).getByLabelText("Identifiant"), "mtremblay");
    await utilisateur.type(within(section).getByLabelText("Mot de passe"), "Secret-123");

    // Act
    await utilisateur.click(within(section).getByRole("button", { name: "Se connecter avec le compte local" }));

    // Assert
    expect(await within(section).findByRole("alert")).toHaveTextContent(message);
    expect(within(section).getByLabelText("Identifiant")).toHaveAttribute("aria-invalid", "false");
    expect(await violations(container)).toEqual([]);
  });

  it("reprend l'organisation du lien direct et la conserve vers « Mot de passe oublié ? »", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/connexion?organisation=cisss", { session: sessionOnglet(""), connexion: new ConnexionMemoire(),
      connexionLocale: new ConnexionLocaleMemoire(), fournisseurIdentite: new FournisseurIdentiteMemoire() });
    expect(await screen.findByLabelText("Code de l'organisation", {}, ATTENTE)).toHaveValue("cisss");

    // Act
    await utilisateur.click(screen.getByRole("link", { name: "Mot de passe oublié ?" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Mot de passe oublié" }, ATTENTE)).toBeInTheDocument();
    expect(screen.getByLabelText("Code de l'organisation")).toHaveValue("cisss");
  });
});
