import type { CoutRecette, CoutVersion, DemandeCoutVersion, SiteCout } from "../../domaine/modele/Cout";

/** Coût de revient vu du bottin et de la fiche recette (VF-88, EF-02, EF-05, EF-08) ; réservé à `cout.lire`. */
export interface CoutRecetteGateway {
  /** Sites de la portée de l'utilisatrice. */
  listerSites(): Promise<readonly SiteCout[]>;
  /** Coût des recettes d'une page du bottin en une lecture (1 à 100) ; une recette sans version active est absente. */
  lireCoutsBottin(siteId: string, recetteIds: readonly string[]): Promise<readonly CoutRecette[]>;
  /** Coût d'une version, de sa variante et du lot ; la recette n'est pas modifiée. */
  lireCoutVersion(id: string, numero: number, demande: DemandeCoutVersion): Promise<CoutVersion>;
}
