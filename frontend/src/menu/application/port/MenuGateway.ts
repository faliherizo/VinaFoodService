import type {
  Controles, CoutPrevisionnel, MetsClasse, ModificationMenu, PopularitesCycle, ReferencesMenu, Regle, SaisieRegle, SaisieRepas,
  Strategie,
} from "../../domaine/modele/Composition";
import type {
  Calage, Cycle, CycleResume, JourCalendrier, JourneeThematique, NouveauCycle, PageListe, Site,
} from "../../domaine/modele/Cycle";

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

/** Composition des menus d'un cycle, contrôles, coût prévisionnel et validation (VF-08). */
export interface CompositionGateway {
  lireReferences(): Promise<ReferencesMenu>;
  /** `typePlatId` vide : tous les types de plat. */
  listerMets(typePlatId: string, page: number): Promise<PageListe<MetsClasse>>;
  composerRepas(cycle: string, saisie: SaisieRepas, version: number): Promise<void>;
  soumettreCycle(cycle: string, version: number): Promise<void>;
  approuverCycle(cycle: string, version: number): Promise<void>;
  retournerCycle(cycle: string, commentaire: string, version: number): Promise<void>;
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
}

/** Port du module menu côté client : cycles, composition et règles. */
export type MenuGateway = CyclesGateway & CompositionGateway & ReglesGateway;
