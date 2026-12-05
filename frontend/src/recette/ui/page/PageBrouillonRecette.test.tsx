import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { RecetteMemoire, SAUTE, type RecetteStockee } from "../../../test/RecetteMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { DenreeProposee, SaisieBrouillon, Substitutions, VersionRecette } from "../../domaine/modele/Recette";

const POUDING = "/planification/recettes/r-pouding";
const BROUILLON = `${POUDING}/brouillon`;
const TITRE = "Brouillon de Pouding aux biscuits — version 2";

type Utilisateur = ReturnType<typeof userEvent.setup>;

/** Doublure dont une lecture ou une écriture échoue, pour les refus que le jeu de données ne produit pas. */
class RecetteEnPanne extends RecetteMemoire {
  constructor(private readonly pannes: { readonly version?: Error; readonly denrees?: Error; readonly brouillon?: Error }) {
    super();
  }

  override lireVersion(id: string, numero: number, portions: number | null, substitutions: Substitutions): Promise<VersionRecette> {
    return this.pannes.version === undefined ? super.lireVersion(id, numero, portions, substitutions) : Promise.reject(this.pannes.version);
  }

  override proposerDenrees(recherche: string): Promise<readonly DenreeProposee[]> {
    return this.pannes.denrees === undefined ? super.proposerDenrees(recherche) : Promise.reject(this.pannes.denrees);
  }

  override modifierBrouillon(id: string, saisie: SaisieBrouillon, version: number): Promise<void> {
    return this.pannes.brouillon === undefined ? super.modifierBrouillon(id, saisie, version) : Promise.reject(this.pannes.brouillon);
  }
}

function proposeur(): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "recette.lire", "recette.proposer"];
  return configuration;
}

/**
 * Requêtes par libellé plutôt que par rôle : le formulaire du brouillon est grand, et le calcul des rôles accessibles de tout le DOM
 * à chaque requête dépasse le délai d'un test quand la suite complète tourne en parallèle.
 */
function bouton(nom: string): HTMLElement {
  return screen.queryByLabelText(nom, { selector: "button" }) ?? screen.getByText(nom, { selector: "button" });
}

async function trouverBouton(nom: string): Promise<HTMLElement> {
  return screen.findByText(nom, { selector: "button" }, { timeout: 5000 });
}

function groupe(legende: string): HTMLElement {
  return screen.getByText(legende, { selector: "legend" }).closest("fieldset") as HTMLElement;
}

function ingredient(rang: number): HTMLElement {
  return groupe(`Ingrédient ${String(rang)}`);
}

async function formulairePret(): Promise<void> {
  await trouverBouton("Enregistrer le brouillon");
}

async function enregistrer(utilisateur: Utilisateur): Promise<void> {
  await utilisateur.click(bouton("Enregistrer le brouillon"));
}

async function chercherDenree(utilisateur: Utilisateur, rang: number, recherche: string): Promise<void> {
  await utilisateur.click(bouton(`Choisir la denrée de l'ingrédient ${String(rang)}`));
  await utilisateur.type(within(ingredient(rang)).getByLabelText("Rechercher une denrée"), recherche);
}

function dernierBrouillon(memoire: RecetteMemoire): Record<string, unknown> {
  return memoire.brouillons.at(-1) as Record<string, unknown>;
}

