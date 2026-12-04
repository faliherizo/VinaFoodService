import type { Affectation, NouveauPartenaire, NouvelleAffectation, Partenaire } from "../../domaine/modele/Partenaire";

/** Organisations partenaires du tenant et affectations des prestataires aux sites (VF-01b). */
export interface PartenaireGateway {
  /** Partenaires du tenant, triés par code (référentiel borné, ≤ 200). */
  listerPartenaires(): Promise<readonly Partenaire[]>;
  inscrirePartenaire(nouveau: NouveauPartenaire): Promise<string>;
  /** Affectations d'un partenaire, les plus récentes d'abord. */
  listerAffectations(partenaire: string): Promise<readonly Affectation[]>;
  affecter(partenaire: string, nouvelle: NouvelleAffectation): Promise<string>;
  terminerAffectation(partenaire: string, affectation: string, date: string): Promise<void>;
}
