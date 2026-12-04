import type {
  Installation, ModificationInstallation, LieuStockage, NouveauLieuStockage, NouvelleInstallation, ParametresOrganisation, TypeStructure,
} from "../../domaine/modele/Installation";
import type { InstallationDto } from "../dto/InstallationDto";
import type { LieuStockageDto } from "../dto/LieuStockageDto";
import type { ParametresOrganisationDto } from "../dto/ParametresOrganisationDto";
import type { TypeStructureDto } from "../dto/TypeStructureDto";

/** Un champ facultatif absent du JSON devient `null`. */
export function versInstallation(dto: InstallationDto): Installation {
  return { id: dto.id, code: dto.code, nom: dto.nom, activeDu: dto.activeDu, activeAu: dto.activeAu ?? null, estActive: dto.estActive,
    typeId: dto.typeId ?? null, regionId: dto.regionId ?? null, fuseau: dto.fuseau, capacite: dto.capacite ?? null,
    version: dto.version };
}

/** Un champ facultatif vide n'est pas envoyé : le serveur retient sa date du jour, son fuseau par défaut, et rien d'autre. */
export function versDemandeInstallation(nouvelle: NouvelleInstallation): Record<string, string | number> {
  return {
    code: nouvelle.code,
    nom: nouvelle.nom,
    ...(nouvelle.activeDu === "" ? {} : { activeDu: nouvelle.activeDu }),
    ...(nouvelle.typeId === "" ? {} : { typeId: nouvelle.typeId }),
    ...(nouvelle.regionId === "" ? {} : { regionId: nouvelle.regionId }),
    ...(nouvelle.fuseau === "" ? {} : { fuseau: nouvelle.fuseau }),
    ...(nouvelle.capacite.trim() === "" ? {} : { capacite: Number(nouvelle.capacite) }),
  };
}

/** Remplacement complet : une région ou une capacité vide n'est pas envoyée, et le serveur la retire. */
export function versDemandeModificationInstallation(modification: ModificationInstallation): Record<string, string | number> {
  return {
    nom: modification.nom,
    fuseau: modification.fuseau,
    ...(modification.regionId === "" ? {} : { regionId: modification.regionId }),
    ...(modification.capacite.trim() === "" ? {} : { capacite: Number(modification.capacite) }),
  };
}

/** Un type vide n'est pas envoyé : lieu sans type. */
export function versDemandeLieuStockage(nouveau: NouveauLieuStockage): Record<string, string> {
  return { code: nouveau.code, nom: nouveau.nom, ...(nouveau.typeId === "" ? {} : { typeId: nouveau.typeId }) };
}

export function versLieuStockage(dto: LieuStockageDto): LieuStockage {
  return { id: dto.id, installationId: dto.installationId, code: dto.code, nom: dto.nom, typeId: dto.typeId ?? null };
}

export function versTypeStructure(dto: TypeStructureDto): TypeStructure {
  return { id: dto.id, code: dto.code, libelles: dto.libelles, estEnVigueur: dto.estEnVigueur };
}

/** Une désignation absente du JSON devient `null`. */
export function versParametres(dto: ParametresOrganisationDto): ParametresOrganisation {
  return { catalogueTypesInstallationId: dto.catalogueTypesInstallationId ?? null, catalogueTypesLieuxId: dto.catalogueTypesLieuxId ?? null,
    catalogues: dto.catalogues };
}
