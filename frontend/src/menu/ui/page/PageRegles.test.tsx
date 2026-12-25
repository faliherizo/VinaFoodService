import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import type { MetsClasse, ReferenceMenu, ReferencesMenu, Regle, Strategie } from "../../domaine/modele/Composition";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { MenuMemoire, type ContenuMenu } from "../../../test/MenuMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/planification/regles";
const CONFLIT = new ErreurApi(409, "commun.conflit.modification-concurrente", [], { auteur: "Camille Roy", modifieLe: "2026-12-04T15:30:00Z" });

function reference(id: string, libelle: string, estEnVigueur = true): ReferenceMenu {
  return { id, code: id.toUpperCase(), libelles: { "fr-CA": libelle, "en-CA": libelle }, estEnVigueur };
}

const FAMILLES = [reference("f-volaille", "Volaille"), reference("f-boeuf", "Bœuf"), reference("f-porc", "Porc"), reference("f-pates", "Pâtes"),
  reference("f-poisson", "Poisson"), reference("f-legumes", "Légumes"), reference("f-ancienne", "Ancienne", false)];
const REFERENCES: ReferencesMenu = { typesSite: [reference("ts-camp", "Camp éloigné"), reference("ts-ancien", "Ancien type", false)], typesRepas: [reference("t-diner", "Dîner")], familles: FAMILLES,
  typesPlat: [reference("tp-plat", "Plat principal"), reference("tp-soupe", "Soupe")] };
const STRATEGIES: readonly Strategie[] = [
  { code: "non-redondance", parametres: ["FAMILLES", "TYPES_REPAS"], parametresExiges: ["FAMILLES"], seuilMinimum: null, seuilMaximum: null },
  { code: "harmonie", parametres: ["ACCORDS", "TYPES_REPAS"], parametresExiges: ["ACCORDS"], seuilMinimum: null, seuilMaximum: null },
  { code: "repetition", parametres: ["SEUIL", "TYPES_PLAT"], parametresExiges: ["SEUIL"], seuilMinimum: 1, seuilMaximum: 30 },
  { code: "couverture-types", parametres: ["TYPES_PLAT", "TYPES_REPAS"], parametresExiges: ["TYPES_PLAT"], seuilMinimum: null, seuilMaximum: null },
];
const REGLE: Regle = { id: "r1", typeSiteId: null, strategie: "non-redondance", severite: "AVERTISSEMENT", estActive: true, version: 0,
  parametres: { familles: ["f-volaille"], accords: [], seuil: null, typesRepas: [], typesPlat: [] } };
const COUVERTURE: Regle = { id: "r2", typeSiteId: "ts-camp", strategie: "couverture-types", severite: "BLOQUANTE", estActive: false, version: 3,
  parametres: { familles: [], accords: [{ premiere: "f-porc", seconde: "f-pates" }], seuil: null, typesRepas: ["t-diner"], typesPlat: ["tp-soupe"] } };
const PATE: MetsClasse = { id: "m-pate", nom: "Pâté chinois", typePlatId: "tp-plat", familles: ["f-boeuf"], version: 1 };
const SOUPE: MetsClasse = { id: "m-soupe", nom: "Soupe aux pois", typePlatId: "tp-soupe", familles: [], version: 0 };
const TARTE: MetsClasse = { id: "m-tarte", nom: "Tarte au sucre", typePlatId: null, familles: [], version: 0 };

function avec(...permissions: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, ...permissions];
  return configuration;
}

function menu(contenu: ContenuMenu = {}): MenuMemoire {
  return new MenuMemoire([], { references: REFERENCES, strategies: STRATEGIES, regles: [REGLE], mets: [PATE, SOUPE, TARTE], ...contenu });
}

/** Doublure dont les écritures répondent par un conflit de version, ou par un refus de portée. */
class MenuEnConflit extends MenuMemoire {
  override modifierRegle(): Promise<void> {
    return Promise.reject(CONFLIT);
  }

  override classerMets(): Promise<void> {
    return Promise.reject(CONFLIT);
  }

  override creerRegle(): Promise<string> {
    return Promise.reject(new ErreurApi(403, "menu.configuration.hors-portee"));
  }
}

/** Doublure dont le mets à classer a perdu sa version active entre la lecture et l'enregistrement. */
class MenuSansMets extends MenuMemoire {
  override classerMets(): Promise<void> {
    return Promise.reject(new ErreurApi(404, "menu.mets.introuvable"));
  }
}

