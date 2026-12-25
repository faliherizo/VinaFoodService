import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { MenuMemoire } from "../../../test/MenuMemoire";
import type { ContenuSimulations } from "../../../test/SimulationsMemoire";
import { rendreRoute } from "../../../test/rendu";
import { VALIDATION_VIERGE, type MetsClasse } from "../../domaine/modele/Composition";
import { LIGNEE_PREMIERE, type Cycle } from "../../domaine/modele/Cycle";
import type { DemandeSimulation, ScenarioResume } from "../../domaine/modele/Simulation";

const CHEMIN = "/planification/recommandations";
const HIVER: Cycle = { id: "c-hiver", lignee: LIGNEE_PREMIERE, siteId: "s-camp", nom: "Cycle hiver", dureeJours: 14, debut: "2026-12-06", etat: "BROUILLON",
  exceptions: [], version: 3, validation: VALIDATION_VIERGE, repas: [{ variantes: [], recommandes: [], jour: 3, typeRepasId: "t-souper",
    choix: [{ id: "m-saute", nom: "Sauté", typePlatId: null, estActif: true }] }] };
const APPROUVE: Cycle = { ...HIVER, id: "c-ete", nom: "Cycle été", etat: "APPROUVE" };
const BOTTIN: readonly MetsClasse[] = Array.from({ length: 12 }, (_, rang) => ({ id: `m-${String(rang + 1)}`,
  nom: `Mets ${String(rang + 1).padStart(2, "0")}`, typePlatId: null, familles: [], version: 1 }));
const REMPLACEMENT = { cle: "v1", nature: "remplacement", mode: "ABSOLU", valeur: "", contingentId: "", remplaceId: "m-saute", proposeId: "m-1",
  denreeId: "", metsId: "" } as const;
const PRESENCES = { ...REMPLACEMENT, nature: "presences", valeur: "-6", remplaceId: "", proposeId: "" } as const;

function enregistre(id: string, nom: string, demande: DemandeSimulation): { resume: ScenarioResume; demande: DemandeSimulation } {
  return { resume: { id, nom, du: "2026-12-07", jours: 7, variations: demande.variations.length, creePar: "Alex Tremblay",
    creeLe: "2026-12-05T15:00:00Z" }, demande };
}

const POULET = enregistre("sc-poulet", "Poulet au jour 3", { cycleId: "c-hiver", date: "", horizonJours: "7", variations: [REMPLACEMENT] });
const BAISSE = enregistre("sc-baisse", "Baisse des présences", { cycleId: "c-hiver", date: "", horizonJours: "7", variations: [PRESENCES] });
const LONG = enregistre("sc-long", "Deux semaines", { cycleId: "c-hiver", date: "", horizonJours: "14", variations: [PRESENCES] });
const ETE = enregistre("sc-ete", "Poulet en été", { cycleId: "c-ete", date: "", horizonJours: "7", variations: [REMPLACEMENT] });

/** Doublure dont chaque application est refusée : un autre utilisateur a modifié le cycle entre-temps. */
class MenuConcurrent extends MenuMemoire {
  override appliquerScenario(): Promise<number> {
    return Promise.reject(new ErreurApi(409, "menu.simulation.sans-changement"));
  }
}

/** Doublure dont la comparaison échoue hors de l'API (réseau coupé). */
class MenuHorsLigne extends MenuMemoire {
  override comparerScenarios(): Promise<never> {
    return Promise.reject(new Error("réseau"));
  }
}

function rendre(simulations: ContenuSimulations = {}, permissions: readonly string[] = ["menu.ecrire", "cout.lire"],
  Doublure: typeof MenuMemoire = MenuMemoire) {
  const memoire = new Doublure([HIVER, APPROUVE], { mets: BOTTIN, simulations });
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, ...permissions];
  return { ...rendreRoute(CHEMIN, { menu: memoire, configuration }), memoire };
}

function carte(): HTMLElement {
  return screen.getByRole("region", { name: "Simulation de scénarios" });
}

