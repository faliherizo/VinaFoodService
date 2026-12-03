import type { EvenementSecurite, PageEvenements, Rapport, RubriquesSaisies, Seuils } from "../../domaine/modele/Incident";

/** Événements de sécurité du tenant (ST-12 a) : seuils de détection, registre, rubriques, clôture. */
export interface IncidentGateway {
  seuils(): Promise<Seuils>;
  definirSeuils(seuil: number, fenetreMinutes: number): Promise<void>;
  lister(page: number): Promise<PageEvenements>;
  lire(id: string): Promise<EvenementSecurite>;
  completer(id: string, rubriques: RubriquesSaisies): Promise<void>;
  clore(id: string, rapport: Rapport): Promise<void>;
}
