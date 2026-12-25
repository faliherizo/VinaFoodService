import type {
  CommentaireCellule, Controles, CoutPrevisionnel, GabaritMets, MetsClasse, ModificationMenu, ParametresCout, PopularitesCycle, ReferencesMenu, Regle,
  SaisieRegle, SaisieRepas, Strategie,
} from "../../domaine/modele/Composition";
import type {
  Calage, Cycle, CycleResume, JourCalendrier, JourneeThematique, NouveauCycle, PageListe, Site,
} from "../../domaine/modele/Cycle";
import type { MenuDuJour } from "../../domaine/modele/MenuDuJour";
import type { DecisionAPrendre, DecisionEnregistree, DemandeRecommandations, Recommandations } from "../../domaine/modele/Recommandation";
import type {
  ComparaisonScenarios, DemandeSimulation, NouveauScenario, ScenarioResume, Simulation,
} from "../../domaine/modele/Simulation";

/** Cycles de menus des sites du tenant, journées d'exception et calendrier calé sur les cédules. */
export interface CyclesGateway {
  listerSites(): Promise<readonly Site[]>;
  listerJourneesThematiques(): Promise<readonly JourneeThematique[]>;
  lireCalage(siteId: string, debut: string): Promise<Calage>;
  /** `siteId` vide : tous les sites de la portée. */
  listerCycles(siteId: string, page: number): Promise<PageListe<CycleResume>>;
  creerCycle(nouveau: NouveauCycle): Promise<string>;
  lireCycle(id: string): Promise<Cycle>;
  prevoirException(cycle: string, exception: { readonly jour: string; readonly journeeThematiqueId: string }): Promise<void>;
  retirerException(cycle: string, jour: number): Promise<void>;
  lireCalendrier(cycle: string, du: string, au: string): Promise<readonly JourCalendrier[]>;
}

/** Retour d'un cycle soumis : commentaire général (vide si seules des cellules sont commentées) et commentaires par cellule. */
export interface RetourCycle {
  readonly commentaire: string;
  readonly cellules: readonly CommentaireCellule[];
}

/** Composition des menus d'un cycle, contrôles, coût prévisionnel et validation (VF-08). */
export interface CompositionGateway {
  lireReferences(): Promise<ReferencesMenu>;
  /** `typePlatId` vide : tous les types de plat. */
  listerMets(typePlatId: string, page: number): Promise<PageListe<MetsClasse>>;
  /** Gabarits parmi 1 à 8 mets, et leurs composantes substituables (VF-89) ; un mets qui n'en est pas un est absent. */
  lireVariantesMets(recettes: readonly string[]): Promise<readonly GabaritMets[]>;
  composerRepas(cycle: string, saisie: SaisieRepas, version: number): Promise<void>;
  soumettreCycle(cycle: string, version: number): Promise<void>;
  approuverCycle(cycle: string, version: number): Promise<void>;
  /** Retour avec un commentaire général, ou des commentaires par cellule (au moins l'un des deux, VF-90). */
  retournerCycle(cycle: string, retour: RetourCycle, version: number): Promise<void>;
  /** Nouvelle version d'un cycle approuvé, en brouillon (VF-90) ; rend son identifiant. */
  creerNouvelleVersion(cycle: string): Promise<string>;
  lireControles(cycle: string): Promise<Controles>;
  lireCoutPrevisionnel(cycle: string): Promise<CoutPrevisionnel>;
  /** Popularité prévue des mets de chaque repas composé (VF-17, EF-24), à leur prochaine date de service. */
  lirePopularites(cycle: string): Promise<PopularitesCycle>;
  listerModifications(cycle: string, page: number): Promise<PageListe<ModificationMenu>>;
}

/** Règles de composition du tenant et familles d'aliments des mets (VF-08, ADR 0119). */
export interface ReglesGateway {
  listerStrategies(): Promise<readonly Strategie[]>;
  listerRegles(): Promise<readonly Regle[]>;
  creerRegle(saisie: SaisieRegle): Promise<string>;
  modifierRegle(id: string, saisie: SaisieRegle, version: number): Promise<void>;
  classerMets(recetteId: string, familles: readonly string[], version: number): Promise<void>;
  /** Stratégie du coût par convive du tenant (VF-89, ADR 0204). */
  lireParametresCout(): Promise<ParametresCout>;
  remplacerParametresCout(strategie: string, version: number): Promise<void>;
}

/** Recommandations expliquées d'un cycle, décidées par une personne (VF-19 ; EF-26, EF-48, EF-49 ; ADR 0104). */
export interface RecommandationsGateway {
  lireRecommandations(demande: DemandeRecommandations): Promise<Recommandations>;
  /** Enregistre la décision sur la version lue du cycle ; rend la version du cycle après la décision. */
  deciderRecommandation(cycle: string, decision: DecisionAPrendre): Promise<number>;
  listerDecisions(cycle: string, page: number): Promise<PageListe<DecisionEnregistree>>;
}

/**
 * Simulation de scénarios d'un cycle (VF-20, EF-28 ; ADR 0151) : simuler n'écrit rien ; un scénario s'enregistre, se relit recalculé,
 * se compare (2 ou 3) et ses remplacements s'appliquent au cycle sur la version lue.
 */
export interface SimulationsGateway {
  simuler(demande: DemandeSimulation): Promise<Simulation>;
  /** Rend l'identifiant du scénario enregistré. */
  enregistrerScenario(nouveau: NouveauScenario): Promise<string>;
  listerScenarios(cycle: string, page: number): Promise<PageListe<ScenarioResume>>;
  lireScenario(cycle: string, scenario: string): Promise<Simulation>;
  comparerScenarios(cycle: string, scenarios: readonly string[]): Promise<ComparaisonScenarios>;
  /** Applique les remplacements du scénario sur la version lue du cycle ; rend la version qui en résulte. */
  appliquerScenario(cycle: string, scenario: string, version: number): Promise<number>;
}

/** Menu du jour d'un site pour l'espace résident (VF-42, ADR 0170) : lecture seule, portée `menu.consulter-jour`. */
export interface MenuDuJourGateway {
  /** `siteId` vide : premier site consultable ; `jour` vide : aujourd'hui au fuseau du site. */
  lireMenuDuJour(siteId: string, jour: string): Promise<MenuDuJour>;
}

/** Port du module menu côté client : cycles, composition, règles, recommandations, simulation et menu du jour. */
export type MenuGateway = CyclesGateway & CompositionGateway & ReglesGateway & RecommandationsGateway & SimulationsGateway
  & MenuDuJourGateway;
