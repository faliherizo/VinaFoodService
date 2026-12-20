import type {
  AbonnementsRoles, AvisAlerte, CibleAbonnement, MesAbonnements, PageAvis, TypeAlerte,
} from "../../domaine/modele/Alerte";
import { estTypeAlerte } from "../../domaine/regle/alertes";
import type { AbonnementsRolesDto, CibleAbonnementDto, MesAbonnementsDto, MesAvisDto } from "../dto/AlertesDto";

/** Cibles reçues ; un type que le client ne connaît pas est ignoré. */
function versCibles(cibles: readonly CibleAbonnementDto[] | undefined): CibleAbonnement[] {
  return (cibles ?? []).flatMap((cible): CibleAbonnement[] => (estTypeAlerte(cible.type) ? [{ siteId: cible.siteId, type: cible.type }] : []));
}

function versTypes(types: readonly string[] | undefined): TypeAlerte[] {
  return (types ?? []).filter(estTypeAlerte);
}

export function versMesAbonnements(dto: MesAbonnementsDto): MesAbonnements {
  return { cibles: versCibles(dto.cibles),
    sites: (dto.sites ?? []).map((site) => ({ id: site.id, nom: site.nom ?? "", types: versTypes(site.types) })) };
}

export function versAbonnementsRoles(dto: AbonnementsRolesDto): AbonnementsRoles {
  return { roles: (dto.roles ?? []).map((role) => ({ id: role.id, nom: role.nom, cibles: versCibles(role.cibles) })),
    sites: (dto.sites ?? []).map((site) => ({ id: site.id, nom: site.nom ?? "" })) };
}

export function versPageAvis(dto: MesAvisDto): PageAvis {
  const avis = (dto.avis.elements ?? []).flatMap((recu): AvisAlerte[] => (estTypeAlerte(recu.type) ? [{ ...recu, type: recu.type }] : []));
  return { avis, page: dto.avis.page, totalPages: dto.avis.totalPages, total: dto.avis.total, nonLus: dto.nonLus };
}

export function versDemandeAbonnement(cibles: readonly CibleAbonnement[]): { cibles: CibleAbonnementDto[] } {
  return { cibles: cibles.map((cible) => ({ siteId: cible.siteId, type: cible.type })) };
}
