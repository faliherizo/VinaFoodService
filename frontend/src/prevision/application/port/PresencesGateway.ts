import type {
  Facteur, NouveauFacteur, ParametresPrevision, PeriodeSite, PrevisionPresences, ReglagePrevision, SaisiePresence, TypesPrevision,
} from "../../domaine/modele/Prevision";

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

export type PrevisionPresencesGateway = PresencesGateway & FacteursGateway & ParametresPrevisionGateway;
