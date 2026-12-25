import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { VALIDATION_VIERGE, type MetsClasse, type ReferenceMenu, type ReferencesMenu } from "../../domaine/modele/Composition";
import { LIGNEE_PREMIERE, type Cycle, type Site } from "../../domaine/modele/Cycle";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { MenuMemoire, type ContenuMenu } from "../../../test/MenuMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/planification/cycles/c-hiver";
const CAMP: Site = { id: "s-camp", code: "CAMP-NORD", nom: "Camp Nord", estActif: true };
const DINER: ReferenceMenu = { id: "t-diner", code: "DINER", libelles: { "fr-CA": "Dîner", "en-CA": "Lunch" }, estEnVigueur: true };
const SOUPER: ReferenceMenu = { id: "t-souper", code: "SOUPER", libelles: { "fr-CA": "Souper", "en-CA": "Supper" }, estEnVigueur: true };
const REFERENCES: ReferencesMenu = { typesSite: [], typesRepas: [DINER, SOUPER], typesPlat: [], familles: [] };
const METS: readonly MetsClasse[] = [
  { id: "m-pate", nom: "Pâté chinois", typePlatId: null, familles: [], version: 0 },
  { id: "m-soupe", nom: "Soupe aux pois", typePlatId: null, familles: [], version: 0 },
];
/** Brouillon dont le dîner du jour 1 sert le pâté chinois, placé par une recommandation acceptée. */
const HIVER: Cycle = { id: "c-hiver", lignee: LIGNEE_PREMIERE, siteId: "s-camp", nom: "Cycle hiver", dureeJours: 7, debut: "2027-01-04",
  etat: "BROUILLON", exceptions: [], version: 2, validation: VALIDATION_VIERGE, repas: [
    { jour: 1, typeRepasId: "t-diner", variantes: [], recommandes: ["m-pate"], choix: [
      { id: "m-pate", nom: "Pâté chinois", typePlatId: null, estActif: true },
      { id: "m-soupe", nom: "Soupe aux pois", typePlatId: null, estActif: true }] }] };
const SOUMIS: Cycle = { ...HIVER, etat: "EN_VALIDATION",
  validation: { ...VALIDATION_VIERGE, soumisPar: "sujet-alex", soumisParNom: "Alex Morin", soumisLe: "2026-12-04T14:00:00Z" } };
const APPROUVE: Cycle = { ...HIVER, etat: "APPROUVE", validation: { ...SOUMIS.validation, decidePar: "sujet-camille", decideParNom: null,
  decideLe: "2026-12-05T15:00:00Z", reglesFigeesLe: "2026-12-05T15:00:00Z" } };

function avec(...permissions: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, ...permissions];
  return configuration;
}

function menu(cycles: readonly Cycle[], contenu: ContenuMenu = {}): MenuMemoire {
  return new MenuMemoire([...cycles], { sites: [CAMP], references: REFERENCES, mets: METS, ...contenu });
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

/** Doublure dont la création d'une nouvelle version répond qu'elle existe déjà. */
class MenuDejaRevise extends MenuMemoire {
  override creerNouvelleVersion(): Promise<string> {
    return Promise.reject(new ErreurApi(409, "menu.cycle.nouvelle-version-existante"));
  }
}

/** Doublure dont le retour est refusé sur ses commentaires par repas : cellule en double et trop de cellules. */
class MenuRetourRefuse extends MenuMemoire {
  override retournerCycle(): Promise<void> {
    return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [
      { champ: "commentaires[0]", code: "menu.retour.cellule-en-double" }, { champ: "commentaires", code: "menu.retour.cellules-trop-nombreuses" }]));
  }
}

type Utilisateur = ReturnType<typeof userEvent.setup>;

/** Ouvre le retour du cycle soumis et y ajoute une cellule, placée sur le souper du jour 2, sans commentaire. */
async function placerUneCelluleSurLeSouperDuJour2(utilisateur: Utilisateur): Promise<HTMLElement> {
  await utilisateur.click(await screen.findByRole("button", { name: "Retourner avec commentaires" }));
  await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter un commentaire sur un repas" }));
  const cellule = within(modale()).getByRole("group", { name: "Commentaire 1" });
  await utilisateur.selectOptions(within(cellule).getByLabelText("Jour du cycle"), "2");
  await utilisateur.selectOptions(within(cellule).getByLabelText("Repas"), "t-souper");
  return cellule;
}

/** Ouvre le retour du cycle soumis et commente le souper du jour 2. */
async function commenterLeSouperDuJour2(utilisateur: Utilisateur, commentaire: string): Promise<void> {
  const cellule = await placerUneCelluleSurLeSouperDuJour2(utilisateur);
  await utilisateur.type(within(cellule).getByLabelText("Commentaire"), commentaire);
}

