import type {
  FacteurRecommandation, MetsRecommande, QuantiteRecommandee, RecommandationRepas, SourceRecommandation,
} from "../../domaine/modele/Recommandation";
import type { FacteurRecommandationDto, MetsRecommandeDto, QuantiteRecommandeeDto, RecommandationRepasDto } from "../dto/RecommandationDto";

function versFacteur(dto: FacteurRecommandationDto): FacteurRecommandation {
  return { source: dto.source as SourceRecommandation, retenu: dto.retenu, valeur: dto.valeur, effet: dto.effet,
    observations: dto.observations };
}

function versQuantite(dto: QuantiteRecommandeeDto): QuantiteRecommandee {
  return { portions: dto.portions, minimum: dto.minimum, maximum: dto.maximum, strategie: dto.strategie, repli: dto.repli,
    facteurs: (dto.facteurs ?? []).map(versFacteur) };
}

function versMets(dto: MetsRecommandeDto): MetsRecommande {
  return { recetteId: dto.recetteId, nom: dto.nom ?? null, auMenu: dto.auMenu,
    quantite: dto.quantite === undefined || dto.quantite === null ? null : versQuantite(dto.quantite) };
}

/** Recommandation d'un repas ; des présences absentes (repas non prévu) valent `null`. */
export function versRecommandation(dto: RecommandationRepasDto): RecommandationRepas {
  const frequentation = dto.frequentation;
  return { menuPublie: dto.menuPublie,
    presences: frequentation === undefined || frequentation === null ? null : { prevision: frequentation.prevision,
      minimum: frequentation.minimum, maximum: frequentation.maximum, repli: frequentation.repli },
    mets: (dto.mets ?? []).map(versMets) };
}
