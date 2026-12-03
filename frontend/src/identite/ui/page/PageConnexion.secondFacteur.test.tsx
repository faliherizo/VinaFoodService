import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConnexionAnnuaireMemoire } from "../../../test/ConnexionAnnuaireMemoire";
import { ConnexionLocaleMemoire } from "../../../test/ConnexionLocaleMemoire";
import { ConnexionMemoire } from "../../../test/ConnexionMemoire";
import { FournisseurIdentiteMemoire } from "../../../test/FournisseurIdentiteMemoire";
import { rendreRoute } from "../../../test/rendu";
import { CODE_JUSTE, SecondFacteurMemoire } from "../../../test/SecondFacteurMemoire";
import { sessionOnglet } from "../../../test/sessionOnglet";

const ATTENTE = { timeout: 5000 };
const BOUTON_LOCAL = "Se connecter avec le compte local";
const BOUTON_ANNUAIRE = "Se connecter avec le compte de l'établissement";

function connexion(chemin: string, secondFacteur = new SecondFacteurMemoire(), connexionAnnuaire = new ConnexionAnnuaireMemoire()) {
  return rendreRoute(chemin, { session: sessionOnglet(""), connexion: new ConnexionMemoire(), connexionLocale: new ConnexionLocaleMemoire(),
    connexionAnnuaire, secondFacteur, fournisseurIdentite: new FournisseurIdentiteMemoire() });
}

/** Section de la connexion par mot de passe, repérée par son titre. */
async function section(titre: string): Promise<HTMLElement> {
  return (await screen.findByRole("heading", { level: 2, name: titre }, ATTENTE)).closest("section") ?? document.body;
}

/** Identifiant et mot de passe saisis (le mot de passe collé, WCAG 3.3.8), puis la connexion demandée. */
async function seConnecter(zone: HTMLElement, identifiant: string, motDePasse: string, bouton: string): Promise<void> {
  const utilisateur = userEvent.setup();
  await utilisateur.type(within(zone).getByLabelText("Identifiant"), identifiant);
  await utilisateur.click(within(zone).getByLabelText("Mot de passe"));
  await utilisateur.paste(motDePasse);
  await utilisateur.click(within(zone).getByRole("button", { name: bouton }));
}

/** Formulaire du mot de passe d'une organisation hors réseau franchi : l'étape du second facteur est affichée. */
async function etapeSecondFacteur(secondFacteur = new SecondFacteurMemoire()) {
  const rendu = connexion("/connexion?organisation=externe&retour=%2Fadministration%2Fcatalogues", secondFacteur);
  const zone = await section("Identifiant et mot de passe");
  await seConnecter(zone, "mtremblay", "Secret-123", BOUTON_LOCAL);
  const champ = await screen.findByLabelText("Code de vérification", {}, ATTENTE);
  return { ...rendu, champ, zone };
}

