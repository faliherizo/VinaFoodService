import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConnexionLocaleMemoire, JETON_LIEN_VALIDE, JETON_MAL_FORME } from "../../../test/ConnexionLocaleMemoire";
import { rendreRoute } from "../../../test/rendu";
import { sessionOnglet } from "../../../test/sessionOnglet";

const ATTENTE = { timeout: 5000 };

function ouvrir(chemin: string, connexionLocale = new ConnexionLocaleMemoire(), langue?: string) {
  return rendreRoute(chemin, langue === undefined ? { session: sessionOnglet(""), connexionLocale }
    : { session: sessionOnglet(""), connexionLocale, langue });
}

async function saisir(motDePasse: string, confirmation: string) {
  const utilisateur = userEvent.setup();
  await utilisateur.type(await screen.findByLabelText("Nouveau mot de passe", {}, ATTENTE), motDePasse);
  await utilisateur.type(screen.getByLabelText("Confirmation du nouveau mot de passe"), confirmation);
  return utilisateur;
}

describe("Nouveau mot de passe par le lien reçu (VM-02, CA-4, CA-6, CA-9)", () => {
  it("annonce les règles avant la saisie, puis enregistre le mot de passe et mène à la connexion", async () => {
    // Arrange
    const connexionLocale = new ConnexionLocaleMemoire();
    const { container } = ouvrir(`/connexion/reinitialisation?organisation=cisss#jeton=${JETON_LIEN_VALIDE}`, connexionLocale);
    const champ = await screen.findByLabelText("Nouveau mot de passe", {}, ATTENTE);
    const regles = document.getElementById(champ.getAttribute("aria-describedby") ?? "");
    expect(regles).toHaveTextContent("compter au moins 10 caractères ;");
    expect(regles).toHaveTextContent("ne pas contenir votre identifiant.");
    expect(champ).toHaveAttribute("type", "password");
    expect(champ).toHaveAttribute("autocomplete", "new-password");
    expect(await violations(container)).toEqual([]);
    const utilisateur = userEvent.setup();
    await utilisateur.click(champ);
    await utilisateur.paste("Nouveau-Secret-42");
    await utilisateur.click(screen.getByLabelText("Confirmation du nouveau mot de passe"));
    await utilisateur.paste("Nouveau-Secret-42");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer le mot de passe" }));

    // Assert
    expect(await screen.findByText("Votre mot de passe est enregistré. Vous pouvez maintenant vous connecter.")).toBeInTheDocument();
    expect(connexionLocale.definitions).toEqual([{ organisation: "cisss", jeton: JETON_LIEN_VALIDE, motDePasse: "Nouveau-Secret-42" }]);
    expect(screen.getByRole("link", { name: "Aller à la connexion" })).toHaveAttribute("href", "/connexion?organisation=cisss");
    expect(screen.queryByLabelText("Nouveau mot de passe")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("refuse une confirmation différente sans rien envoyer", async () => {
    // Arrange
    const connexionLocale = new ConnexionLocaleMemoire();
    const { container } = ouvrir(`/connexion/reinitialisation?organisation=cisss#jeton=${JETON_LIEN_VALIDE}`, connexionLocale);
    const utilisateur = await saisir("Nouveau-Secret-42", "Nouveau-Secret-43");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer le mot de passe" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("La confirmation ne correspond pas au nouveau mot de passe");
    expect(screen.getByLabelText("Confirmation du nouveau mot de passe")).toHaveAttribute("aria-invalid", "true");
    expect(connexionLocale.definitions).toEqual([]);
    expect(await violations(container)).toEqual([]);
  });

  it("nomme chaque règle non respectée", async () => {
    // Arrange
    const { container } = ouvrir(`/connexion/reinitialisation?organisation=cisss#jeton=${JETON_LIEN_VALIDE}`);
    const utilisateur = await saisir("court", "court");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer le mot de passe" }));

    // Assert
    const alerte = await screen.findByRole("alert");
    const regles = ["Le mot de passe doit compter au moins 10 caractères.", "Ajoutez au moins une lettre majuscule.", "Ajoutez au moins un chiffre."];
    expect(within(alerte).getAllByRole("listitem").map((element) => element.textContent)).toEqual(regles);
    const champ = screen.getByLabelText("Nouveau mot de passe");
    expect(champ).toHaveAttribute("aria-invalid", "true");
    const [annoncees, erreurs] = (champ.getAttribute("aria-describedby") ?? "").split(" ").map((id) => document.getElementById(id));
    expect(annoncees).toHaveTextContent("Votre nouveau mot de passe doit :");
    expect(within(erreurs ?? document.body).getAllByRole("listitem").map((element) => element.textContent)).toEqual(regles);
    expect(champ).toHaveFocus();
    expect(await violations(container)).toEqual([]);
  });

  it("dit un lien mal formé par un message général, sans désigner de champ, et mène à la demande d'un nouveau lien", async () => {
    // Arrange
    const { container } = ouvrir(`/connexion/reinitialisation?organisation=cisss#jeton=${JETON_MAL_FORME}`);
    const utilisateur = await saisir("Nouveau-Secret-42", "Nouveau-Secret-42");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer le mot de passe" }));

    // Assert
    const alerte = await screen.findByRole("alert");
    expect(alerte).toHaveTextContent("Ce lien est incomplet : ouvrez tel quel le lien reçu par courriel, ou demandez-en un nouveau.");
    expect(within(alerte).getByRole("link", { name: "Demander un nouveau lien" }))
      .toHaveAttribute("href", "/connexion/mot-de-passe-oublie?organisation=cisss");
    expect(screen.getByLabelText("Nouveau mot de passe")).toHaveAttribute("aria-invalid", "false");
    expect(await violations(container)).toEqual([]);
  });

  it("remplace le refus précédent par celui de la confirmation différente", async () => {
    // Arrange
    ouvrir(`/connexion/reinitialisation?organisation=cisss#jeton=${JETON_LIEN_VALIDE}`);
    const utilisateur = await saisir("court", "court");
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer le mot de passe" }));
    await screen.findByText("Ajoutez au moins un chiffre.", { selector: ".erreur-champ li" });
    await utilisateur.type(screen.getByLabelText("Confirmation du nouveau mot de passe"), "x");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer le mot de passe" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("La confirmation ne correspond pas au nouveau mot de passe");
    expect(screen.getByLabelText("Nouveau mot de passe")).toHaveAttribute("aria-invalid", "false");
    expect(screen.queryByText("Ajoutez au moins un chiffre.")).not.toBeInTheDocument();
  });

  it("dit qu'un lien a expiré ou déjà servi et mène à la demande d'un nouveau lien", async () => {
    // Arrange
    const { container } = ouvrir("/connexion/reinitialisation?organisation=cisss#jeton=deja-utilise");
    const utilisateur = await saisir("Nouveau-Secret-42", "Nouveau-Secret-42");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer le mot de passe" }));

    // Assert
    const alerte = await screen.findByRole("alert");
    expect(alerte).toHaveTextContent("Ce lien a expiré ou a déjà été utilisé.");
    expect(within(alerte).getByRole("link", { name: "Demander un nouveau lien" }))
      .toHaveAttribute("href", "/connexion/mot-de-passe-oublie?organisation=cisss");
    expect(await violations(container)).toEqual([]);
  });

  it.each(["panne-api", "panne-reseau"])("explique une panne (%s) par un message générique", async (jeton) => {
    // Arrange
    const { container } = ouvrir(`/connexion/reinitialisation?organisation=cisss#jeton=${jeton}`);
    const utilisateur = await saisir("Nouveau-Secret-42", "Nouveau-Secret-42");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer le mot de passe" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Une erreur inattendue s'est produite.");
    expect(await violations(container)).toEqual([]);
  });

  it.each([["/connexion/reinitialisation?organisation=cisss", "/connexion/mot-de-passe-oublie?organisation=cisss"],
    ["/connexion/reinitialisation?organisation=cisss#jeton=", "/connexion/mot-de-passe-oublie?organisation=cisss"],
    ["/connexion/reinitialisation#jeton=lien-valide", "/connexion/mot-de-passe-oublie"]])(
    "signale le lien incomplet %s et propose d'en demander un nouveau (%s)", async (chemin, demande) => {
    // Act
    const { container } = ouvrir(chemin);

    // Assert
    const alerte = await screen.findByRole("alert", undefined, ATTENTE);
    expect(alerte).toHaveTextContent("Ce lien est incomplet");
    expect(within(alerte).getByRole("link", { name: "Demander un nouveau lien" })).toHaveAttribute("href", demande);
    expect(screen.queryByLabelText("Nouveau mot de passe")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("explique une politique illisible sans proposer la saisie", async () => {
    // Act
    ouvrir(`/connexion/reinitialisation?organisation=panne#jeton=${JETON_LIEN_VALIDE}`);

    // Assert
    expect(await screen.findByRole("alert", undefined, ATTENTE)).toHaveTextContent("Une erreur inattendue s'est produite.");
    expect(screen.queryByLabelText("Nouveau mot de passe")).not.toBeInTheDocument();
  });

  it("annonce les règles en anglais (en-CA)", async () => {
    // Act
    ouvrir(`/connexion/reinitialisation?organisation=cisss#jeton=${JETON_LIEN_VALIDE}`, new ConnexionLocaleMemoire(), "en-CA");

    // Assert
    expect(await screen.findByText("be at least 10 characters long;", {}, ATTENTE)).toBeInTheDocument();
    expect(screen.getByRole("heading", { level: 1, name: "New password" })).toBeInTheDocument();
  });
});
