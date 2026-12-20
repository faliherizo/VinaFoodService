import type { CibleAbonnement, SiteAbonnable, TypeAlerte } from "../modele/Alerte";
import type { SitePilotage } from "../modele/Rapport";
import { TYPES_ALERTE } from "./alertes";

/** Avis affichés par page (VF-50). */
export const AVIS_PAR_PAGE = 10;

/** Même cible : même site (ou tous les sites) et même type. */
function memeCible(a: CibleAbonnement, b: CibleAbonnement): boolean {
  return a.siteId === b.siteId && a.type === b.type;
}

export function estCochee(cibles: readonly CibleAbonnement[], cible: CibleAbonnement): boolean {
  return cibles.some((courante) => memeCible(courante, cible));
}

/** Ajoute la cible si elle est cochée, la retire sinon ; jamais de doublon. */
export function basculer(cibles: readonly CibleAbonnement[], cible: CibleAbonnement, cochee: boolean): CibleAbonnement[] {
  const autres = cibles.filter((courante) => !memeCible(courante, cible));
  return cochee ? [...autres, cible] : autres;
}

/** Types qu'on peut suivre sur tous ses sites : ceux d'au moins un site lisible, dans l'ordre du catalogue. */
export function typesDeTousLesSites(sites: readonly SiteAbonnable[]): TypeAlerte[] {
  return TYPES_ALERTE.filter((type) => sites.some((site) => site.types.includes(type)));
}

/** Sites du tenant pour un rôle : chacun admet tous les types (le rôle n'a pas de portée propre). */
export function sitesDuTenant(sites: readonly SitePilotage[]): SiteAbonnable[] {
  return sites.map((site) => ({ id: site.id, nom: site.nom, types: TYPES_ALERTE }));
}
