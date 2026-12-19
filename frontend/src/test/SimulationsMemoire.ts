import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { SimulationsGateway } from "../menu/application/port/MenuGateway";
import { estModifiable, type Cycle, type PageListe } from "../menu/domaine/modele/Cycle";
import type {
  ComparaisonScenarios, DemandeSimulation, ContingentSimule, DenreeSimulee, IndicateurSimule, MetsSimule, NouveauScenario, PartielsSimulation, SaisieVariation,
  ScenarioResume, Simulation, VariationSimulee,
} from "../menu/domaine/modele/Simulation";

const INVALIDE = "commun.validation.invalide";
const TAILLE = 10;
/** Couverts et coût par couvert de la référence, quel que soit le cycle. */
const COUVERTS = 30;
const COUT_PAR_COUVERT = 0.8;

/** Contenu de la doublure de simulation ; `sansCouts` retire les montants comme le serveur sans `cout.lire`. */
export interface ContenuSimulations {
  readonly sansCouts?: boolean;
  readonly denrees?: readonly DenreeSimulee[];
  /** Contingents présents sur la période (VF-42). */
  readonly contingents?: readonly ContingentSimule[];
  /** Mets publiés à la place du premier mets du cycle (ex. un mets sans nom). */
  readonly mets?: readonly MetsSimule[];
  /** Coûts partiels publiés : une recette ou un prix manque. */
  readonly partiels?: PartielsSimulation;
  /** La liste des scénarios échoue de cette erreur. */
  readonly panneScenarios?: Error;
  /** La simulation échoue de cette erreur (ex. 422 `menu.simulation.trop-vaste`). */
  readonly panne?: Error;
  readonly scenarios?: readonly { readonly resume: ScenarioResume; readonly demande: DemandeSimulation }[];
}

/** Accès de la doublure aux cycles de la doublure du menu. */
export interface CyclesSimulables {
  trouver(id: string): Cycle;
  remplacer(cycle: Cycle): void;
}

interface Enregistre {
  readonly resume: ScenarioResume;
  readonly demande: DemandeSimulation;
}

function arrondi(valeur: number): number {
  return Math.round(valeur * 100) / 100;
}

/** Erreurs de champ des variations, nommées par leur rang comme le serveur. */
function erreursVariations(variations: readonly SaisieVariation[], sansCouts: boolean): { champ: string; code: string }[] {
  return variations.flatMap((variation, rang) => {
    const prefixe = `variations[${String(rang)}].`;
    const exiges: Readonly<Record<SaisieVariation["nature"], readonly (keyof SaisieVariation)[]>> = { presences: ["valeur"],
      remplacement: ["remplaceId", "proposeId"], prix: ["denreeId", "valeur"], part: ["metsId", "valeur"] };
    const manquants = exiges[variation.nature].filter((champ) => variation[champ].trim() === "")
      .map((champ) => ({ champ: prefixe + champ, code: "menu.simulation.champ-exige" }));
    return variation.nature === "prix" && sansCouts ? [...manquants, { champ: `${prefixe}nature`, code: "menu.simulation.prix-sans-cout" }]
      : manquants;
  });
}

/** Variation telle que le serveur la publie : ses seuls paramètres renseignés. */
function variationSimulee(variation: SaisieVariation, rang: number): VariationSimulee {
  const presences = variation.nature === "presences";
  return { rang: rang + 1, nature: variation.nature, repasTouches: presences ? 2 : 1, mode: presences ? variation.mode : null,
    valeur: variation.valeur === "" ? null : Number(variation.valeur), contingentId: variation.contingentId || null,
    remplaceId: variation.remplaceId || null,
    proposeId: variation.proposeId || null, denreeId: variation.denreeId || null, metsId: variation.metsId || null };
}

/**
 * Doublure en mémoire de la simulation (VF-20) : 30 couverts et 0,80 $ par couvert dans la référence ; une variation des présences
 * en absolu ajoute ses couverts, en pourcentage les multiplie ; mêmes refus que l'API (400 par champ, 404, 409, plafond ignoré).
 */
