import type { EtatReemploi, ReemploiSurplus } from "../../domaine/modele/Production";
import type { ReemploisDuJourDto } from "../dto/ReemploiDto";

const ETATS: ReadonlySet<string> = new Set<EtatReemploi>(["PROPOSE", "ACCEPTE", "REFUSE", "AUCUN"]);

/**
 * Traduction du contrat du menu vers le modèle de la production (couche anticorruption) : champs absents nuls, liste absente vide ;
 * un état que la production ne connaît pas est écarté (le surplus garde alors son affichage propre).
 */
export function versReemplois(dto: ReemploisDuJourDto): readonly ReemploiSurplus[] {
  return (dto.reemplois ?? []).filter((reemploi) => ETATS.has(reemploi.etat)).map((reemploi) => ({ surplusId: reemploi.surplusId,
    etat: reemploi.etat as EtatReemploi, date: reemploi.date ?? null, jourCycle: reemploi.jourCycle ?? null,
    typeRepasId: reemploi.typeRepasId ?? null, congelerAvant: reemploi.congelerAvant ?? null }));
}