describe("PageBrouillonRecette — lecture", () => {
  it("préremplit le formulaire depuis le brouillon lu", async () => {
    // Act
    const { container } = rendreRoute(BROUILLON, { configuration: proposeur() });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: TITRE })).toBeInTheDocument();
    await formulairePret();
    expect(screen.getByLabelText("Portions de base (obligatoire)")).toHaveValue("12");
    expect(within(ingredient(1)).getByText("Biscuits à l'avoine — BISCUIT-AVOINE")).toBeInTheDocument();
    expect(within(ingredient(1)).getByLabelText("Quantité")).toHaveValue("24");
    expect(within(ingredient(2)).getByLabelText("Unité")).toHaveValue("u-l");
    expect(screen.getByLabelText("Étape 2")).toHaveValue("Ajouter le lait.");
    expect(screen.getByText("Aucun ustensile de service.")).toBeInTheDocument();
    expect(bouton("Monter l'ingrédient 1")).toBeDisabled();
    expect(bouton("Descendre l'ingrédient 2")).toBeDisabled();
    expect(screen.getByRole("link", { name: "Retour à la recette" })).toHaveAttribute("href", POUDING);
    expect(await violations(container)).toEqual([]);
  });

  it("limite l'unité d'un ingrédient repris aux unités que sa denrée sait convertir", async () => {
    // Act
    rendreRoute(BROUILLON, { configuration: proposeur() });

    // Assert
    await formulairePret();
    expect(await within(ingredient(2)).findByRole("option", { name: "ml" })).toBeInTheDocument();
    expect(within(within(ingredient(2)).getByLabelText("Unité")).getAllByRole("option").map((option) => option.textContent))
      .toEqual(["Choisir…", "ml", "l"]);
  });

  it("annonce une recette sans brouillon ouvert", async () => {
    // Act
    rendreRoute("/planification/recettes/r-poulet/brouillon", { configuration: proposeur() });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Poulet à la crème" })).toBeInTheDocument();
    expect(screen.getByText("Cette recette n'a aucun brouillon ouvert.")).toBeInTheDocument();
  });

  it("annonce une recette introuvable", async () => {
    // Act
    rendreRoute("/planification/recettes/r-inconnue/brouillon", { configuration: proposeur() });

    // Assert
    expect(await screen.findByText("Cette recette est introuvable.")).toBeInTheDocument();
  });

  it("annonce un brouillon illisible", async () => {
    // Arrange
    const recette = new RecetteEnPanne({ version: new ErreurApi(404, "recette.version.introuvable") });

    // Act
    rendreRoute(BROUILLON, { configuration: proposeur(), recette });

    // Assert
    expect(await screen.findByText("Cette version de la recette est introuvable.")).toBeInTheDocument();
    expect(screen.queryByText("Enregistrer le brouillon", { selector: "button" })).not.toBeInTheDocument();
  });
});

