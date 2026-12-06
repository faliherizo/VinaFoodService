import type {
  FacteurPopularite, ParametresPopularite, Popularite, PopulariteSite, ReglagePopularite, SourcePopularite,
} from "../../domaine/modele/Popularite";
import type { FacteurPopulariteDto, ParametresPopulariteDto, PopulariteDto, PopulariteSiteDto } from "../dto/PopulariteDto";
import { nombreSaisi } from "./mappeurPrevision";

function versFacteur(dto: FacteurPopulariteDto): FacteurPopularite {
  return { source: dto.source as SourcePopularite, retenu: dto.retenu, valeurs: [...(dto.valeurs ?? [])] };
}

function versPopularite(dto: PopulariteDto): Popularite {
  return { jour: dto.jour, typeRepasId: dto.typeRepasId, typesPlat: [...(dto.typesPlat ?? [])], strategie: dto.strategie,
    estimee: dto.estimee, repli: dto.repli, observations: dto.observations,
    parts: (dto.parts ?? []).map((part) => ({ typePlatId: part.typePlatId, pourcentage: part.pourcentage, minimum: part.minimum,
      maximum: part.maximum })),
    facteurs: (dto.facteurs ?? []).map(versFacteur) };
}

/** Popularité d'un repas d'un site ; une popularité absente (aucune configuration observée) vaut `null`. */
export function versPopulariteSite(dto: PopulariteSiteDto): PopulariteSite {
  return { strategie: dto.strategie, version: dto.version, typesPlatDesignes: dto.typesPlatDesignes,
    typesPlat: (dto.typesPlat ?? []).map((type) => ({ id: type.id, code: type.code, libelles: { ...(type.libelles ?? {}) },
      estEnVigueur: type.estEnVigueur })),
    configurations: (dto.configurations ?? []).map((configuration) => ({ typesPlat: [...(configuration.typesPlat ?? [])],
      observations: configuration.observations })),
    popularite: dto.popularite === undefined || dto.popularite === null ? null : versPopularite(dto.popularite) };
}

export function versParametresPopularite(dto: ParametresPopulariteDto): ParametresPopularite {
  return { strategie: dto.strategie, fenetreJours: dto.fenetreJours, ecartSaisonJours: dto.ecartSaisonJours,
    minimumObservations: dto.minimumObservations, version: dto.version };
}

/** Un champ vide est envoyé `null` : le serveur nomme le champ à corriger. */
export function versDemandeParametresPopularite(reglage: ReglagePopularite): Record<string, string | number | null> {
  return { strategie: reglage.strategie.trim() === "" ? null : reglage.strategie, fenetreJours: nombreSaisi(reglage.fenetreJours),
    ecartSaisonJours: nombreSaisi(reglage.ecartSaisonJours), minimumObservations: nombreSaisi(reglage.minimumObservations) };
}
