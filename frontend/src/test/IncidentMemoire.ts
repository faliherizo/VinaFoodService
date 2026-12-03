import type { IncidentGateway } from "../incident/application/port/IncidentGateway";
import type { EvenementSecurite, PageEvenements, Rapport, RubriquesSaisies, Seuils } from "../incident/domaine/modele/Incident";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";

const invalide = (erreurs: { champ: string; code: string }[]) => new ErreurApi(400, "commun.validation.invalide", erreurs);

/** Doublure des événements de sécurité : registre et seuils fixés par le test, mêmes refus que l'API. */
export class IncidentMemoire implements IncidentGateway {
  seuilsFixes: Seuils = { seuil: 20, fenetreMinutes: 60, estParDefaut: true };
  evenements: EvenementSecurite[] = [];
  /** Simule un utilisateur sans la permission securite.evenements.gerer. */
  estRefuse = false;

  seuils(): Promise<Seuils> {
    if (this.estRefuse) return Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse", []));
    return Promise.resolve(this.seuilsFixes);
  }

  definirSeuils(seuil: number, fenetreMinutes: number): Promise<void> {
    if (seuil < 1 || seuil > 1000) return Promise.reject(invalide([{ champ: "seuil", code: "incident.seuil-invalide" }]));
    this.seuilsFixes = { seuil, fenetreMinutes, estParDefaut: false };
    return Promise.resolve();
  }

  lister(page: number): Promise<PageEvenements> {
    return Promise.resolve({ elements: this.evenements.slice((page - 1) * 20, page * 20), page, totalPages: Math.ceil(this.evenements.length / 20),
      total: this.evenements.length });
  }

  lire(id: string): Promise<EvenementSecurite> {
    const evenement = this.evenements.find((candidat) => candidat.id === id);
    return evenement === undefined ? Promise.reject(new ErreurApi(404, "incident.evenement-introuvable", [])) : Promise.resolve(evenement);
  }

  completer(id: string, rubriques: RubriquesSaisies): Promise<void> {
    const { periodeDebut, periodeFin, priseConnaissance } = rubriques;
    if (periodeDebut === null || periodeFin === null || priseConnaissance === null || rubriques.mesures.trim() === "") {
      return Promise.reject(invalide([{ champ: "rubriques", code: "incident.rubriques-invalides" }]));
    }
    this.remplacer(id, { rubriques: { ...rubriques, periodeDebut, periodeFin, priseConnaissance } });
    return Promise.resolve();
  }

  clore(id: string, rapport: Rapport): Promise<void> {
    if (rapport.causes.trim() === "") return Promise.reject(invalide([{ champ: "causes", code: "incident.rapport-requis" }]));
    this.remplacer(id, { statut: "CLOS", rapport, closLe: "2026-11-12T23:00:00Z" });
    return Promise.resolve();
  }

  private remplacer(id: string, changement: Partial<EvenementSecurite>): void {
    this.evenements = this.evenements.map((evenement) => (evenement.id === id ? { ...evenement, ...changement } : evenement));
  }
}
