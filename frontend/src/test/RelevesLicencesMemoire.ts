import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { LicencesGateway } from "../locataire/application/port/LicencesGateway";
import type { CriteresReleves, PageReleves, ReleveLicences } from "../locataire/domaine/modele/Licences";

const TAILLE = 20;

/** Relevé d'essai du jour donné : 40 utilisateurs et 3 sites, relevé à 5 h 05 UTC. */
export function releveDu(jour: string, utilisateursActifs = 40, sitesActifs = 3): ReleveLicences {
  return { jour, utilisateursActifs, sitesActifs, releveLe: `${jour}T05:05:00Z` };
}

/** Doublure de l'historique des licences : mêmes règles que l'API (plus récents d'abord, bornes incluses, intervalle inversé → 400). */
export class RelevesLicencesMemoire implements LicencesGateway {
  historique: ReleveLicences[] = [];
  /** Simule un refus du serveur (permission retirée, second facteur exigé). */
  estRefuse = false;

  releves(criteres: CriteresReleves, page: number): Promise<PageReleves> {
    if (this.estRefuse) return Promise.reject(new ErreurApi(403, "commun.acces.refuse", []));
    if (criteres.du !== "" && criteres.au !== "" && criteres.du > criteres.au) {
      return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ: "du", code: "licences.intervalle.inverse" }]));
    }
    const retenus = this.historique.filter((releve) => (criteres.du === "" || releve.jour >= criteres.du) && (criteres.au === "" || releve.jour <= criteres.au))
      .toSorted((a, b) => b.jour.localeCompare(a.jour));
    const elements = retenus.slice((page - 1) * TAILLE, page * TAILLE);
    return Promise.resolve({ elements, page, totalPages: Math.ceil(retenus.length / TAILLE), total: retenus.length });
  }
}