async function choisirCycle(utilisateur: ReturnType<typeof userEvent.setup>, cycle = "c-hiver"): Promise<void> {
  await within(await screen.findByRole("region", { name: "Simulation de scénarios" })).findByRole("option", { name: "Cycle hiver (Brouillon)" });
  await utilisateur.selectOptions(within(carte()).getByLabelText("Cycle à simuler"), cycle);
}

async function ajouterPresences(utilisateur: ReturnType<typeof userEvent.setup>, valeur: string): Promise<void> {
  await utilisateur.click(within(carte()).getByRole("button", { name: "Ajouter une variation" }));
  await utilisateur.type(within(carte()).getByLabelText("Présences"), valeur);
}

describe("PageSimulation — simulation de scénarios (VF-20, EF-28 ; ADR 0104, 0151)", () => {
  it("invite à choisir un cycle, sans variation ni simulation, conforme", async () => {
    // Act
    const { container, memoire } = rendre();

    // Assert
    expect(await within(await screen.findByRole("region", { name: "Simulation de scénarios" }))
      .findByText("Choisissez un cycle pour simuler un scénario.")).toBeInTheDocument();
    expect(within(carte()).getByText("Aucune variation : ajoutez-en une pour simuler un changement.")).toBeInTheDocument();
    expect(within(carte()).getByRole("button", { name: "Lancer la simulation" })).toBeDisabled();
    expect(memoire.simulations.demandes).toEqual([]);
    expect(await violations(container)).toEqual([]);
  });

  it("simule une hausse des présences : actuel, scénario, écart écrit en toutes lettres, effets et facteurs", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, memoire } = rendre();
    await choisirCycle(utilisateur);
    await ajouterPresences(utilisateur, "10");

    // Act
    await utilisateur.click(within(carte()).getByRole("button", { name: "Lancer la simulation" }));

    // Assert
    expect(await within(carte()).findByText("Simulation calculée.")).toHaveAttribute("role", "status");
    const couverts = within(carte()).getByRole("row", { name: /^Couverts 30 40/ });
    expect(couverts).toHaveTextContent("+10 (hausse)");
    expect(within(within(carte()).getByRole("table", { name: "Résultats de la simulation" })).getByRole("row", { name: /^Coût total/ }))
      .toHaveTextContent(/24,00\s\$32,00\s\$\+8,00\s\$ \(hausse\)/);
    expect(within(carte()).getByRole("table", { name: "Effet de chaque variation" })).toHaveTextContent("Variation 1 : Présences (2 repas)");
    expect(within(carte()).getByRole("table", { name: "Portions par mets" })).toHaveTextContent("Sauté");
    expect(within(carte()).getByText("Répartition des couverts : popularité observée des types de plat (parts égales au repli)"))
      .toBeInTheDocument();
    expect(within(carte()).getByText("Repas répartis selon la popularité observée : 1")).toBeInTheDocument();
    expect(within(carte()).getByText("Horizon : 7 jours")).toBeInTheDocument();
    expect(memoire.simulations.demandes).toEqual([{ cycleId: "c-hiver", date: "", horizonJours: "7",
      variations: [expect.objectContaining({ nature: "presences", mode: "ABSOLU", valeur: "10" })] }]);
    expect(await violations(container)).toEqual([]);
  });

  it("fait varier les présences d'un seul contingent de la dernière simulation et le nomme dans les effets (VF-42)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, memoire } = rendre({ contingents: [{ id: "k-a", nom: "Équipe A" }] });
    await choisirCycle(utilisateur);
    await ajouterPresences(utilisateur, "5");
    expect(within(carte()).getByRole("option", { name: "Tout le site (simulez d'abord pour choisir un contingent)" })).toBeInTheDocument();
    await utilisateur.click(within(carte()).getByRole("button", { name: "Lancer la simulation" }));
    await within(carte()).findByText("Simulation calculée.");
    await utilisateur.selectOptions(within(carte()).getByLabelText("Portée des présences"), "k-a");

    // Act
    await utilisateur.click(within(carte()).getByRole("button", { name: "Lancer la simulation" }));

    // Assert
    await waitFor(() => expect(memoire.simulations.demandes).toHaveLength(2));
    expect(memoire.simulations.demandes[1]?.variations[0]).toEqual(expect.objectContaining({ nature: "presences", contingentId: "k-a" }));
    expect(await within(carte()).findByRole("table", { name: "Effet de chaque variation" }))
      .toHaveTextContent("Variation 1 : Présences — Équipe A (2 repas)");
    expect(await violations(container)).toEqual([]);
  });

  it("une baisse en pourcentage et une variation retirée : l'écart négatif porte le signe moins et le mot « baisse »", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await choisirCycle(utilisateur);
    await utilisateur.click(within(carte()).getByRole("button", { name: "Ajouter une variation" }));
    await utilisateur.click(within(carte()).getByRole("button", { name: "Ajouter une variation" }));
    const premiere = within(carte()).getByRole("group", { name: "Variation 1" });
    await utilisateur.type(within(premiere).getByLabelText("Présences"), "-10");
    await utilisateur.selectOptions(within(premiere).getByLabelText("Mode"), "POURCENTAGE");
    await utilisateur.click(within(carte()).getByRole("button", { name: "Retirer la variation 2" }));

    // Act
    await utilisateur.click(within(carte()).getByRole("button", { name: "Lancer la simulation" }));

    // Assert
    expect(await within(carte()).findByRole("row", { name: /^Couverts 30 27/ })).toHaveTextContent("−3 (baisse)");
    expect(within(carte()).getByText(/Variation en pourcentage, de −100 à 300/)).toBeInTheDocument();
    expect(within(carte()).queryByRole("group", { name: "Variation 2" })).not.toBeInTheDocument();
  });

  it("sans variation, la simulation dit que le scénario est identique et l'écart est stable", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await choisirCycle(utilisateur);

    // Act
    await utilisateur.click(within(carte()).getByRole("button", { name: "Lancer la simulation" }));

    // Assert
    expect(await within(carte()).findByText("Aucune variation : le scénario est identique au cycle actuel.")).toBeInTheDocument();
    expect(within(carte()).getByRole("row", { name: /^Couverts/ })).toHaveTextContent("0 (stable)");
  });

  it("sans permission de lire les coûts : les montants sont annoncés masqués, le changement de prix est refusé sous son champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre({ sansCouts: true, denrees: [{ denreeId: "d-lait", nom: "Lait", stock: 4, besoinReference: 6,
      besoinScenario: 6, achatReference: 2, achatScenario: 2 }] }, ["menu.ecrire"]);
    await choisirCycle(utilisateur);
    await utilisateur.click(within(carte()).getByRole("button", { name: "Lancer la simulation" }));
    await within(carte()).findByText("Les montants ne sont pas affichés : la permission de lire les coûts est exigée.");
    await utilisateur.click(within(carte()).getByRole("button", { name: "Ajouter une variation" }));
    await utilisateur.selectOptions(within(carte()).getByLabelText("Nature"), "prix");
    await utilisateur.selectOptions(within(carte()).getByLabelText("Denrée"), "d-lait");
    await utilisateur.type(within(carte()).getByLabelText("Variation du prix (%)"), "10");

    // Act
    await utilisateur.click(within(carte()).getByRole("button", { name: "Lancer la simulation" }));

    // Assert
    expect(await within(carte()).findByText("Changer un prix exige la permission de lire les coûts.")).toBeInTheDocument();
    expect(within(carte()).getByLabelText("Nature")).toHaveAttribute("aria-invalid", "true");
    expect(within(carte()).queryByRole("row", { name: /^Coût total/ })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("une variation incomplète nomme chaque champ à corriger, conforme", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre();
    await choisirCycle(utilisateur);
    await utilisateur.click(within(carte()).getByRole("button", { name: "Ajouter une variation" }));
    await utilisateur.selectOptions(within(carte()).getByLabelText("Nature"), "part");

    // Act
    await utilisateur.click(within(carte()).getByRole("button", { name: "Lancer la simulation" }));

    // Assert
    await waitFor(() => expect(within(carte()).getByLabelText("Mets")).toHaveAttribute("aria-invalid", "true"));
    expect(within(carte()).getByLabelText("Part (%)")).toHaveAttribute("aria-invalid", "true");
    expect(within(carte()).getAllByText("Un champ exigé par cette variation est vide.").length).toBeGreaterThanOrEqual(2);
    expect(await violations(container)).toEqual([]);
  });

  it("une simulation trop vaste est refusée par un message qui dit quoi réduire", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ panne: new ErreurApi(422, "menu.simulation.trop-vaste") });
    await choisirCycle(utilisateur);

    // Act
    await utilisateur.click(within(carte()).getByRole("button", { name: "Lancer la simulation" }));

    // Assert
    expect(await within(carte()).findByText(/La simulation est trop vaste : réduisez l'horizon ou le nombre de mets./)).toBeInTheDocument();
  });

  it("remplace un mets par un mets du bottin parcouru page par page, puis enregistre le scénario qui s'ajoute à la liste", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, memoire } = rendre();
    await choisirCycle(utilisateur);
    await utilisateur.type(within(carte()).getByLabelText("Nom du scénario"), "  Mets 11 au souper ");
    await utilisateur.click(within(carte()).getByRole("button", { name: "Ajouter une variation" }));
    await utilisateur.selectOptions(within(carte()).getByLabelText("Nature"), "remplacement");
    await utilisateur.selectOptions(within(carte()).getByLabelText("Mets remplacé"), "m-saute");
    await utilisateur.click(await within(carte()).findByRole("button", { name: "Autres mets du bottin (page 2 sur 2)" }));
    await utilisateur.selectOptions(within(carte()).getByLabelText("Mets proposé"),
      await within(carte()).findByRole("option", { name: "Mets 11" }));

    // Act
    await utilisateur.click(within(carte()).getByRole("button", { name: "Enregistrer le scénario" }));

    // Assert
    expect(await within(carte()).findByText("Scénario « Mets 11 au souper » enregistré.")).toBeInTheDocument();
    const liste = within(carte()).getByRole("region", { name: "Scénarios enregistrés" });
    expect(await within(liste).findByRole("row", { name: /Mets 11 au souper/ })).toHaveTextContent("Du 7 décembre 2026, 7 jours");
    expect(within(carte()).getByRole("button", { name: "Autres mets du bottin (page 1 sur 2)" })).toBeInTheDocument();
    expect(memoire.simulations.demandes).toEqual([]);
    expect(await violations(container)).toEqual([]);
  });

  it("un nom vide est refusé à l'enregistrement sous le champ du nom", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await choisirCycle(utilisateur);

    // Act
    await utilisateur.click(within(carte()).getByRole("button", { name: "Enregistrer le scénario" }));

    // Assert
    expect(await within(carte()).findByText("Le nom du scénario doit compter de 1 à 120 caractères.")).toBeInTheDocument();
    expect(within(carte()).getByLabelText("Nom du scénario")).toHaveAttribute("aria-invalid", "true");
  });

  it("relit un scénario enregistré, recalculé, puis applique ses remplacements au cycle sur confirmation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, memoire } = rendre({ scenarios: [POULET, BAISSE] });
    await choisirCycle(utilisateur);
    await utilisateur.click(await within(carte()).findByRole("button", { name: "Relire « Poulet au jour 3 »" }));
    const commande = await within(carte()).findByRole("button", { name: "Appliquer « Poulet au jour 3 » au cycle" });
    expect(within(carte()).getByRole("heading", { name: "Scénario « Poulet au jour 3 »" })).toBeInTheDocument();
    await utilisateur.click(commande);
    const modale = screen.getByRole("dialog", { name: "Appliquer « Poulet au jour 3 » au cycle" });
    expect(modale).toHaveTextContent("appliqués à la version 3 du cycle");
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Appliquer au cycle" }));

    // Assert
    expect(await within(carte()).findByText("Scénario « Poulet au jour 3 » appliqué : le cycle passe à la version 4.")).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(memoire.cycle("c-hiver")?.repas[0]?.choix.map((choix) => choix.id)).toEqual(["m-1"]);
  });

  it("un scénario sans remplacement ne s'applique pas, et le dit", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ scenarios: [POULET, BAISSE] });
    await choisirCycle(utilisateur);

    // Act
    await utilisateur.click(await within(carte()).findByRole("button", { name: "Relire « Baisse des présences »" }));

    // Assert
    expect(await within(carte()).findByText("Seuls les remplacements de mets s'appliquent au cycle : ce scénario n'en contient pas."))
      .toBeInTheDocument();
    expect(within(carte()).queryByRole("button", { name: /^Appliquer/ })).not.toBeInTheDocument();
  });

  it("un cycle approuvé n'est plus modifiable : son scénario ne s'applique pas", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ scenarios: [ETE] });
    await choisirCycle(utilisateur, "c-ete");

    // Act
    await utilisateur.click(await within(carte()).findByRole("button", { name: "Relire « Poulet en été »" }));

    // Assert
    expect(await within(carte()).findByText("Ce cycle n'est plus modifiable : le scénario ne peut pas lui être appliqué.")).toBeInTheDocument();
  });

  it("compare deux scénarios côte à côte : valeur et écart de chacun, conforme", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre({ scenarios: [POULET, BAISSE] });
    await choisirCycle(utilisateur);
    await utilisateur.click(await within(carte()).findByRole("checkbox", { name: "Comparer « Poulet au jour 3 »" }));
    expect(within(carte()).getByRole("button", { name: "Comparer la sélection (1 scénario)" })).toBeDisabled();
    await utilisateur.click(within(carte()).getByRole("checkbox", { name: "Comparer « Baisse des présences »" }));

    // Act
    await utilisateur.click(within(carte()).getByRole("button", { name: "Comparer la sélection (2 scénarios)" }));

    // Assert
    const tableau = await within(carte()).findByRole("table", { name: "Comparaison : Poulet au jour 3, Baisse des présences" });
    expect(within(tableau).getByRole("row", { name: /^Couverts/ })).toHaveTextContent(/30\s*30 \(écart 0\)\s*24 \(écart −6\)/);
    expect(await violations(container)).toEqual([]);
  });

  it("en lecture seule : ni enregistrement ni application", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ scenarios: [POULET] }, []);
    await choisirCycle(utilisateur);

    // Act
    await utilisateur.click(await within(carte()).findByRole("button", { name: "Relire « Poulet au jour 3 »" }));

    // Assert
    expect(await within(carte()).findByRole("heading", { name: "Scénario « Poulet au jour 3 »" })).toBeInTheDocument();
    expect(within(carte()).queryByRole("button", { name: "Enregistrer le scénario" })).not.toBeInTheDocument();
    expect(within(carte()).queryByRole("button", { name: /^Appliquer/ })).not.toBeInTheDocument();
  });
  it("écrit les coûts partiels et nomme un mets ou une denrée sans nom", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ partiels: { coutReference: false, coutScenario: true, achatsReference: false, achatsScenario: false },
      mets: [{ recetteId: "m-x", nom: null, reference: 3, scenario: 3 }],
      denrees: [{ denreeId: "d-x", nom: null, stock: 0, besoinReference: 1, besoinScenario: 1, achatReference: 1, achatScenario: 1 }] });
    await choisirCycle(utilisateur);

    // Act
    await utilisateur.click(within(carte()).getByRole("button", { name: "Lancer la simulation" }));

    // Assert
    expect(await within(carte()).findByText(/Certains coûts sont partiels/)).toBeInTheDocument();
    expect(within(carte()).getByRole("table", { name: "Portions par mets" })).toHaveTextContent("Mets sans nom");
    expect(within(carte()).getByRole("table", { name: "Besoins et achats par denrée" })).toHaveTextContent("Denrée sans nom");
    await utilisateur.click(within(carte()).getByRole("button", { name: "Ajouter une variation" }));
    await utilisateur.selectOptions(within(carte()).getByLabelText("Nature"), "prix");
    expect(within(within(carte()).getByLabelText("Denrée")).getByRole("option", { name: "Denrée sans nom" })).toBeInTheDocument();
  });

  it("le mets proposé reste choisi d'une page du bottin à l'autre", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await choisirCycle(utilisateur);
    await utilisateur.click(within(carte()).getByRole("button", { name: "Ajouter une variation" }));
    await utilisateur.selectOptions(within(carte()).getByLabelText("Nature"), "remplacement");
    await utilisateur.click(await within(carte()).findByRole("button", { name: "Autres mets du bottin (page 2 sur 2)" }));
    await utilisateur.selectOptions(within(carte()).getByLabelText("Mets proposé"),
      await within(carte()).findByRole("option", { name: "Mets 11" }));

    // Act
    await utilisateur.click(within(carte()).getByRole("button", { name: "Autres mets du bottin (page 1 sur 2)" }));

    // Assert
    await within(carte()).findByRole("option", { name: "Mets 01" });
    expect(within(carte()).getByLabelText("Mets proposé")).toHaveDisplayValue("Mets 11");
    await utilisateur.selectOptions(within(carte()).getByLabelText("Mets proposé"), "");
    expect(within(carte()).queryByRole("option", { name: "Mets 11" })).not.toBeInTheDocument();
  });

  it("une comparaison qui échoue hors de l'API s'annonce sans détail de champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ scenarios: [POULET, BAISSE] }, ["menu.ecrire", "cout.lire"], MenuHorsLigne);
    await choisirCycle(utilisateur);
    await utilisateur.click(await within(carte()).findByRole("checkbox", { name: "Comparer « Poulet au jour 3 »" }));
    await utilisateur.click(within(carte()).getByRole("checkbox", { name: "Comparer « Baisse des présences »" }));

    // Act
    await utilisateur.click(within(carte()).getByRole("button", { name: "Comparer la sélection (2 scénarios)" }));

    // Assert
    expect(await within(carte()).findByRole("alert")).toBeInTheDocument();
    expect(within(carte()).queryByText(/doivent porter/)).not.toBeInTheDocument();
  });

  it("des scénarios de périodes différentes ne se comparent pas, et le message dit quoi faire", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre({ scenarios: [POULET, LONG] });
    await choisirCycle(utilisateur);
    await utilisateur.click(await within(carte()).findByRole("checkbox", { name: "Comparer « Poulet au jour 3 »" }));
    await utilisateur.click(within(carte()).getByRole("checkbox", { name: "Comparer « Deux semaines »" }));

    // Act
    await utilisateur.click(within(carte()).getByRole("button", { name: "Comparer la sélection (2 scénarios)" }));

    // Assert
    expect(await within(carte()).findByText(/Les scénarios comparés doivent porter sur la même période/)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("la liste des scénarios en échec l'annonce", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ panneScenarios: new ErreurApi(404, "menu.simulation.introuvable") });

    // Act
    await choisirCycle(utilisateur);

    // Assert
    expect(await within(carte()).findByText(/Ce scénario est introuvable./)).toBeInTheDocument();
  });

  it("un refus de l'application s'affiche dans la confirmation, qui reste ouverte et conforme", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre({ scenarios: [POULET] }, ["menu.ecrire", "cout.lire"], MenuConcurrent);
    await choisirCycle(utilisateur);
    await utilisateur.click(await within(carte()).findByRole("button", { name: "Relire « Poulet au jour 3 »" }));
    await utilisateur.click(await within(carte()).findByRole("button", { name: "Appliquer « Poulet au jour 3 » au cycle" }));
    const modale = screen.getByRole("dialog");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Appliquer au cycle" }));

    // Assert
    expect(await within(modale).findByText(/Le scénario ne change rien au cycle/)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("modifier le nom, le jour et l'horizon change la demande envoyée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { memoire } = rendre();
    await choisirCycle(utilisateur);
    await utilisateur.type(within(carte()).getByLabelText("Premier jour simulé"), "2026-12-14");
    await utilisateur.clear(within(carte()).getByLabelText("Jours simulés"));
    await utilisateur.type(within(carte()).getByLabelText("Jours simulés"), "3");

    // Act
    await utilisateur.click(within(carte()).getByRole("button", { name: "Lancer la simulation" }));

    // Assert
    await within(carte()).findByText("Simulation calculée.");
    expect(memoire.simulations.demandes.at(-1)).toEqual({ cycleId: "c-hiver", date: "2026-12-14", horizonJours: "3", variations: [] });
  });
});