/** Doublure dont les lectures échouent. */
class MenuEnPanne extends MenuMemoire {
  override listerStrategies(): Promise<readonly Strategie[]> {
    return Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
  }

  override listerRegles(): Promise<readonly Regle[]> {
    return Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
  }

  override listerMets(): Promise<never> {
    return Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
  }

  override lireReferences(): Promise<ReferencesMenu> {
    return Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
  }
}

/** Doublure qui refuse la portée choisie : type de site retiré entre la lecture et l'enregistrement (VF-90). */
class MenuPorteeRefusee extends MenuMemoire {
  override creerRegle(): Promise<string> {
    return Promise.reject(new ErreurApi(400, "commun.validation.requete-invalide", [{ champ: "typeSiteId", code: "menu.regle.reference-inconnue" }]));
  }
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

type Utilisateur = ReturnType<typeof userEvent.setup>;

/** Ouvre l'ajout d'une règle et choisit sa stratégie. */
async function ajouterRegle(utilisateur: Utilisateur, strategie: string): Promise<void> {
  await utilisateur.click(await screen.findByRole("button", { name: "Ajouter une règle" }));
  await utilisateur.selectOptions(within(modale()).getByLabelText("Stratégie"), strategie);
}

/** Ajoute deux accords proscrits à l'harmonie : Porc avec Pâtes, puis Volaille avec Bœuf. */
async function ajouterDeuxAccords(utilisateur: Utilisateur): Promise<void> {
  await utilisateur.selectOptions(within(modale()).getByLabelText("Première famille"), "Porc");
  await utilisateur.selectOptions(within(modale()).getByLabelText("Seconde famille"), "Pâtes");
  await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter l'accord" }));
  await utilisateur.selectOptions(within(modale()).getByLabelText("Première famille"), "Volaille");
  await utilisateur.selectOptions(within(modale()).getByLabelText("Seconde famille"), "Bœuf");
  await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter l'accord" }));
}

function regles(): HTMLElement {
  const [premier] = screen.getAllByRole("table");
  return premier ?? document.body;
}

describe("PageRegles", () => {
  it("liste les règles en phrases et les familles des mets, avec le renvoi vers les intervalles de coût", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { menu: menu({ regles: [REGLE, COUVERTURE] }), configuration: avec("menu.configurer", "cout.lire") });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Règles de composition" })).toBeInTheDocument();
    expect(await screen.findByRole("row", { name: /^Non-redondance/ })).toHaveTextContent("Familles : VolailleTous les repasTous les sitesAvertissementOui");
    expect(screen.getByRole("row", { name: /^Couverture des types/ }))
      .toHaveTextContent("Porc avec PâtesRepas : DînerTypes de plat exigés : SoupeCamp éloignéBloquanteNon");
    expect(screen.getByRole("button", { name: "Modifier la règle 2 : Couverture des types" })).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Intervalles de coût des types de plat (coût de revient)" })).toHaveAttribute("href", "/planification/couts");
    const familles = screen.getByRole("region", { name: "Familles des mets" });
    expect(await within(familles).findByRole("row", { name: /^Pâté chinois/ })).toHaveTextContent("Pâté chinoisPlat principalBœuf");
    expect(within(familles).getByRole("row", { name: /^Tarte au sucre/ })).toHaveTextContent("Sans type de platAucune famille");
    expect(await violations(container)).toEqual([]);
  });

  it("présente règles et familles en lecture sans la permission de configurer", async () => {
    // Act
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec() });