describe("PageBrouillonRecette — enregistrement", () => {
  it("enregistre le brouillon sur la version lue et revient à la fiche du brouillon", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new RecetteMemoire();
    const { routeur } = rendreRoute(BROUILLON, { configuration: proposeur(), recette: memoire });
    await formulairePret();
    const portions = screen.getByLabelText("Portions de base (obligatoire)");
    await utilisateur.clear(portions);
    await utilisateur.type(portions, "24");
    await utilisateur.type(screen.getByLabelText("Consigne de maintien"), "Servir tiède");

    // Act
    await enregistrer(utilisateur);

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Pouding aux biscuits" })).toBeInTheDocument();
    expect(`${routeur.state.location.pathname}${routeur.state.location.search}`).toBe(`${POUDING}?version=2`);
    expect(dernierBrouillon(memoire)).toMatchObject({ portionsBase: 24, consigneMaintien: "Servir tiède", portion: null,
      ingredients: [{ denreeId: "d-biscuit", quantite: 24, uniteId: "u-un" }, { denreeId: "d-lait", quantite: 1, uniteId: "u-l" }],
      etapes: ["Émietter les biscuits.", "Ajouter le lait."], ustensiles: [] });
  });

  it("résume les erreurs de saisie en tête et les affiche près de leur champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(BROUILLON, { configuration: proposeur() });
    await formulairePret();
    await utilisateur.clear(screen.getByLabelText("Portions de base (obligatoire)"));
    await utilisateur.click(bouton("Ajouter une étape"));

    // Act
    await enregistrer(utilisateur);

    // Assert
    const resume = await screen.findByRole("alert");
    expect(resume).toHaveTextContent("Le brouillon n'est pas enregistré. Corrigez :");
    expect(within(resume).getByText("Portions de base (obligatoire) : Saisissez un nombre entier de portions de 1 à 10 000.")).toBeInTheDocument();
    expect(within(resume).getByText("Étapes : Rédigez chaque étape en 1 à 1 000 caractères, sans caractère de contrôle.")).toBeInTheDocument();
    expect(screen.getByLabelText("Portions de base (obligatoire)")).toHaveAttribute("aria-invalid", "true");
    expect(screen.getByText("Rédigez chaque étape en 1 à 1 000 caractères, sans caractère de contrôle.")).toHaveClass("erreur-champ");
    expect(await violations(container)).toEqual([]);
  });

  it("refuse un nombre illisible sans rien envoyer, en nommant son groupe", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new RecetteMemoire();
    rendreRoute(BROUILLON, { configuration: proposeur(), recette: memoire });
    await formulairePret();
    const quantite = within(ingredient(1)).getByLabelText("Quantité");
    await utilisateur.clear(quantite);
    await utilisateur.type(quantite, "2 douzaines");

    // Act
    await enregistrer(utilisateur);

    // Assert
    expect(await screen.findByText("Ingrédients : Le format de cette valeur est invalide.")).toBeInTheDocument();
    expect(memoire.brouillons).toEqual([]);
  });

  it("nomme par son chemin un champ que le formulaire ne connaît pas", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const recette = new RecetteEnPanne({ brouillon: new ErreurApi(400, "commun.validation.invalide",
      [{ champ: "rendement", code: "recette.code.inconnu" }]) });
    rendreRoute(BROUILLON, { configuration: proposeur(), recette });
    await formulairePret();

    // Act
    await enregistrer(utilisateur);

    // Assert
    expect(await screen.findByText("rendement : Certaines valeurs sont invalides.")).toBeInTheDocument();
  });

  it("affiche l'erreur de la consigne de maintien sous son champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const recette = new RecetteEnPanne({ brouillon: new ErreurApi(400, "commun.validation.invalide",
      [{ champ: "consigneMaintien", code: "recette.consigne.invalide" }]) });
    rendreRoute(BROUILLON, { configuration: proposeur(), recette });
    await formulairePret();

    // Act
    await enregistrer(utilisateur);

    // Assert
    expect(await screen.findByLabelText("Consigne de maintien")).toHaveAttribute("aria-invalid", "true");
    expect(screen.getByLabelText("Consigne de maintien")).toHaveAccessibleDescription(
      "Au plus 500 caractères ; elle s'affiche en gras sur la fiche. Saisissez une consigne d'au plus 500 caractères, sans caractère de contrôle.");
  });

  it("annonce un brouillon activé entre-temps", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const recette = new RecetteEnPanne({ brouillon: new ErreurApi(409, "recette.brouillon.absent") });
    rendreRoute(BROUILLON, { configuration: proposeur(), recette });
    await formulairePret();

    // Act
    await enregistrer(utilisateur);

    // Assert
    expect(await screen.findByText("Cette recette n'a pas de brouillon ouvert ; il a peut-être été activé entre-temps.")).toBeInTheDocument();
  });

  it("annonce une édition concurrente et garde la saisie au rechargement", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new RecetteMemoire();
    memoire.conflit = true;
    rendreRoute(BROUILLON, { configuration: proposeur(), recette: memoire });
    await formulairePret();
    const portions = screen.getByLabelText("Portions de base (obligatoire)");
    await utilisateur.clear(portions);
    await utilisateur.type(portions, "30");
    await enregistrer(utilisateur);
    await screen.findByText("Modifié entre-temps par une autre personne");

    // Act
    await utilisateur.click(bouton("Recharger la version courante"));

    // Assert
    expect(screen.queryByText("Modifié entre-temps par une autre personne")).not.toBeInTheDocument();
    expect(screen.getByLabelText("Portions de base (obligatoire)")).toHaveValue("30");
  });
});

