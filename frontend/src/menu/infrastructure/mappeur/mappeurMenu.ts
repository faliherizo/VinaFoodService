import {
  LIGNEE_PREMIERE, type Calage, type Cycle, type CycleResume, type JourCalendrier, type JourneeThematique, type LigneeCycle, type NouveauCycle,
  type PageListe, type Site,
} from "../../domaine/modele/Cycle";
import type { CalageDto, JourCalendrierDto, JourneeThematiqueDto, SiteDto } from "../dto/CalendrierDto";
import type { CycleDto, CycleResumeDto, LigneeDto, PageCyclesDto } from "../dto/CycleDto";
import { versRepas, versValidation } from "./mappeurComposition";

export function versCycleResume(dto: CycleResumeDto): CycleResume {
  return { id: dto.id, siteId: dto.siteId, nom: dto.nom, dureeJours: dto.dureeJours, debut: dto.debut, etat: dto.etat };
}

/**
 * Des exceptions et des repas absents du JSON deviennent des listes vides, triées par jour du cycle ; sans version, 0 ; sans lignée,
 * la première version (VF-90).
 */
export function versCycle(dto: CycleDto): Cycle {
  return { ...versCycleResume(dto), exceptions: [...(dto.exceptions ?? [])].sort((a, b) => a.jour - b.jour), version: dto.version ?? 0,
    repas: versRepas(dto.repas), validation: versValidation(dto.validation, dto.reglesFigeesLe), lignee: versLignee(dto.lignee) };
}

function versLignee(dto: LigneeDto | null | undefined): LigneeCycle {
  if (dto === null || dto === undefined) return LIGNEE_PREMIERE;
  return { numero: dto.numero, precedenteId: dto.precedenteId ?? null, creeePar: dto.creeePar ?? null, creeeParNom: dto.creeeParNom ?? null,
    creeeLe: dto.creeeLe ?? null, suivanteId: dto.suivanteId ?? null };
}

export function versPageCycles(dto: PageCyclesDto): PageListe<CycleResume> {
  return { elements: dto.elements.map(versCycleResume), page: dto.page, totalPages: dto.totalPages };
}

/** Un champ facultatif absent du JSON devient `null` ; des listes absentes, des listes vides. */
export function versCalage(dto: CalageDto): Calage {
  return { sejourLePlusLong: dto.sejourLePlusLong ?? null, dureeProposee: dto.dureeProposee ?? null, rotations: [...(dto.rotations ?? [])] };
}

export function versJourCalendrier(dto: JourCalendrierDto): JourCalendrier {
  return { date: dto.date, jourCycle: dto.jourCycle ?? null, journeeThematiqueId: dto.journeeThematiqueId ?? null,
    contingents: [...(dto.contingents ?? [])], effectifPrevu: dto.effectifPrevu };
}

export function versJourneeThematique(dto: JourneeThematiqueDto): JourneeThematique {
  return { id: dto.id, code: dto.code, libelles: dto.libelles, estEnVigueur: dto.estEnVigueur };
}

export function versSite(dto: SiteDto): Site {
  return { id: dto.id, code: dto.code, nom: dto.nom, estActif: dto.estActive };
}

/** Un nombre saisi vide est envoyé `null` (le serveur le refuse par champ) ; sinon tel quel, sans troncature. */
export function nombreSaisi(saisie: string): number | null {
  return saisie.trim() === "" ? null : Number(saisie);
}

/** Un champ vide est envoyé `null` : le serveur nomme le champ à corriger. */
export function versDemandeCycle(nouveau: NouveauCycle): Record<string, string | number | null> {
  return { siteId: nouveau.siteId === "" ? null : nouveau.siteId, nom: nouveau.nom, dureeJours: nombreSaisi(nouveau.dureeJours),
    debut: nouveau.debut === "" ? null : nouveau.debut };
}
