import type {
  Facteur, FacteurExplicatif, LignePrevision, NatureFacteur, NouveauFacteur, ParametresPrevision, PrevisionPresences,
  ReglagePrevision, SaisiePresence, SourceFacteur, TypePrevision, TypesPrevision,
} from "../../domaine/modele/Prevision";
import type {
  FacteurDto, FacteurExplicatifDto, LignePrevisionDto, ParametresPrevisionDto, PrevisionPresencesDto, TypePrevisionDto,
  TypesPrevisionDto,
} from "../dto/PrevisionDto";
import { nombreSaisi } from "./mappeurPrevision";

function texteOuNull(saisie: string): string | null {
  return saisie.trim() === "" ? null : saisie;
}

function versType(dto: TypePrevisionDto): TypePrevision {
  return { id: dto.id, code: dto.code, libelles: { ...(dto.libelles ?? {}) }, estEnVigueur: dto.estEnVigueur };
}

/** Un rôle non désigné rend une liste vide (ou absente) : jamais d'erreur. */
export function versTypes(dto: TypesPrevisionDto): TypesPrevision {
  return { repas: (dto.repas ?? []).map(versType), travaux: (dto.travaux ?? []).map(versType),
    evenements: (dto.evenements ?? []).map(versType) };
}

function versFacteurExplicatif(dto: FacteurExplicatifDto): FacteurExplicatif {
  return { source: dto.source as SourceFacteur, typeId: dto.typeId ?? null, detail: dto.detail, valeur: dto.valeur,
    effet: dto.effet };
}

function versLigne(dto: LignePrevisionDto): LignePrevision {
  return { jour: dto.jour, typeRepasId: dto.typeRepasId, prevu: dto.prevu, prevision: dto.prevision, minimum: dto.minimum,
    maximum: dto.maximum, reel: dto.reel ?? null, ecart: dto.ecart ?? null, strategie: dto.strategie, repli: dto.repli,
    facteurs: (dto.facteurs ?? []).map(versFacteurExplicatif) };
}

export function versPrevision(dto: PrevisionPresencesDto): PrevisionPresences {
  return { strategie: dto.strategie, version: dto.version, typesRepasDesignes: dto.typesRepasDesignes,
    lignes: (dto.lignes ?? []).map(versLigne) };
}

export function versFacteur(dto: FacteurDto): Facteur {
  return { id: dto.id, siteId: dto.siteId, nature: dto.nature as NatureFacteur, typeId: dto.typeId, du: dto.du, au: dto.au,
    effetPourcentage: dto.effetPourcentage, description: dto.description };
}

export function versParametres(dto: ParametresPrevisionDto): ParametresPrevision {
  return { strategie: dto.strategie, fenetreJours: dto.fenetreJours, minimumObservations: dto.minimumObservations,
    version: dto.version };
}

/** Un champ vide est envoyé `null` : le serveur nomme le champ à corriger. */
export function versDemandePresence(saisie: SaisiePresence): Record<string, string | number | null> {
  return { siteId: texteOuNull(saisie.siteId), jour: texteOuNull(saisie.jour), typeRepasId: texteOuNull(saisie.typeRepasId),
    nombre: nombreSaisi(saisie.nombre) };
}

export function versDemandeFacteur(nouveau: NouveauFacteur): Record<string, string | number | null> {
  return { siteId: texteOuNull(nouveau.siteId), nature: texteOuNull(nouveau.nature), typeId: texteOuNull(nouveau.typeId),
    du: texteOuNull(nouveau.du), au: texteOuNull(nouveau.au), effetPourcentage: nombreSaisi(nouveau.effetPourcentage),
    description: nouveau.description };
}

export function versDemandeParametres(reglage: ReglagePrevision): Record<string, string | number | null> {
  return { strategie: texteOuNull(reglage.strategie), fenetreJours: nombreSaisi(reglage.fenetreJours),
    minimumObservations: nombreSaisi(reglage.minimumObservations) };
}
