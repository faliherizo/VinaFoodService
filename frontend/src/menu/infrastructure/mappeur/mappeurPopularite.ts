import type { PopularitesCycle, SourcePopularite } from "../../domaine/modele/Composition";
import type { PopularitesCycleDto } from "../dto/CompositionDto";

/** Popularités prévues du cycle : listes absentes vides, popularité ou type absents nuls. */
export function versPopularites(dto: PopularitesCycleDto): PopularitesCycle {
  return { date: dto.date, repas: (dto.repas ?? []).map((repas) => ({ jour: repas.jour, typeRepasId: repas.typeRepasId,
    dateReference: repas.dateReference, estimee: repas.estimee, repli: repas.repli, observations: repas.observations,
    mets: (repas.mets ?? []).map((mets) => ({ recetteId: mets.recetteId, typePlatId: mets.typePlatId ?? null,
      popularite: mets.popularite ?? null })),
    facteurs: (repas.facteurs ?? []).map((facteur) => ({ source: facteur.source as SourcePopularite, retenu: facteur.retenu,
      valeurs: [...(facteur.valeurs ?? [])] })) })) };
}
