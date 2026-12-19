import type { ParametresSynchronisation } from "../../domaine/modele/ParametresSynchronisation";

/** Paramètres de la synchronisation du tenant (VF-40) : lecture, et remplacement sur la version lue (ADR 0040). */
export interface ParametresSynchronisationGateway {
  lireParametres(): Promise<ParametresSynchronisation>;
  /** `duree` : la saisie telle quelle ; une saisie vide ou hors bornes est refusée par le serveur sur son champ. */
  remplacerParametres(duree: string, version: number): Promise<void>;
}