describe("PageBrouillonRecette — ingrédients", () => {
  it("propose les denrées trouvées dès deux caractères", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(BROUILLON, { configuration: proposeur() });
    await formulairePret();
    await utilisateur.click(bouton("Ajouter un ingrédient"));

    // Act
    await chercherDenree(utilisateur, 3, "fari");

    // Assert
    expect(await screen.findByText("1 denrée trouvée")).toBeInTheDocument();
    expect(bouton("Choisir la denrée de l'ingrédient 3")).toHaveAttribute("aria-expanded", "true");
    expect(await violations(container)).toEqual([]);
  });

  it("choisit la denrée d'un nouvel ingrédient par recherche et limite ses unités", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(BROUILLON, { configuration: proposeur() });
    await formulairePret();
    await utilisateur.click(bouton("Ajouter un ingrédient"));
    await chercherDenree(utilisateur, 3, "fari");
    const farine = await trouverBouton("Farine tout usage — FARINE-TU");

    // Act
    await utilisateur.click(farine);

    // Assert
    expect(within(ingredient(3)).getByText("Farine tout usage — FARINE-TU")).toBeInTheDocument();
    expect(bouton("Choisir la denrée de l'ingrédient 3")).toHaveFocus();
    expect(bouton("Choisir la denrée de l'ingrédient 3")).toHaveAttribute("aria-expanded", "false");
    expect(within(ingredient(3)).getByLabelText("Unité")).toHaveValue("u-kg");
    expect(within(within(ingredient(3)).getByLabelText("Unité")).getAllByRole("option")).toHaveLength(2);
  });

  it("enregistre la quantité, l'unité et la précision saisies", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new RecetteMemoire();
    rendreRoute(BROUILLON, { configuration: proposeur(), recette: memoire });
    await formulairePret();
    await utilisateur.click(bouton("Ajouter un ingrédient"));
    await chercherDenree(utilisateur, 3, "lait");
    await utilisateur.click(await trouverBouton("Lait 2 % — LAIT-2"));
    await utilisateur.type(within(ingredient(3)).getByLabelText("Quantité"), "250");
    await utilisateur.selectOptions(within(ingredient(3)).getByLabelText("Unité"), "ml");
    await utilisateur.type(within(ingredient(3)).getByLabelText("Précision (facultative)"), "tiède");

    // Act
    await enregistrer(utilisateur);

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Pouding aux biscuits" })).toBeInTheDocument();
    expect(dernierBrouillon(memoire)["ingredients"]).toContainEqual({ denreeId: "d-lait", quantite: 250, uniteId: "u-ml", precision: "tiède",
      substituts: [] });
  });

  it("guide une recherche trop courte", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(BROUILLON, { configuration: proposeur() });
    await formulairePret();

    // Act
    await chercherDenree(utilisateur, 1, "z");

    // Assert
    expect(screen.getByText("Saisissez au moins 2 caractères.")).toBeInTheDocument();
  });

  it("annonce une recherche sans résultat, et Entrée n'envoie pas le formulaire", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new RecetteMemoire();
    rendreRoute(BROUILLON, { configuration: proposeur(), recette: memoire });
    await formulairePret();
    await chercherDenree(utilisateur, 1, "zzz");

    // Act
    await utilisateur.keyboard("{Enter}");

    // Assert
    expect(await screen.findByText("Aucune denrée active ne correspond.")).toBeInTheDocument();
    expect(memoire.brouillons).toEqual([]);
    expect(screen.getByRole("heading", { level: 1, name: TITRE })).toBeInTheDocument();
  });

  it("annonce une recherche de denrées en échec", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const recette = new RecetteEnPanne({ denrees: new ErreurApi(400, "commun.validation.invalide",
      [{ champ: "recherche", code: "recette.recherche.invalide" }]) });
    rendreRoute(BROUILLON, { configuration: proposeur(), recette });
    await formulairePret();

    // Act
    await chercherDenree(utilisateur, 1, "lait");

    // Assert
    expect(await within(ingredient(1)).findByRole("alert")).toBeInTheDocument();
  });

  it("descend, monte et retire des ingrédients", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new RecetteMemoire();
    rendreRoute(BROUILLON, { configuration: proposeur(), recette: memoire });
    await formulairePret();
    await utilisateur.click(bouton("Descendre l'ingrédient 1"));
    await utilisateur.click(bouton("Monter l'ingrédient 2"));
    await utilisateur.click(bouton("Descendre l'ingrédient 1"));
    await utilisateur.click(bouton("Retirer l'ingrédient 2"));

    // Act
    await enregistrer(utilisateur);

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Pouding aux biscuits" })).toBeInTheDocument();
    expect(dernierBrouillon(memoire)["ingredients"]).toEqual([{ denreeId: "d-lait", quantite: 1, uniteId: "u-l", precision: null,
      substituts: [] }]);
  });

  it("annonce une liste d'ingrédients vide", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(BROUILLON, { configuration: proposeur() });
    await formulairePret();
    await utilisateur.click(bouton("Retirer l'ingrédient 2"));

    // Act
    await utilisateur.click(bouton("Retirer l'ingrédient 1"));

    // Assert
    expect(screen.getByText("Aucun ingrédient : ajoutez-en au moins un avant d'activer.")).toBeInTheDocument();
  });
});