describe("Connexion : choix du mode (VM-06, CA-1, CA-2)", () => {
  it("propose les deux comptes quand l'organisation offre les deux, puis ouvre la session par l'annuaire", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const annuaire = new ConnexionAnnuaireMemoire();
    const { container } = connexion("/connexion?organisation=cisss&retour=%2Fadministration%2Fcatalogues", new SecondFacteurMemoire(), annuaire);
    const zone = await section("Identifiant et mot de passe");
    const groupe = within(zone).getByRole("group", { name: "Type de compte" });
    expect(within(groupe).getByRole("radio", { name: "Compte local" })).toBeChecked();
    expect(await violations(container)).toEqual([]);
    await utilisateur.click(within(groupe).getByRole("radio", { name: "Compte de l'établissement (Active Directory)" }));
    expect(within(zone).queryByRole("link", { name: "Mot de passe oublié ?" })).not.toBeInTheDocument();

    // Act
    await seConnecter(zone, "jad", "Secret-AD-1", BOUTON_ANNUAIRE);

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Catalogues et correspondances" }, ATTENTE)).toBeInTheDocument();
    expect(annuaire.ouvertures).toEqual([{ organisation: "cisss", identifiant: "jad", motDePasse: "Secret-AD-1" }]);
  });

  it("présente directement le compte de l'établissement quand l'organisation n'offre que l'annuaire", async () => {
    // Act
    const { container } = connexion("/connexion?organisation=ad");

    // Assert
    const zone = await section("Compte de l'établissement");
    expect(within(zone).queryByRole("group", { name: "Type de compte" })).not.toBeInTheDocument();
    expect(within(zone).getByRole("button", { name: BOUTON_ANNUAIRE })).toBeInTheDocument();
    expect(within(zone).queryByRole("link", { name: "Mot de passe oublié ?" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("relit les modes quand le code d'organisation saisi change", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    connexion("/connexion");
    const zone = await section("Compte local");
    await utilisateur.type(within(zone).getByLabelText("Code de l'organisation"), "cisss");

    // Act
    await utilisateur.tab();

    // Assert
    expect(await within(zone).findByRole("group", { name: "Type de compte" })).toBeInTheDocument();
  });

  it.each([["indisponible", "Annuaire de l'établissement indisponible, réessayez plus tard."],
    ["cisss", "Connexion refusée : vérifiez l'organisation, l'identifiant et le mot de passe."]])(
    "explique le refus de l'annuaire pour l'organisation %s (CA-6)", async (organisation, message) => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = connexion(`/connexion?organisation=${organisation}`);
    const zone = await section("Identifiant et mot de passe");
    await utilisateur.click(within(zone).getByRole("radio", { name: "Compte de l'établissement (Active Directory)" }));

    // Act
    await seConnecter(zone, "jad", "Mauvais-1", BOUTON_ANNUAIRE);

    // Assert
    expect(await within(zone).findByRole("alert")).toHaveTextContent(message);
    expect(await violations(container)).toEqual([]);
  });

  it("explique qu'il faut activer le second facteur depuis le réseau de l'établissement (403, CA-11)", async () => {
    // Arrange
    const { container } = connexion("/connexion?organisation=non-enrole");
    const zone = await section("Identifiant et mot de passe");

    // Act
    await seConnecter(zone, "mtremblay", "Secret-123", BOUTON_LOCAL);

    // Assert
    expect(await within(zone).findByRole("alert")).toHaveTextContent(
      "Le second facteur est exigé hors du réseau de l'établissement ; activez-le depuis le réseau de l'établissement ou demandez à l'administrateur.");
    expect(screen.queryByLabelText("Code de vérification")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });
});

describe("Connexion : étape du second facteur (VM-06, CA-7 à CA-9)", () => {
  it("demande le code hors réseau, champ focalisé, clavier texte (codes de secours) et code à usage unique", async () => {
    // Act
    const { container, champ } = await etapeSecondFacteur();

    // Assert
    expect(screen.getByRole("heading", { level: 3, name: "Code de vérification requis" })).toBeInTheDocument();
    expect(champ).toHaveFocus();
    expect(champ).toHaveAttribute("inputmode", "text");
    expect(champ).toHaveAttribute("autocomplete", "one-time-code");
    expect(champ).not.toHaveAttribute("maxlength");
    expect(champ).toHaveAccessibleDescription("6 chiffres de votre application d'authentification, ou un code de secours.");
    expect(champ).toHaveAttribute("aria-invalid", "false");
    expect(await violations(container)).toEqual([]);
  });

  it("dit un code faux sous le champ, lié et annoncé, et garde le défi utilisable", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const secondFacteur = new SecondFacteurMemoire();
    const { container, champ, zone } = await etapeSecondFacteur(secondFacteur);
    await utilisateur.paste("654 321");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Vérifier" }));

    // Assert
    const erreur = await within(zone).findByRole("alert");
    expect(erreur).toHaveTextContent("Code invalide : vérifiez le code affiché par votre application, ou utilisez un code de secours.");
    expect(champ).toHaveAttribute("aria-invalid", "true");
    expect(champ).toHaveAccessibleDescription(/6 chiffres .* Code invalide/u);
    expect(champ).toHaveFocus();
    expect(secondFacteur.verifications).toEqual([{ organisation: "externe", defi: "defi-valide", code: "654321" }]);
    expect(await violations(container)).toEqual([]);
  });

  it("dit un code mal formé (400 sur le champ code) sous le champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { champ, zone } = await etapeSecondFacteur();
    await utilisateur.type(champ, "12");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Vérifier" }));

    // Assert
    expect(await within(zone).findByRole("alert")).toHaveTextContent("Saisissez les 6 chiffres de votre application, ou un code de secours.");
    expect(champ).toHaveAttribute("aria-invalid", "true");
  });

  it("ouvre la session avec le bon code, puis revient à la page demandée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { champ } = await etapeSecondFacteur();
    await utilisateur.type(champ, CODE_JUSTE);

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Vérifier" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Catalogues et correspondances" }, ATTENTE)).toBeInTheDocument();
  });

  it("ramène au mot de passe quand le défi ne vaut plus, organisation conservée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const secondFacteur = new SecondFacteurMemoire();
    secondFacteur.estDefiExpire = true;
    const { container, champ, zone } = await etapeSecondFacteur(secondFacteur);
    await utilisateur.type(champ, CODE_JUSTE);

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Vérifier" }));

    // Assert
    expect(await within(zone).findByRole("alert")).toHaveTextContent(
      "Le délai de vérification est écoulé ou le nombre d'essais est atteint : saisissez de nouveau votre mot de passe.");
    expect(screen.getByLabelText("Code de l'organisation")).toHaveValue("externe");
    expect(screen.queryByLabelText("Code de vérification")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("recommence au mot de passe à la demande, sans message d'erreur", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { zone } = await etapeSecondFacteur();

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Recommencer" }));

    // Assert
    expect(await section("Identifiant et mot de passe")).toBeInTheDocument();
    expect(screen.getByLabelText("Code de l'organisation")).toHaveValue("externe");
    expect(within(zone).queryByRole("alert")).not.toBeInTheDocument();
  });

  it("annonce un refus qui ne tient pas au code par l'alerte commune", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const secondFacteur = new SecondFacteurMemoire();
    secondFacteur.verifier = () => Promise.reject(new TypeError("Failed to fetch"));
    const { champ, zone } = await etapeSecondFacteur(secondFacteur);
    await utilisateur.type(champ, CODE_JUSTE);

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Vérifier" }));

    // Assert
    expect(await within(zone).findByRole("alert")).toHaveTextContent("Une erreur");
    expect(champ).toHaveAttribute("aria-invalid", "false");
  });
});