export class SimulationsMemoire implements SimulationsGateway {
  private readonly enregistres: Enregistre[];
  /** Demandes de simulation reçues, telles qu'envoyées par l'écran. */
  readonly demandes: DemandeSimulation[] = [];
  private compteur = 0;

  constructor(private readonly cycles: CyclesSimulables, private readonly contenu: ContenuSimulations = {}) {
    this.enregistres = [...(contenu.scenarios ?? [])];
  }

  simuler(demande: DemandeSimulation): Promise<Simulation> {
    return this.executer(() => {
      this.demandes.push(demande);
      return this.calculer(demande, null);
    });
  }

  enregistrerScenario(nouveau: NouveauScenario): Promise<string> {
    return this.executer(() => {
      const nom = nouveau.nom.trim();
      if (nom === "" || nom.length > 120) throw new ErreurApi(400, INVALIDE, [{ champ: "nom", code: "menu.simulation.nom-invalide" }]);
      const simulation = this.calculer(nouveau.demande, null);
      this.compteur += 1;
      const id = `scenario-${String(this.compteur)}`;
      this.enregistres.unshift({ demande: nouveau.demande, resume: { id, nom, du: simulation.du, jours: simulation.jours,
        variations: nouveau.demande.variations.length, creePar: "moi", creeLe: `2026-12-06T14:0${String(this.compteur % 10)}:00Z` } });
      return id;
    });
  }

  listerScenarios(cycle: string, page: number): Promise<PageListe<ScenarioResume>> {
    return this.executer(() => {
      this.cycles.trouver(cycle);
      if (this.contenu.panneScenarios !== undefined) throw this.contenu.panneScenarios;
      const duCycle = this.enregistres.filter((enregistre) => enregistre.demande.cycleId === cycle).map((enregistre) => enregistre.resume);
      return { elements: duCycle.slice((page - 1) * TAILLE, page * TAILLE), page, totalPages: Math.max(1, Math.ceil(duCycle.length / TAILLE)) };
    });
  }

  lireScenario(cycle: string, scenario: string): Promise<Simulation> {
    return this.executer(() => {
      const enregistre = this.scenario(cycle, scenario);
      return this.calculer(enregistre.demande, enregistre.resume);
    });
  }

  comparerScenarios(cycle: string, scenarios: readonly string[]): Promise<ComparaisonScenarios> {
    return this.executer(() => {
      if (scenarios.length < 2 || scenarios.length > 3) {
        throw new ErreurApi(400, INVALIDE, [{ champ: "ids", code: "menu.simulation.comparaison-invalide" }]);
      }
      const lus = scenarios.map((id) => this.scenario(cycle, id));
      const periodes = new Set(lus.map((lu) => `${lu.demande.date}/${lu.demande.horizonJours}`));
      if (periodes.size > 1) throw new ErreurApi(400, INVALIDE, [{ champ: "ids", code: "menu.simulation.periodes-differentes" }]);
      return { simulations: lus.map((lu) => this.calculer(lu.demande, lu.resume)) };
    });
  }

  appliquerScenario(cycle: string, scenario: string, version: number): Promise<number> {
    return this.executer(() => {
      const lu = this.cycles.trouver(cycle);
      if (lu.version !== version) {
        throw new ErreurApi(409, "commun.conflit.modification-concurrente", [], { auteur: "Camille Roy", modifieLe: "2026-12-04T15:30:00Z" });
      }
      const remplacements = this.scenario(cycle, scenario).demande.variations.filter((variation) => variation.nature === "remplacement");
      if (!estModifiable(lu)) throw new ErreurApi(409, "menu.cycle.non-modifiable");
      if (remplacements.length === 0) throw new ErreurApi(409, "menu.simulation.sans-changement");
      this.cycles.remplacer({ ...lu, version: lu.version + 1, repas: lu.repas.map((repas) => ({ ...repas, choix: repas.choix.map((choix) => {
        const remplacement = remplacements.find((variation) => variation.remplaceId === choix.id);
        return remplacement === undefined ? choix : { ...choix, id: remplacement.proposeId, nom: remplacement.proposeId };
      }) })) });
      return lu.version + 1;
    });
  }

