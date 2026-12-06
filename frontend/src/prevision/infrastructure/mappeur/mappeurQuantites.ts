import type { FacteurExplicatif, SourceFacteur } from "../../domaine/modele/Prevision";
import type {
  FacteurQuantite, FrequentationRepas, MetsRecommande, ParametresQuantites, QuantiteRecommandee, QuantitesRepas, ReglageQuantites,
  SourceQuantite,
} from "../../domaine/modele/Quantites";
import type { FacteurExplicatifDto } from "../dto/PrevisionDto";
import type {
  FacteurQuantiteDto, FrequentationRepasDto, MetsRecommandeDto, ParametresQuantitesDto, QuantiteRecommandeeDto, QuantitesRepasDto,
} from "../dto/QuantitesDto";
import { nombreSaisi } from "./mappeurPrevision";

function versFacteur(dto: FacteurQuantiteDto): FacteurQuantite {
  return { source: dto.source as SourceQuantite, retenu: dto.retenu, valeur: dto.valeur, effet: dto.effet, observations: dto.observations };
}

function versQuantite(dto: QuantiteRecommandeeDto): QuantiteRecommandee {
  return { portions: dto.portions, minimum: dto.minimum, maximum: dto.maximum, part: dto.part, strategie: dto.strategie,
    repli: dto.repli, facteurs: (dto.facteurs ?? []).map(versFacteur) };
}

function versMets(dto: MetsRecommandeDto): MetsRecommande {
  return { recetteId: dto.recetteId, nom: dto.nom ?? null, typePlatId: dto.typePlatId ?? null, auMenu: dto.auMenu,
    quantite: dto.quantite === undefined || dto.quantite === null ? null : versQuantite(dto.quantite) };
}

function versFacteurPresences(dto: FacteurExplicatifDto): FacteurExplicatif {
  return { source: dto.source as SourceFacteur, typeId: dto.typeId ?? null, detail: dto.detail, valeur: dto.valeur, effet: dto.effet };
}

function versFrequentation(dto: FrequentationRepasDto): FrequentationRepas {
  return { prevision: dto.prevision, minimum: dto.minimum, maximum: dto.maximum, strategie: dto.strategie, repli: dto.repli,
    facteurs: (dto.facteurs ?? []).map(versFacteurPresences) };
}

/** Quantités d'un repas ; une fréquentation absente (repas non prévu) vaut `null`, une liste absente une liste vide. */
export function versQuantites(dto: QuantitesRepasDto): QuantitesRepas {
  return { strategie: dto.strategie, version: dto.version, deduireSurplus: dto.deduireSurplus, jour: dto.jour,
    typeRepasId: dto.typeRepasId, menuPublie: dto.menuPublie,
    frequentation: dto.frequentation === undefined || dto.frequentation === null ? null : versFrequentation(dto.frequentation),
    mets: (dto.mets ?? []).map(versMets) };
}

export function versParametresQuantites(dto: ParametresQuantitesDto): ParametresQuantites {
  return { strategie: dto.strategie, fenetreJours: dto.fenetreJours, minimumObservations: dto.minimumObservations,
    deduireSurplus: dto.deduireSurplus, version: dto.version };
}

/** Un champ vide est envoyé `null` : le serveur nomme le champ à corriger. */
export function versDemandeParametresQuantites(reglage: ReglageQuantites): Record<string, string | number | boolean | null> {
  return { strategie: reglage.strategie.trim() === "" ? null : reglage.strategie, fenetreJours: nombreSaisi(reglage.fenetreJours),
    minimumObservations: nombreSaisi(reglage.minimumObservations),
    deduireSurplus: reglage.deduireSurplus === "" ? null : reglage.deduireSurplus === "oui" };
}
