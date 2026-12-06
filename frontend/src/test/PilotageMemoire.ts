import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { FichierTelecharge } from "../commun/domaine/modele/FichierTelecharge";
import type { PilotageGateway } from "../pilotage/application/port/PilotageGateway";
import type {
  EvolutionCouts, FormatExport, LigneRapport, ParametresRapport, RapportCouts, ReferencesPilotage,
} from "../pilotage/domaine/modele/Rapport";

const TAILLE = 20;

/** Ligne vide de la doublure : aucun montant, aucune attribution. */
export const LIGNE_VIDE: LigneRapport = { cle: null, libelle: null, montantA: 0, montantB: null, ecart: null, ecartPourcentage: null,
  quantiteA: 0, quantiteB: null, coutUnitaireA: null, coutUnitaireB: null, ecartMoyenne: null, partielA: false, partielB: false,
  attribution: null };

export const REFERENCES_PILOTAGE: ReferencesPilotage = { sites: [{ id: "s-camp", nom: "Camp Lac-Vert" }, { id: "s-caf", nom: "Cafétéria" }],
  organisationEntiere: true, rapports: ["SERVI", "PERTES"], periodicites: ["QUOTIDIENNE", "HEBDOMADAIRE", "MENSUELLE", "TRIMESTRIELLE",
    "ANNUELLE"], axes: ["RECETTE", "MENU", "SITE", "PRESTATAIRE", "ORGANISATION"] };

/** Données servies par la doublure. */
export interface DonneesPilotage {
  readonly references?: ReferencesPilotage;
  /** Lignes consolidées (paginées par 20) et total ; sans lignes : « aucune donnée ». */
  readonly lignes?: readonly LigneRapport[];
  readonly total?: LigneRapport;
  readonly evolution?: EvolutionCouts["points"];
  /** Le rapport échoue de cette erreur (ex. 400 par champ). */
  readonly refusRapport?: Error;
  readonly refusExport?: Error;
  readonly panneReferences?: Error;
  readonly panneEvolution?: Error;
  /** L'export ne répond jamais : l'écran reste « en préparation ». */
  readonly exportSuspendu?: boolean;
}

/** Période mensuelle, trimestrielle ou annuelle contenant le jour (les autres périodicités rendent le jour même). */
function periodeDe(periodicite: ParametresRapport["periodicite"], jour: string): { debut: string; fin: string } {
  const [annee = "2026", mois = "01"] = jour.split("-");
  if (periodicite === "ANNUELLE") return { debut: `${annee}-01-01`, fin: `${annee}-12-31` };
  if (periodicite === "MENSUELLE") {
    const dernier = new Date(Number(annee), Number(mois), 0).getDate();
    return { debut: `${annee}-${mois}-01`, fin: `${annee}-${mois}-${String(dernier)}` };
  }
  return { debut: jour, fin: jour };
}

/** Doublure en mémoire de l'API du pilotage : mémorise les demandes, rend les lignes fournies par pages de 20. */
export class PilotageMemoire implements PilotageGateway {
  readonly demandes: { parametres: ParametresRapport; page: number }[] = [];
  readonly exports: { parametres: ParametresRapport; format: FormatExport }[] = [];

  constructor(private readonly donnees: DonneesPilotage = {}) {}

  references(): Promise<ReferencesPilotage> {
    if (this.donnees.panneReferences !== undefined) return Promise.reject(this.donnees.panneReferences);
    return Promise.resolve(this.donnees.references ?? REFERENCES_PILOTAGE);
  }

  rapport(parametres: ParametresRapport, page: number): Promise<RapportCouts> {
    this.demandes.push({ parametres, page });
    if (this.donnees.refusRapport !== undefined) return Promise.reject(this.donnees.refusRapport);
    const lignes = this.donnees.lignes ?? [];
    const compare = parametres.periodeB !== "";
    return Promise.resolve({
      rapport: parametres.rapport, periodicite: parametres.periodicite, axe: parametres.axe,
      periodeA: periodeDe(parametres.periodicite, parametres.periodeA),
      periodeB: compare ? periodeDe(parametres.periodicite, parametres.periodeB) : null,
      total: this.donnees.total ?? LIGNE_VIDE,
      lignes: { elements: lignes.slice((page - 1) * TAILLE, page * TAILLE), page, totalPages: Math.max(1, Math.ceil(lignes.length / TAILLE)) },
      explication: { methode: "SEQUENTIELLE", dateReferenceA: periodeDe(parametres.periodicite, parametres.periodeA).fin,
        dateReferenceB: compare ? periodeDe(parametres.periodicite, parametres.periodeB).fin : null, metsNonChiffres: 1,
        pertesNonValorisees: 2 },
    });
  }

  evolution(parametres: ParametresRapport): Promise<EvolutionCouts> {
    if (this.donnees.panneEvolution !== undefined) return Promise.reject(this.donnees.panneEvolution);
    return Promise.resolve({ rapport: parametres.rapport, periodicite: parametres.periodicite, points: this.donnees.evolution ?? [] });
  }

  exporter(parametres: ParametresRapport, format: FormatExport): Promise<FichierTelecharge> {
    this.exports.push({ parametres, format });
    if (this.donnees.exportSuspendu === true) return new Promise(() => undefined);
    if (this.donnees.refusExport !== undefined) return Promise.reject(this.donnees.refusExport);
    return Promise.resolve({ nom: `rapport-couts.${format}`, contenu: new Blob(["rapport"]) });
  }
}

/** Refus 400 du serveur, par champ. */
export function refusParChamp(champ: string, code: string): ErreurApi {
  return new ErreurApi(400, "commun.validation.invalide", [{ champ, code }]);
}
