import type { LigneLot, LotReprise, PageListe, TypeReprise } from "../../domaine/modele/Reprise";
import type { LigneLotDto, LotRepriseDto, PageDto, TypeRepriseDto } from "../dto/RepriseDto";

export function versPage<D, T>(dto: PageDto<D>, convertir: (element: D) => T): PageListe<T> {
  return { elements: dto.elements.map(convertir), page: dto.page, totalPages: dto.totalPages, total: dto.total };
}

export function versType(dto: TypeRepriseDto): TypeReprise {
  return { type: dto.type, colonnes: dto.colonnes.map((colonne) => ({ ...colonne })), cleNaturelle: dto.cleNaturelle,
    accepteDateOuverture: dto.accepteDateOuverture };
}

export function versLot(dto: LotRepriseDto): LotReprise {
  return { id: dto.id, numero: dto.numero, type: dto.type, activer: dto.activer, dateOuverture: dto.dateOuverture ?? null,
    etat: dto.etat, lignes: { ...dto.lignes }, deposeLe: dto.deposeLe, appliqueLe: dto.appliqueLe ?? null, applications: dto.applications, version: dto.version };
}

export function versLigne(dto: LigneLotDto): LigneLot {
  return { numero: dto.numero, statut: dto.statut, cle: dto.cle,
    erreurs: dto.erreurs.map((erreur) => ({ colonne: erreur.colonne ?? null, code: erreur.code })) };
}