describe("PageBrouillonRecette — étapes et ustensiles", () => {
  it("réordonne, modifie, retire et ajoute des étapes", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new RecetteMemoire();
    rendreRoute(BROUILLON, { configuration: proposeur(), recette: memoire });
    await formulairePret();
    await utilisateur.click(bouton("Monter l'étape 2"));
    await utilisateur.click(bouton("Descendre l'étape 1"));
    await utilisateur.click(bouton("Monter l'étape 2"));
    await utilisateur.click(bouton("Retirer l'étape 2"));
    await utilisateur.click(bouton("Ajouter une étape"));
    await utilisateur.type(screen.getByLabelText("Étape 2"), "Cuire 30 min.");

    // Act
    await enregistrer(utilisateur);

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Pouding aux biscuits" })).toBeInTheDocument();
    expect(dernierBrouillon(memoire)["etapes"]).toEqual(["Ajouter le lait.", "Cuire 30 min."]);
  });

  it("annonce une liste d'étapes vide", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(BROUILLON, { configuration: proposeur() });
    await formulairePret();
    await utilisateur.click(bouton("Retirer l'étape 2"));

    // Act
    await utilisateur.click(bouton("Retirer l'étape 1"));

    // Assert
    expect(screen.getByText("Aucune étape : ajoutez-en au moins une avant d'activer.")).toBeInTheDocument();
  });

  it("ajoute une ligne d'ustensile", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(BROUILLON, { configuration: proposeur() });
    await formulairePret();

    // Act
    await utilisateur.click(bouton("Ajouter un ustensile"));

    // Assert
    expect(within(groupe("Ustensile 1")).getByLabelText("Nombre par portion")).toHaveValue("1");
    expect(await violations(container)).toEqual([]);
  });

  it("ajoute, saisit et retire des ustensiles de service", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new RecetteMemoire();
    rendreRoute(BROUILLON, { configuration: proposeur(), recette: memoire });
    await formulairePret();
    await utilisateur.click(bouton("Ajouter un ustensile"));
    await utilisateur.click(bouton("Ajouter un ustensile"));
    const premier = groupe("Ustensile 1");
    await utilisateur.selectOptions(within(premier).getByLabelText("Ustensile"), "Louche n° 6");
    await utilisateur.clear(within(premier).getByLabelText("Nombre par portion"));
    await utilisateur.type(within(premier).getByLabelText("Nombre par portion"), "2");
    await utilisateur.click(bouton("Retirer l'ustensile 2"));

    // Act
    await enregistrer(utilisateur);

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Pouding aux biscuits" })).toBeInTheDocument();
    expect(dernierBrouillon(memoire)["ustensiles"]).toEqual([{ ustensileId: "us-louche", nombre: 2 }]);
  });
});

