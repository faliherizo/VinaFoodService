import type { TypeIdentifiant } from "../../domaine/modele/TypeIdentifiant";

/** Référentiel borné des types d'identifiant du tenant (≤ 200). */
export interface TypesIdentifiantGateway {
  lister(): Promise<readonly TypeIdentifiant[]>;
}