  private scenario(cycle: string, id: string): Enregistre {
    this.cycles.trouver(cycle);
    const enregistre = this.enregistres.find((candidat) => candidat.resume.id === id && candidat.demande.cycleId === cycle);
    if (enregistre === undefined) throw new ErreurApi(404, "menu.simulation.introuvable");
    return enregistre;
  }

  /** Horizon demandé (14 jours sans valeur), refusé hors de 1 à 28 comme l'API, avec les erreurs des variations. */
  private horizonValide(demande: DemandeSimulation): number {
    const horizon = demande.horizonJours.trim() === "" ? 14 : Number(demande.horizonJours);
    const horsBornes = !Number.isInteger(horizon) || horizon < 1 || horizon > 28;
    const erreurs = [...(horsBornes ? [{ champ: "horizonJours", code: "menu.recommandation.horizon-invalide" }] : []),
      ...erreursVariations(demande.variations, this.contenu.sansCouts === true)];
    if (erreurs.length > 0) throw new ErreurApi(400, INVALIDE, erreurs);
    return horizon;
  }

  /** Couverts et coût total : la référence, puis chaque variation des présences dans l'ordre. */
  private indicateurs(demande: DemandeSimulation): { couverts: number; indicateurs: IndicateurSimule[] } {
    let couverts = COUVERTS;
    const effets = demande.variations.map((variation, rang) => {
      const avant = couverts;
      if (variation.nature === "presences") {
        couverts = variation.mode === "ABSOLU" ? couverts + Number(variation.valeur) : couverts * (1 + Number(variation.valeur) / 100);
      }
      return { rang: rang + 1, nature: variation.nature, effet: couverts - avant };
    });
    const cout = { code: "COUT_TOTAL", reference: arrondi(COUVERTS * COUT_PAR_COUVERT), scenario: arrondi(couverts * COUT_PAR_COUVERT),
      ecart: arrondi((couverts - COUVERTS) * COUT_PAR_COUVERT), effets: effets.map((effet) => ({ ...effet, effet: arrondi(effet.effet * COUT_PAR_COUVERT) })) };
    return { couverts, indicateurs: [{ code: "COUVERTS", reference: COUVERTS, scenario: couverts, ecart: couverts - COUVERTS, effets },
      ...(this.contenu.sansCouts === true ? [] : [cout])] };
  }

  private calculer(demande: DemandeSimulation, scenario: ScenarioResume | null): Simulation {
    const cycle = this.cycles.trouver(demande.cycleId);
    if (this.contenu.panne !== undefined) throw this.contenu.panne;
    const horizon = this.horizonValide(demande);
    const { couverts, indicateurs } = this.indicateurs(demande);
    return { cycleId: cycle.id, version: cycle.version, etat: cycle.etat, modifiable: estModifiable(cycle),
      du: demande.date === "" ? "2026-12-07" : demande.date, au: "2026-12-13",
      jours: horizon, calculeLe: "2026-12-06T14:00:00Z", montantsVisibles: this.contenu.sansCouts !== true,
      partiels: this.contenu.partiels ?? { coutReference: false, coutScenario: false, achatsReference: false, achatsScenario: false },
      scenario, indicateurs, mets: this.contenu.mets ?? cycle.repas.flatMap((repas) => repas.choix).slice(0, 1)
        .map((choix) => ({ recetteId: choix.id, nom: choix.nom, reference: COUVERTS, scenario: couverts })),
      denrees: [...(this.contenu.denrees ?? [])], variations: demande.variations.map(variationSimulee),
      facteurs: [{ code: "horizonJours", valeur: String(horizon) }, { code: "repartition", valeur: "popularite-observee" },
        { code: "repasParPopularite", valeur: "1" }],
      contingents: [...(this.contenu.contingents ?? [])] };
  }

  private executer<T>(action: () => T): Promise<T> {
    try {
      return Promise.resolve(action());
    } catch (erreur) {
      return Promise.reject(erreur instanceof Error ? erreur : new Error(String(erreur)));
    }
  }
}
