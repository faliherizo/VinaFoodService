import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { ParametresSynchronisationGateway } from "../synchronisation/application/port/ParametresSynchronisationGateway";
import type { ParametresSynchronisation } from "../synchronisation/domaine/modele/ParametresSynchronisation";

/** Doublure des paramètres de synchronisation : mêmes bornes (1 à 720 h), même conflit de version et mêmes refus que le serveur. */
export class ParametresSynchronisationMemoire implements ParametresSynchronisationGateway {
  readonly remplacements: { readonly duree: string; readonly version: number }[] = [];
  private parametres: ParametresSynchronisation = { dureeHorsLigneHeures: 72, dureeMinimumHeures: 1, dureeMaximumHeures: 720,
    version: 0 };

  /** Une autre personne a enregistré entre la lecture et l'envoi. */
  remplacerAilleurs(duree: number): void {
    this.parametres = { ...this.parametres, dureeHorsLigneHeures: duree, version: this.parametres.version + 1 };
  }

  lireParametres(): Promise<ParametresSynchronisation> {
    return Promise.resolve(this.parametres);
  }

  remplacerParametres(duree: string, version: number): Promise<void> {
    this.remplacements.push({ duree, version });
    if (version !== this.parametres.version) {
      return Promise.reject(new ErreurApi(409, "commun.modification-concurrente", [],
        { auteur: "Autre personne", modifieLe: "2026-12-01T10:00:00Z" }));
    }
    const heures = Number(duree);
    if (duree.trim() === "" || !Number.isInteger(heures) || heures < 1 || heures > 720) {
      return Promise.reject(new ErreurApi(400, "commun.validation.invalide",
        [{ champ: "dureeHorsLigneHeures", code: "synchronisation.parametres.duree-invalide" }]));
    }
    this.parametres = { ...this.parametres, dureeHorsLigneHeures: heures, version: version + 1 };
    return Promise.resolve();
  }
}
