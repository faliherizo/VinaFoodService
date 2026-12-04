import type { Contingent, NouveauContingent, NouvelleCedule, Site } from "../../domaine/modele/Contingent";
import type { ContingentDto } from "../dto/ContingentDto";
import type { SiteDto } from "../dto/SiteDto";

/** Un nombre saisi vide est envoyé `null` (le serveur le refuse par champ) ; sinon tel quel, sans troncature. */
export function nombreSaisi(saisie: string): number | null {
  return saisie.trim() === "" ? null : Number(saisie);
}

/** Des cédules absentes du JSON deviennent une liste vide. */
export function versContingent(dto: ContingentDto): Contingent {
  return { id: dto.id, nom: dto.nom, effectif: dto.effectif, cedules: [...(dto.cedules ?? [])] };
}

export function versSite(dto: SiteDto): Site {
  return { id: dto.id, code: dto.code, nom: dto.nom, estActif: dto.estActive };
}

export function versDemandeContingent(nouveau: NouveauContingent): Record<string, string | number | null> {
  return { nom: nouveau.nom, effectif: nombreSaisi(nouveau.effectif) };
}

/** Un site ou une date vides sont envoyés `null` : le serveur nomme le champ à corriger. */
export function versDemandeCedule(nouvelle: NouvelleCedule): Record<string, string | number | null> {
  return { siteId: nouvelle.siteId === "" ? null : nouvelle.siteId, joursPresents: nombreSaisi(nouvelle.joursPresents),
    joursAbsents: nombreSaisi(nouvelle.joursAbsents), premiereArrivee: nouvelle.premiereArrivee === "" ? null : nouvelle.premiereArrivee };
}