describe("PageCycle — versions, retours par cellule et règles figées (VF-90)", () => {
  it("crée la nouvelle version d'un cycle approuvé et passe à elle, liée à la précédente", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { menu: menu([APPROUVE]), configuration: avec("menu.ecrire") });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Créer une nouvelle version" }));

    // Assert
    expect(await screen.findByText("Version 2 du cycle")).toBeInTheDocument();
    expect(screen.getByText("Brouillon")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Voir la version précédente" })).toHaveAttribute("href", CHEMIN);
    expect(screen.getByText(/^Créée par moi, le /)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("mène d'un cycle approuvé déjà révisé à sa nouvelle version, sans en proposer une autre", async () => {
    // Act
    rendreRoute(CHEMIN, { menu: menu([{ ...APPROUVE, lignee: { ...LIGNEE_PREMIERE, suivanteId: "c-printemps" } }]), configuration: avec("menu.ecrire") });

    // Assert
    expect(await screen.findByRole("link", { name: "Voir la nouvelle version" })).toHaveAttribute("href", "/planification/cycles/c-printemps");
    expect(screen.queryByRole("button", { name: "Créer une nouvelle version" })).not.toBeInTheDocument();
  });

  it("ne propose pas de nouvelle version à qui ne compose pas les menus", async () => {
    // Act
    rendreRoute(CHEMIN, { menu: menu([APPROUVE]), configuration: avec() });

    // Assert
    expect(await screen.findByText("Approuvé")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Créer une nouvelle version" })).not.toBeInTheDocument();
  });

  it("annonce qu'une nouvelle version existe déjà", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: new MenuDejaRevise([APPROUVE], { sites: [CAMP], references: REFERENCES }), configuration: avec("menu.ecrire") });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Créer une nouvelle version" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Ce cycle a déjà une nouvelle version.");
  });

  it("dit d'un cycle remplacé qu'il l'est", async () => {
    // Act
    rendreRoute(CHEMIN, { menu: menu([{ ...APPROUVE, etat: "REMPLACE" }]), configuration: avec("menu.ecrire") });

    // Assert
    expect(await screen.findByText("Remplacé")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Créer une nouvelle version" })).not.toBeInTheDocument();
  });

  it("nomme les personnes par leur nom affiché, à défaut par leur sujet, et dit que les règles sont figées", async () => {
    // Act
    rendreRoute(CHEMIN, { menu: menu([APPROUVE]), configuration: avec() });

    // Assert
    expect(await screen.findByText("Soumis par Alex Morin.")).toBeInTheDocument();
    expect(screen.getByText("Décidé par sujet-camille.")).toBeInTheDocument();
    expect(screen.getByText(/^Contrôlé selon les règles figées à son approbation, le /)).toBeInTheDocument();
    expect(await screen.findByRole("region", { name: "Contrôles du cycle" }))
      .toHaveTextContent(/Règles appliquées : celles figées à l'approbation du cycle, le \d+ décembre 2026\./);
  });

  it("dit d'un cycle non approuvé que ses contrôles lisent les règles actives", async () => {
    // Act
    rendreRoute(CHEMIN, { menu: menu([HIVER]), configuration: avec("menu.ecrire") });

    // Assert
    expect(await screen.findByRole("region", { name: "Contrôles du cycle" }))
      .toHaveTextContent("Règles appliquées : les règles actives qui visent le site du cycle.");
  });

  it("retourne le cycle avec un commentaire sur un repas, que la grille affiche dans sa cellule", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu([SOUMIS]), configuration: avec("menu.valider") });
    await commenterLeSouperDuJour2(utilisateur, "Ajouter un légume.");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retourner le cycle" }));

    // Assert
    expect(await screen.findByText("Retourné")).toBeInTheDocument();
    expect(screen.getByText("Le retour commente 1 repas : voyez la grille.")).toBeInTheDocument();
    expect(screen.getByRole("row", { name: /^Souper/ })).toHaveTextContent("Commentaire du retour : Ajouter un légume.");
  });

  it("ajoute une cellule commentée au retour, sans violation d'accessibilité dans la modale", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { menu: menu([SOUMIS]), configuration: avec("menu.valider") });
    await utilisateur.click(await screen.findByRole("button", { name: "Retourner avec commentaires" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter un commentaire sur un repas" }));

    // Assert
    expect(within(modale()).getByRole("group", { name: "Commentaire 1" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("nomme le champ d'un commentaire de repas vide", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { menu: menu([SOUMIS]), configuration: avec("menu.valider") });
    await placerUneCelluleSurLeSouperDuJour2(utilisateur);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retourner le cycle" }));

    // Assert
    const cellule = within(modale()).getByRole("group", { name: "Commentaire 1" });
    await waitFor(() => expect(within(cellule).getByLabelText("Commentaire")).toHaveAttribute("aria-invalid", "true"));
    expect(within(modale()).queryByRole("alert")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("retire un commentaire de repas avant l'envoi", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu([SOUMIS]), configuration: avec("menu.valider") });
    await commenterLeSouperDuJour2(utilisateur, "À retirer");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retirer le commentaire 1" }));

    // Assert
    expect(within(modale()).queryByRole("group", { name: "Commentaire 1" })).not.toBeInTheDocument();
  });

  it("marque dans la grille le mets placé par une recommandation", async () => {
    // Act
    rendreRoute(CHEMIN, { menu: menu([HIVER]), configuration: avec("menu.ecrire") });

    // Assert
    expect(await screen.findByRole("row", { name: /^Dîner/ })).toHaveTextContent("Pâté chinoisRecommandé");
  });

  it("dit que le motif devient exigé quand le mets recommandé est retiré", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu([HIVER]), configuration: avec("menu.ecrire") });
    await utilisateur.click(await screen.findByRole("button", { name: "Composer : Dîner, jour 1" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retirer Pâté chinois" }));

    // Assert
    expect(within(modale()).getByText(/^Exigé : ce repas écarte un mets recommandé/)).toBeInTheDocument();
  });

  it("refuse d'écarter le mets recommandé sans motif, en nommant le champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { menu: menu([HIVER]), configuration: avec("menu.ecrire") });
    await utilisateur.click(await screen.findByRole("button", { name: "Composer : Dîner, jour 1" }));
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retirer Pâté chinois" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le repas" }));

    // Assert
    expect(await within(modale()).findByText("Le motif est exigé quand un mets recommandé est écarté.")).toBeInTheDocument();
    expect(within(modale()).getByLabelText("Motif de la modification")).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
  });

  it("dit dans l'historique quels mets recommandés ont été écartés, et par qui", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const contenu: ContenuMenu = { modifications: [{ jour: 1, typeRepasId: "t-diner", avant: ["m-pate", "m-soupe"], apres: ["m-soupe"],
      variantesAvant: [], variantesApres: [], recommandesEcartes: ["m-pate"], motif: "Rupture de bœuf", auteur: "sujet-alex",
      auteurNom: "Alex Morin", le: "2026-12-04T14:00:00Z" }] };
    rendreRoute(CHEMIN, { menu: menu([HIVER], contenu), configuration: avec() });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Historique des modifications" }));

    // Assert
    expect(await within(modale()).findByText("Mets recommandés écartés : Pâté chinois")).toBeInTheDocument();
    expect(within(modale()).getByText(/^Par Alex Morin, le /)).toBeInTheDocument();
  });

  it("écrit sous la cellule et sous la section les refus des commentaires par repas, sans alerte", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: new MenuRetourRefuse([SOUMIS], { sites: [CAMP], references: REFERENCES }), configuration: avec("menu.valider") });
    await commenterLeSouperDuJour2(utilisateur, "Doublon");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retourner le cycle" }));

    // Assert
    expect(await within(modale()).findByText("Ce repas est déjà commenté.")).toBeInTheDocument();
    expect(within(modale()).getByText("Au plus 100 repas commentés par retour.")).toBeInTheDocument();
    expect(within(modale()).queryByRole("alert")).not.toBeInTheDocument();
  });

  it("modifie une cellule sans toucher aux autres", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu([SOUMIS]), configuration: avec("menu.valider") });
    await commenterLeSouperDuJour2(utilisateur, "Premier");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter un commentaire sur un repas" }));
    const seconde = within(modale()).getByRole("group", { name: "Commentaire 2" });

    // Act
    await utilisateur.type(within(seconde).getByLabelText("Commentaire"), "Second");

    // Assert
    expect(within(within(modale()).getByRole("group", { name: "Commentaire 1" })).getByLabelText("Commentaire")).toHaveValue("Premier");
  });

  it("n'offre aucun commentaire par repas sans type de repas en vigueur", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const sansType: ReferencesMenu = { ...REFERENCES, typesRepas: [{ ...DINER, estEnVigueur: false }] };
    rendreRoute(CHEMIN, { menu: menu([SOUMIS], { references: sansType }), configuration: avec("menu.valider") });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Retourner avec commentaires" }));

    // Assert
    expect(within(modale()).queryByRole("button", { name: "Ajouter un commentaire sur un repas" })).not.toBeInTheDocument();
  });
});
