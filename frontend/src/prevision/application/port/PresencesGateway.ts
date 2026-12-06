import type {
  Facteur, NouveauFacteur, ParametresPrevision, PeriodeSite, PrevisionPresences, ReglagePrevision, SaisiePresence, TypesPrevision,
} from "../../domaine/modele/Prevision";
import type { DemandePopularite, ParametresPopularite, PopulariteSite, ReglagePopularite } from "../../domaine/modele/Popularite";
import type { DemandeQuantites, ParametresQuantites, QuantitesRepas, ReglageQuantites } from "../../domaine/modele/Quantites";

/** Prévision expliquée des présences, saisie du réel et types désignés (VF-16). */
export interface PresencesGateway {
  prevoir(periode: PeriodeSite): Promise<PrevisionPresences>;
  saisirPresence(saisie: SaisiePresence): Promise<void>;
  listerTypes(): Promise<TypesPrevision>;
}

/** Facteurs déclarés sur un site (VF-16). */
export interface FacteursGateway {
  listerFacteurs(periode: PeriodeSite): Promise<readonly Facteur[]>;
  declarerFacteur(nouveau: NouveauFacteur): Promise<string>;
  retirerFacteur(id: string): Promise<void>;
}

/** Paramètres de prévision du tenant, versionnés (ADR 0040). */
export interface ParametresPrevisionGateway {
  lireParametres(): Promise<ParametresPrevision>;
  remplacerParametres(reglage: ReglagePrevision, version: number): Promise<void>;
}

/** Popularité relative des plats d'un repas (VF-17, EF-23) et ses paramètres versionnés (ADR 0040, 0104). */
export interface PopulariteGateway {
  lirePopularite(demande: DemandePopularite): Promise<PopulariteSite>;
  lireParametresPopularite(): Promise<ParametresPopularite>;
  remplacerParametresPopularite(reglage: ReglagePopularite, version: number): Promise<void>;
}

/** Quantités recommandées par mets d'un repas (VF-18, EF-25, EF-64) et leurs paramètres versionnés (ADR 0040, 0104, 0138). */
export interface QuantitesGateway {
  lireQuantites(demande: DemandeQuantites): Promise<QuantitesRepas>;
  lireParametresQuantites(): Promise<ParametresQuantites>;
  remplacerParametresQuantites(reglage: ReglageQuantites, version: number): Promise<void>;
}

export type PrevisionPresencesGateway = PresencesGateway & FacteursGateway & ParametresPrevisionGateway & PopulariteGateway
  & QuantitesGateway;