describe("PageBrouillonRecette — substituts (EF-02)", () => {
  const SAUTE_BROUILLON: RecetteStockee = { ...SAUTE, version: 0,
    versions: SAUTE.versions.map((version) => ({ ...version, etat: "BROUILLON" as const, activeeLe: null })) };
  const BROUILLON_SAUTE = "/planification/recettes/r-saute/brouillon";

  function substituts(rang: number): HTMLElement {
    return groupe(`Substituts de l'ingrédient ${String(rang)}`);
  }

  function substitut(rang: number, numero: number): HTMLElement {
    return within(substituts(rang)).getByLabelText(`Substitut ${String(numero)}`);
  }

  it("préremplit les substituts d'un gabarit, la denrée fixe sans substitut", async () => {
    // Arrange
    const { container } = rendreRoute(BROUILLON_SAUTE, { configuration: proposeur(),
      recette: new RecetteMemoire({ recettes: [SAUTE_BROUILLON] }) });

    // Act
    await formulairePret();

    // Assert
    expect(within(substitut(1, 1)).getByText("Tofu ferme — TOFU-FERME")).toBeInTheDocument();
    expect(within(substitut(1, 1)).getByLabelText("Quantité")).toHaveValue("1,2");
    expect(within(substitut(1, 2)).getByText("Dinde hachée — DINDE-HACHEE")).toBeInTheDocument();
    expect(within(substituts(2)).getByText("Aucun substitut : la denrée est fixe.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("dit retirée une denrée de substitut qui a quitté le catalogue", async () => {
    // Arrange
    const [version] = SAUTE_BROUILLON.versions;
    const retire: RecetteStockee = { ...SAUTE_BROUILLON, versions: version === undefined ? [] : [{ ...version, ingredients: version.ingredients
      .map((ligne, rang) => (rang === 0 ? { ...ligne, substituts: [{ denreeId: "d-x", quantite: 1, uniteId: "u-kg" }] } : ligne)) }] };
    rendreRoute(BROUILLON_SAUTE, { configuration: proposeur(), recette: new RecetteMemoire({ recettes: [retire] }) });

    // Act
    await formulairePret();

    // Assert
    expect(within(substitut(1, 1)).getByText("Denrée retirée du catalogue")).toBeInTheDocument();
  });

  it("renvoie les substituts repris avec leur quantité et leur unité", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new RecetteMemoire({ recettes: [SAUTE_BROUILLON] });
    rendreRoute(BROUILLON_SAUTE, { configuration: proposeur(), recette: memoire });
    await formulairePret();

    // Act
    await enregistrer(utilisateur);

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Sauté de protéines" })).toBeInTheDocument();
    expect(dernierBrouillon(memoire)["ingredients"]).toEqual([{ denreeId: "d-poulet", quantite: 1.5, uniteId: "u-kg", precision: "en lanières",
      substituts: [{ denreeId: "d-tofu", quantite: 1.2, uniteId: "u-kg" }, { denreeId: "d-dinde", quantite: 1.5, uniteId: "u-kg" }] },
    { denreeId: "d-lait", quantite: 300, uniteId: "u-ml", precision: null, substituts: [] }]);
  });

  it("retire un substitut", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new RecetteMemoire({ recettes: [SAUTE_BROUILLON] });
    rendreRoute(BROUILLON_SAUTE, { configuration: proposeur(), recette: memoire });
    await formulairePret();
    await utilisateur.click(bouton("Retirer le substitut 1 de l'ingrédient 1"));

    // Act
    await enregistrer(utilisateur);

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Sauté de protéines" })).toBeInTheDocument();
    expect(dernierBrouillon(memoire)["ingredients"]).toMatchObject([{ substituts: [{ denreeId: "d-dinde" }] }, { substituts: [] }]);
  });

  it("ajoute un substitut choisi par recherche, avec sa quantité et une unité que la denrée sait convertir", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = new RecetteMemoire();
    rendreRoute(BROUILLON, { configuration: proposeur(), recette: memoire });
    await formulairePret();
    await utilisateur.click(bouton("Ajouter un substitut à l'ingrédient 1"));
    await utilisateur.click(bouton("Choisir la denrée du substitut 1 de l'ingrédient 1"));
    await utilisateur.type(within(substitut(1, 1)).getByLabelText("Rechercher une denrée"), "lait");
    await utilisateur.click(await trouverBouton("Lait 2 % — LAIT-2"));
    await utilisateur.type(within(substitut(1, 1)).getByLabelText("Quantité"), "250");
    await utilisateur.selectOptions(within(substitut(1, 1)).getByLabelText("Unité"), "ml");

    // Act
    await enregistrer(utilisateur);

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Pouding aux biscuits" })).toBeInTheDocument();
    expect(dernierBrouillon(memoire)["ingredients"]).toMatchObject([{ denreeId: "d-biscuit",
      substituts: [{ denreeId: "d-lait", quantite: 250, uniteId: "u-ml" }] }, { substituts: [] }]);
  });

  it("ne propose plus d'ajouter un onzième substitut", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(BROUILLON_SAUTE, { configuration: proposeur(), recette: new RecetteMemoire({ recettes: [SAUTE_BROUILLON] }) });
    await formulairePret();
    const ajouter = bouton("Ajouter un substitut à l'ingrédient 1");

    // Act
    await Array.from({ length: 8 }).reduce<Promise<void>>((suite) => suite.then(() => utilisateur.click(ajouter)), Promise.resolve());

    // Assert
    expect(within(substituts(1)).getAllByText(/^Retirer$/)).toHaveLength(10);
    expect(screen.queryByLabelText("Ajouter un substitut à l'ingrédient 1", { selector: "button" })).not.toBeInTheDocument();
  });

  it("affiche dans la section le refus d'un substitut d'une autre catégorie", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const refus = new ErreurApi(400, "commun.validation.invalide", [{ champ: "ingredients", code: "recette.substitut.categorie-differente" }]);
    rendreRoute(BROUILLON, { configuration: proposeur(), recette: new RecetteEnPanne({ brouillon: refus }) });
    await formulairePret();

    // Act
    await enregistrer(utilisateur);

    // Assert
    expect((await screen.findAllByText(/Choisissez un substitut de la même catégorie que la denrée prévue/)).length).toBeGreaterThan(0);
  });
});
