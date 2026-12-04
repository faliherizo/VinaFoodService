import type { Contingent, NouveauContingent, NouvelleCedule, Site } from "../../domaine/modele/Contingent";

/** Contingents et cédules du tenant (référentiel borné à 200), et sites où les cédules s'appliquent. */
export interface PrevisionGateway {
  listerContingents(): Promise<readonly Contingent[]>;
  creerContingent(nouveau: NouveauContingent): Promise<string>;
  ajouterCedule(contingent: string, nouvelle: NouvelleCedule): Promise<string>;
  listerSites(): Promise<readonly Site[]>;
}