    // Assert
    expect(await screen.findByRole("row", { name: /^Non-redondance/ })).toBeInTheDocument();
    expect(await screen.findByRole("row", { name: /^Pâté chinois/ })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Ajouter une règle" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /^Modifier la règle/ })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /^Familles de/ })).not.toBeInTheDocument();
    expect(screen.queryByRole("link", { name: /Intervalles de coût/ })).not.toBeInTheDocument();
  });

  it("dit qu'aucune règle n'est définie ni aucun mets actif", async () => {
    // Act
    rendreRoute(CHEMIN, { menu: menu({ regles: [], mets: [] }), configuration: avec() });

    // Assert
    expect(await screen.findByText("Aucune règle de composition n'est définie.")).toBeInTheDocument();
    expect(await screen.findByText("Aucun mets actif pour ce type de plat.")).toBeInTheDocument();
  });

  it("explique la stratégie choisie", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.configurer") });
    await utilisateur.click(await screen.findByRole("button", { name: "Ajouter une règle" }));

    // Act
    await utilisateur.selectOptions(within(modale()).getByLabelText("Stratégie"), "Répétition");

    // Assert
    expect(within(modale()).getByText(/Un même mets ne revient pas avant l'écart minimal/)).toBeInTheDocument();
  });

  it("nomme le paramètre requis par la stratégie, sans violation d'accessibilité", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.configurer") });
    await ajouterRegle(utilisateur, "Répétition");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer la règle" }));

    // Assert
    expect(await within(modale()).findByText("Ce paramètre est requis par la stratégie : renseignez-le.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("refuse un seuil hors des bornes de la stratégie", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.configurer") });
    await ajouterRegle(utilisateur, "Répétition");
    await utilisateur.type(within(modale()).getByLabelText("Écart minimal en jours (requis)"), "45");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer la règle" }));

    // Assert
    expect(await within(modale()).findByText("Saisissez un seuil entier compris dans les bornes indiquées.")).toBeInTheDocument();
  });

  it("ajoute la règle de répétition, bloquante, et ferme la modale", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.configurer") });
    await ajouterRegle(utilisateur, "Répétition");
    await utilisateur.type(within(modale()).getByLabelText("Écart minimal en jours (requis)"), "3");
    await utilisateur.click(within(modale()).getByLabelText("Bloquante"));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer la règle" }));

    // Assert
    expect(await screen.findByRole("row", { name: /^Répétition/ })).toHaveTextContent("Écart minimal de 3 joursTous les repasTous les sitesBloquanteOui");
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("dit qu'aucun accord n'est proscrit et désactive l'ajout tant qu'aucune paire n'est choisie", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.configurer") });
    await utilisateur.click(await screen.findByRole("button", { name: "Ajouter une règle" }));

    // Act
    await utilisateur.selectOptions(within(modale()).getByLabelText("Stratégie"), "Harmonie");

    // Assert
    expect(within(modale()).getByText("Aucun accord proscrit.")).toBeInTheDocument();
    expect(within(modale()).getByRole("button", { name: "Ajouter l'accord" })).toBeDisabled();
  });

  it("retire un accord proscrit, sans violation d'accessibilité dans la modale", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.configurer") });
    await ajouterRegle(utilisateur, "Harmonie");
    await ajouterDeuxAccords(utilisateur);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retirer l'accord Volaille avec Bœuf" }));

    // Assert
    expect(within(modale()).queryByRole("button", { name: "Retirer l'accord Volaille avec Bœuf" })).not.toBeInTheDocument();
    expect(within(modale()).getByRole("button", { name: "Retirer l'accord Porc avec Pâtes" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("enregistre l'harmonie avec ses accords proscrits et ses repas", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.configurer") });
    await ajouterRegle(utilisateur, "Harmonie");
    await ajouterDeuxAccords(utilisateur);
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retirer l'accord Volaille avec Bœuf" }));
    await utilisateur.click(within(modale()).getByRole("checkbox", { name: "Dîner" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer la règle" }));

    // Assert
    expect(await screen.findByRole("row", { name: /^Harmonie/ })).toHaveTextContent("Porc avec PâtesRepas : DînerTous les sitesAvertissementOui");
  });

  it("nomme sous la légende un accord exigé et manquant", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.configurer") });
    await utilisateur.click(await screen.findByRole("button", { name: "Ajouter une règle" }));
    await utilisateur.selectOptions(within(modale()).getByLabelText("Stratégie"), "Harmonie");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer la règle" }));

    // Assert
    const accords = await within(modale()).findByRole("group", { name: "Accords proscrits (requis)" });
    expect(accords).toHaveAccessibleDescription("Ce paramètre est requis par la stratégie : renseignez-le.");
  });

  it("ouvre une règle existante avec sa stratégie figée, ses familles cochées et sans famille retirée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.configurer") });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier la règle 1 : Non-redondance" }));

    // Assert
    expect(within(modale()).getByLabelText("Stratégie")).toBeDisabled();
    expect(within(modale()).getByRole("checkbox", { name: "Volaille" })).toBeChecked();
    expect(within(modale()).queryByRole("checkbox", { name: "Ancienne" })).not.toBeInTheDocument();
  });

  it("modifie une règle sans changer sa stratégie, et la désactive", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.configurer") });
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier la règle 1 : Non-redondance" }));
    await utilisateur.click(within(modale()).getByRole("checkbox", { name: "Porc" }));
    await utilisateur.click(within(modale()).getByRole("checkbox", { name: "Règle active" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer la règle" }));

    // Assert
    await waitFor(() => expect(within(regles()).getByRole("row", { name: /^Non-redondance/ }))
      .toHaveTextContent("Familles : Volaille et PorcTous les repasTous les sitesAvertissementNon"));
  });

  it("annonce un conflit de version sur la règle, sans violation d'accessibilité", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { menu: new MenuEnConflit([], { references: REFERENCES, strategies: STRATEGIES, regles: [REGLE] }),
      configuration: avec("menu.configurer") });
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier la règle 1 : Non-redondance" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer la règle" }));

    // Assert
    expect(await within(modale()).findByText(/Camille Roy a enregistré une autre version/)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("ferme la modale de la règle en rechargeant la version courante après un conflit", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: new MenuEnConflit([], { references: REFERENCES, strategies: STRATEGIES, regles: [REGLE] }),
      configuration: avec("menu.configurer") });
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier la règle 1 : Non-redondance" }));
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer la règle" }));
    await within(modale()).findByText(/Camille Roy a enregistré une autre version/);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Recharger la version courante" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("annonce hors des champs un refus de portée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: new MenuEnConflit([], { references: REFERENCES, strategies: STRATEGIES }), configuration: avec("menu.configurer") });
    await utilisateur.click(await screen.findByRole("button", { name: "Ajouter une règle" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer la règle" }));

    // Assert
    expect(await within(modale()).findByRole("alert"))
      .toHaveTextContent("Seule une personne qui gère tous les sites configure les règles et les familles des mets.");
  });

  it("désactive l'ajout tant qu'aucune stratégie n'est lue", async () => {
    // Act
    rendreRoute(CHEMIN, { menu: menu({ strategies: [] }), configuration: avec("menu.configurer") });

    // Assert
    expect(await screen.findByRole("button", { name: "Ajouter une règle" })).toBeDisabled();
  });

  it("coche une famille d'un mets, sans violation d'accessibilité dans la modale", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.configurer") });
    await utilisateur.click(await screen.findByRole("button", { name: "Familles de Soupe aux pois" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("checkbox", { name: "Légumes" }));

    // Assert
    expect(within(modale()).getByRole("checkbox", { name: "Légumes" })).toBeChecked();
    expect(await violations(container)).toEqual([]);
  });

  it("classe un mets dans ses familles", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.configurer") });
    await utilisateur.click(await screen.findByRole("button", { name: "Familles de Soupe aux pois" }));
    await utilisateur.click(within(modale()).getByRole("checkbox", { name: "Légumes" }));
    await utilisateur.click(within(modale()).getByRole("checkbox", { name: "Porc" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les familles" }));

    // Assert
    const familles = screen.getByRole("region", { name: "Familles des mets" });
    await waitFor(() => expect(within(familles).getByRole("row", { name: /^Soupe aux pois/ })).toHaveTextContent("Porc et Légumes"));
  });

  it("refuse plus de 5 familles, en le disant sous la légende", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.configurer") });
    await utilisateur.click(await screen.findByRole("button", { name: "Familles de Tarte au sucre" }));
    await utilisateur.click(within(modale()).getByRole("checkbox", { name: "Volaille" }));
    await utilisateur.click(within(modale()).getByRole("checkbox", { name: "Bœuf" }));
    await utilisateur.click(within(modale()).getByRole("checkbox", { name: "Porc" }));
    await utilisateur.click(within(modale()).getByRole("checkbox", { name: "Pâtes" }));
    await utilisateur.click(within(modale()).getByRole("checkbox", { name: "Poisson" }));
    await utilisateur.click(within(modale()).getByRole("checkbox", { name: "Légumes" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les familles" }));

    // Assert
    expect(await within(modale()).findByText("Choisissez au plus 5 familles.")).toBeInTheDocument();
    expect(within(modale()).queryByRole("alert")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("annonce un conflit de version sur le classement d'un mets", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: new MenuEnConflit([], { references: REFERENCES, strategies: STRATEGIES, mets: [PATE] }),
      configuration: avec("menu.configurer") });
    await utilisateur.click(await screen.findByRole("button", { name: "Familles de Pâté chinois" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les familles" }));

    // Assert
    expect(await within(modale()).findByText(/Camille Roy a enregistré une autre version/)).toBeInTheDocument();
  });

  it("ferme la modale des familles en rechargeant la version courante après un conflit", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: new MenuEnConflit([], { references: REFERENCES, strategies: STRATEGIES, mets: [PATE] }),
      configuration: avec("menu.configurer") });
    await utilisateur.click(await screen.findByRole("button", { name: "Familles de Pâté chinois" }));
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les familles" }));
    await within(modale()).findByText(/Camille Roy a enregistré une autre version/);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Recharger la version courante" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("annonce un classement modifié entre-temps par une autre personne", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const doublure = menu();
    rendreRoute(CHEMIN, { menu: doublure, configuration: avec("menu.configurer") });
    await utilisateur.click(await screen.findByRole("button", { name: "Familles de Pâté chinois" }));
    await doublure.classerMets("m-pate", [], 1);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les familles" }));

    // Assert
    expect(await within(modale()).findByText(/Camille Roy a enregistré une autre version/)).toBeInTheDocument();
  });

  it("annonce hors de la légende un mets qui n'a plus de version active", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: new MenuSansMets([], { references: REFERENCES, strategies: STRATEGIES, mets: [PATE] }),
      configuration: avec("menu.configurer") });
    await utilisateur.click(await screen.findByRole("button", { name: "Familles de Pâté chinois" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les familles" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Ce mets est introuvable ou n'a plus de version active.");
  });

  it("filtre les mets par type de plat et les pagine", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const onze = Array.from({ length: 11 }, (_, rang) => ({ ...SOUPE, id: `m-${String(rang)}`, nom: `Soupe ${String(rang)}` }));
    rendreRoute(CHEMIN, { menu: menu({ mets: [PATE, ...onze] }), configuration: avec() });
    const familles = await screen.findByRole("region", { name: "Familles des mets" });
    await within(familles).findByRole("option", { name: "Soupe" });
    await utilisateur.selectOptions(within(familles).getByLabelText("Type de plat"), "Soupe");

    // Act
    await utilisateur.click(await within(familles).findByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await within(familles).findByRole("row", { name: /^Soupe 10/ })).toBeInTheDocument();
    expect(within(familles).queryByRole("row", { name: /^Pâté chinois/ })).not.toBeInTheDocument();
  });

  it("annonce l'échec des lectures", async () => {
    // Act
    rendreRoute(CHEMIN, { menu: new MenuEnPanne(), configuration: avec("menu.configurer") });

    // Assert
    await waitFor(() => expect(screen.getAllByText("Vous n'avez pas la permission pour cette action.")).toHaveLength(4));
    expect(screen.getByRole("button", { name: "Ajouter une règle" })).toBeDisabled();
  });

  it("s'affiche en anglais", async () => {
    // Act
    rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.configurer"), langue: "en-CA" });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Menu composition rules" })).toBeInTheDocument();
    expect(await screen.findByRole("button", { name: "Add a rule" })).toBeInTheDocument();
  });
  it("ajoute une règle réservée aux sites d'un type, sans proposer un type retiré", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { menu: menu(), configuration: avec("menu.configurer") });
    await ajouterRegle(utilisateur, "Répétition");
    await utilisateur.type(within(modale()).getByLabelText("Écart minimal en jours (requis)"), "3");
    expect(within(within(modale()).getByLabelText("Portée de la règle")).queryByRole("option", { name: "Ancien type" })).not.toBeInTheDocument();
    await utilisateur.selectOptions(within(modale()).getByLabelText("Portée de la règle"), "Camp éloigné");
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer la règle" }));

    // Assert
    expect(await screen.findByRole("row", { name: /^Répétition/ })).toHaveTextContent("Écart minimal de 3 joursTous les repasCamp éloigné");
  });

  it("garde proposé le type retiré qui porte encore la règle modifiée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const retire: Regle = { ...REGLE, typeSiteId: "ts-ancien" };
    rendreRoute(CHEMIN, { menu: menu({ regles: [retire] }), configuration: avec("menu.configurer") });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier la règle 1 : Non-redondance" }));

    // Assert
    expect(within(modale()).getByLabelText("Portée de la règle")).toHaveDisplayValue("Ancien type");
  });

  it("nomme le champ de la portée que le serveur refuse", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: new MenuPorteeRefusee([], { references: REFERENCES, strategies: STRATEGIES, regles: [] }),
      configuration: avec("menu.configurer") });
    await ajouterRegle(utilisateur, "Répétition");
    await utilisateur.type(within(modale()).getByLabelText("Écart minimal en jours (requis)"), "3");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer la règle" }));

    // Assert
    expect(await within(modale()).findByText("Choisissez des valeurs en vigueur.")).toBeInTheDocument();
    expect(within(modale()).getByLabelText("Portée de la règle")).toHaveAttribute("aria-invalid", "true");
  });
});
