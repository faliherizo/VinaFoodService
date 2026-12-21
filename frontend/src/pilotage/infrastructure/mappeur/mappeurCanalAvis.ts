import type { CanalAvis } from "../../domaine/modele/Alerte";
import { langueAvis } from "../../domaine/regle/canalAvis";
import type { CanalAvisDto } from "../dto/AlertesDto";

/** Plafond par défaut de l'API quand la réponse n'en porte pas. */
const PLAFOND_PAR_DEFAUT = 4;

/** Canal de mes avis : champs absents tenus pour « aucune adresse, pas de courriel, fr-CA ». */
export function versCanalAvis(dto: CanalAvisDto): CanalAvis {
  return { adresse: dto.adresse ?? null, courriel: dto.courriel ?? false, consentiLe: dto.consentiLe ?? null, retireLe: dto.retireLe ?? null,
    langue: langueAvis(dto.langue ?? "fr-CA"), plafondQuotidien: dto.plafondQuotidien ?? PLAFOND_PAR_DEFAUT };
}
