import type {
  Calage, Cycle, CycleResume, JourCalendrier, JourneeThematique, NouveauCycle, PageListe, Site,
} from "../../domaine/modele/Cycle";

/** Cycles de menus des sites du tenant, journées d'exception et calendrier calé sur les cédules. */
export interface MenuGateway {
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
