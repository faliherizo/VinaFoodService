import type { EvenementSecurite, PageEvenements, Rapport, ReglesDetection, RubriquesSaisies, Seuils } from "../../domaine/modele/Incident";

/** Événements de sécurité du tenant (ST-12 a) : règles de détection versionnées (ADR 0196), registre, rubriques, clôture. */
export interface IncidentGateway {
  seuils(): Promise<Seuils>;
  /** Remplace les deux règles sur la version lue (If-Match) ; une version dépassée est refusée (409). */
  remplacerSeuils(regles: ReglesDetection, version: number): Promise<void>;
  lister(page: number): Promise<PageEvenements>;
  lire(id: string): Promise<EvenementSecurite>;
  completer(id: string, rubriques: RubriquesSaisies): Promise<void>;
  clore(id: string, rapport: Rapport): Promise<void>;
}
