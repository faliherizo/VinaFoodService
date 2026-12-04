import type { CriteresReleves, PageReleves } from "../../domaine/modele/Licences";

/** Historique des licences du tenant de la session (VF-32, ENF-16) : relevés les plus récents d'abord. */
export interface LicencesGateway {
  releves(criteres: CriteresReleves, page: number): Promise<PageReleves>;
}
