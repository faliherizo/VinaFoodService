import type {
  CorrectionPerte, Denree, JourneeProduction, Mets, NouveauSurplus, NouvellePerte, PageListe, ParametresProduction, Perte,
  ReferencesProduction, ReglageProduction, SaisieProductionRepas, Site, Surplus,
} from "../../domaine/modele/Production";

/** Sites, référentiels, mets et denrées lus par la production (VF-13). */
export interface ReferencesProductionGateway {
  listerSites(): Promise<readonly Site[]>;
  references(siteId: string): Promise<ReferencesProduction>;
  mets(page: number): Promise<PageListe<Mets>>;
  denrees(texte: string): Promise<readonly Denree[]>;
}

/** Production planifiée, produite, servie d'un site et d'un jour (VF-13). */
export interface JourneeGateway {
  journee(siteId: string, jour: string): Promise<JourneeProduction>;
  enregistrerProduction(saisie: SaisieProductionRepas): Promise<void>;
}

/** Registres en ajout seul : surplus et pertes (EF-45, EF-46, EF-50). */
export interface RegistresGateway {
  surplus(siteId: string, jour: string, page: number): Promise<PageListe<Surplus>>;
  enregistrerSurplus(nouveau: NouveauSurplus): Promise<string>;
  pertes(siteId: string, jour: string, page: number): Promise<PageListe<Perte>>;
  enregistrerPerte(nouvelle: NouvellePerte): Promise<string>;
  corrigerPerte(correction: CorrectionPerte): Promise<string>;
}

/** Paramètres de production du tenant, versionnés (ADR 0040). */
export interface ParametresProductionGateway {
  lireParametres(): Promise<ParametresProduction>;
  remplacerParametres(reglage: ReglageProduction, version: number): Promise<void>;
}

export type ProductionGateway = ReferencesProductionGateway & JourneeGateway & RegistresGateway & ParametresProductionGateway;
