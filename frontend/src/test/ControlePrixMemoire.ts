import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { FichierTelecharge } from "../commun/domaine/modele/FichierTelecharge";
import type { ControlePrixGateway } from "../finance/application/port/ControlePrixGateway";
import type {
  CommandeAFacturer, ControleHebdomadaire, Demande, DemandeCreee, DetailDemande, EtatDemande, FiltresControle, LigneControlee, PageControle,
  ParametresControle, PieceJointe, ReferencesControle, ReponseFournisseur, SaisieDemande, SaisieFacture, SaisieParametresControle,
} from "../finance/domaine/modele/ControlePrix";

const TAILLE = 20;

/** Données servies par la doublure (fictives). */
export interface DonneesControlePrix {
  readonly references?: ReferencesControle;
  readonly lignes?: readonly LigneControlee[];
  readonly demandes?: readonly Demande[];
  readonly details?: readonly DetailDemande[];
  readonly commandes?: readonly CommandeAFacturer[];
  readonly parametres?: ParametresControle;
  /** Ces lectures ou écritures échouent de cette erreur. */
  readonly panneReferences?: Error;
  readonly panneControle?: Error;
  readonly panneDemandes?: Error;
  readonly panneParametres?: Error;
  readonly refusFacture?: Error;
  readonly refusTransition?: Error;
  readonly refusParametres?: Error;
  /** Pièces jointes par demande (VF-41). */
  readonly pieces?: Readonly<Record<string, readonly PieceJointe[]>>;
  readonly refusPiece?: Error;
  readonly pannePieces?: Error;
  readonly panneTelechargement?: Error;
  readonly panneExport?: Error;
}

export const REFERENCES_CONTROLE_VIDES: ReferencesControle = { perimetre: "TENANT", fournisseurs: [], sites: [], semaineCourante: "2026-W48",
  parametres: { tolerancePourcentage: 0, toleranceMontant: 0, seuilDoubleControle: null, devise: "CAD", version: 0 } };

function page<T>(elements: readonly T[], numero: number): PageControle<T> {
  return { elements: elements.slice((numero - 1) * TAILLE, numero * TAILLE), page: numero,
    totalPages: Math.max(1, Math.ceil(elements.length / TAILLE)), total: elements.length };
}

function invalide(champ: string, code: string): ErreurApi {
  return new ErreurApi(400, "commun.validation.invalide", [{ champ, code }]);
}

/** Doublure en mémoire du port : contrôle filtré comme l'API, refus par champ, écritures mémorisées pour les assertions. */
export class ControlePrixMemoire implements ControlePrixGateway {
  readonly lectures: { readonly filtres: FiltresControle; readonly page: number }[] = [];
  readonly factures: SaisieFacture[] = [];
  readonly preparations: SaisieDemande[] = [];
  readonly transitions: { readonly id: string; readonly acte: string; readonly version: number; readonly reponse?: ReponseFournisseur }[] = [];
  readonly parametres: { readonly saisie: SaisieParametresControle; readonly version: number }[] = [];
  readonly exports: FiltresControle[] = [];
  readonly jointes: { readonly demandeId: string; readonly nom: string }[] = [];
  readonly telechargees: string[] = [];

  constructor(private readonly donnees: DonneesControlePrix = {}) {}

  lireReferences(): Promise<ReferencesControle> {
    if (this.donnees.panneReferences !== undefined) return Promise.reject(this.donnees.panneReferences);
    return Promise.resolve(this.donnees.references ?? REFERENCES_CONTROLE_VIDES);
  }

  lireControle(filtres: FiltresControle, numero: number): Promise<ControleHebdomadaire> {
    this.lectures.push({ filtres, page: numero });
    if (this.donnees.panneControle !== undefined) return Promise.reject(this.donnees.panneControle);
    const toutes = (this.donnees.lignes ?? []).filter((ligne) => filtres.fournisseurId === "" || ligne.fournisseurId === filtres.fournisseurId);
    const retenues = toutes.filter((ligne) => !filtres.ecartsSeulement || ligne.statut !== "CONFORME");
    const enEcart = toutes.filter((ligne) => ligne.statut === "EN_ECART");
    return Promise.resolve({ semaine: filtres.semaine, du: "2026-11-23", au: "2026-11-29",
      indicateurs: { facturesControlees: new Set(toutes.map((ligne) => ligne.factureId)).size, lignesEnEcart: enEcart.length,
        montantEnEcart: enEcart.reduce((somme, ligne) => somme + Math.abs(ligne.ecart), 0) }, lignes: page(retenues, numero) });
  }

  lireCommande(numero: string): Promise<CommandeAFacturer> {
    const commande = (this.donnees.commandes ?? []).find((candidate) => candidate.numero === numero);
    return commande === undefined ? Promise.reject(new ErreurApi(404, "finance.commande.introuvable")) : Promise.resolve(commande);
  }

  saisirFacture(saisie: SaisieFacture): Promise<{ readonly id: string }> {
    if (this.donnees.refusFacture !== undefined) return Promise.reject(this.donnees.refusFacture);
    if (saisie.numero.trim() === "") return Promise.reject(invalide("numero", "finance.facture.numero-invalide"));
    this.factures.push(saisie);
    return Promise.resolve({ id: `f-${String(this.factures.length)}` });
  }

  listerDemandes(etat: EtatDemande | "", numero: number): Promise<PageControle<Demande>> {
    if (this.donnees.panneDemandes !== undefined) return Promise.reject(this.donnees.panneDemandes);
    return Promise.resolve(page((this.donnees.demandes ?? []).filter((demande) => etat === "" || demande.etat === etat), numero));
  }

  lireDemande(id: string): Promise<DetailDemande> {
    const detail = (this.donnees.details ?? []).find((candidat) => candidat.demande.id === id);
    return detail === undefined ? Promise.reject(new ErreurApi(404, "finance.demande.introuvable")) : Promise.resolve(detail);
  }

  preparerDemande(saisie: SaisieDemande): Promise<DemandeCreee> {
    if (saisie.motif.trim() === "") return Promise.reject(invalide("motif", "finance.demande.motif-invalide"));
    this.preparations.push(saisie);
    return Promise.resolve({ id: `d-${String(this.preparations.length)}`, numero: `CR-2026-${String(this.preparations.length + 1).padStart(4, "0")}`,
      nature: "CREDIT", montant: 48 });
  }

  emettre(id: string, version: number): Promise<void> {
    return this.transition({ id, acte: "emettre", version });
  }

  consignerReponse(id: string, reponse: ReponseFournisseur, version: number): Promise<void> {
    if (!reponse.acceptee && reponse.motif.trim() === "") return Promise.reject(invalide("motif", "finance.demande.motif-invalide"));
    return this.transition({ id, acte: "repondre", version, reponse });
  }

  constaterReglement(id: string, version: number): Promise<void> {
    return this.transition({ id, acte: "regler", version });
  }

  lireParametres(): Promise<ParametresControle> {
    if (this.donnees.panneParametres !== undefined) return Promise.reject(this.donnees.panneParametres);
    return Promise.resolve(this.donnees.parametres ?? { tolerancePourcentage: 1, toleranceMontant: 5, seuilDoubleControle: null, reponseDemandes: "LES_DEUX",
      version: 1 });
  }

  remplacerParametres(saisie: SaisieParametresControle, version: number): Promise<void> {
    if (this.donnees.refusParametres !== undefined) return Promise.reject(this.donnees.refusParametres);
    this.parametres.push({ saisie, version });
    return Promise.resolve();
  }

  private transition(transition: { readonly id: string; readonly acte: string; readonly version: number; readonly reponse?: ReponseFournisseur }): Promise<void> {
    if (this.donnees.refusTransition !== undefined) return Promise.reject(this.donnees.refusTransition);
    this.transitions.push(transition);
    return Promise.resolve();
  }

  exporterControle(filtres: FiltresControle): Promise<FichierTelecharge> {
    if (this.donnees.panneExport !== undefined) return Promise.reject(this.donnees.panneExport);
    this.exports.push(filtres);
    return Promise.resolve({ nom: `controle-prix-${filtres.semaine}.csv`, contenu: new Blob(["Facture"], { type: "text/csv" }) });
  }

  listerPiecesJointes(demandeId: string): Promise<readonly PieceJointe[]> {
    if (this.donnees.pannePieces !== undefined) return Promise.reject(this.donnees.pannePieces);
    return Promise.resolve([...(this.donnees.pieces?.[demandeId] ?? []), ...this.jointes.filter((jointe) => jointe.demandeId === demandeId)
      .map((jointe, rang) => ({ id: `jointe-${String(rang)}`, nom: jointe.nom, typeMedia: "application/pdf", taille: 1, empreinte: "0".repeat(64),
        deposeePar: "essai", deposeeLe: "2026-12-15T14:00:00Z" }))]);
  }

  joindrePiece(demandeId: string, fichier: File): Promise<void> {
    if (this.donnees.refusPiece !== undefined) return Promise.reject(this.donnees.refusPiece);
    this.jointes.push({ demandeId, nom: fichier.name });
    return Promise.resolve();
  }

  telechargerPiece(demandeId: string, pieceId: string): Promise<FichierTelecharge> {
    if (this.donnees.panneTelechargement !== undefined) return Promise.reject(this.donnees.panneTelechargement);
    this.telechargees.push(`${demandeId}/${pieceId}`);
    return Promise.resolve({ nom: "piece.pdf", contenu: new Blob(["%PDF-"], { type: "application/pdf" }) });
  }
}
