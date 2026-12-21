import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { FichierTelecharge } from "../commun/domaine/modele/FichierTelecharge";
import type { RepriseGateway } from "../integration/application/port/RepriseGateway";
import type { LigneLot, LotReprise, NouveauLot, PageListe, StatutLigne, TypeReprise } from "../integration/domaine/modele/Reprise";

const TAILLE = 10;

export const TYPE_DENREES: TypeReprise = { type: "denrees", cleNaturelle: "code", accepteDateOuverture: false, colonnes: [
  { nomFr: "code", nomEn: "code", obligatoire: true }, { nomFr: "nom", nomEn: "name", obligatoire: true },
  { nomFr: "categorie", nomEn: "category", obligatoire: true }, { nomFr: "unite_principale", nomEn: "main_unit", obligatoire: true }] };
export const TYPE_RECETTES: TypeReprise = { type: "recettes", cleNaturelle: "recette", accepteDateOuverture: false, colonnes: [
  { nomFr: "recette", nomEn: "recipe", obligatoire: true }, { nomFr: "etape", nomEn: "step", obligatoire: false }] };

export const TYPE_OUVERTURE: TypeReprise = { type: "inventaire-ouverture", cleNaturelle: "site+denree+numero_lot",
  accepteDateOuverture: true, colonnes: [{ nomFr: "site", nomEn: "site", obligatoire: true },
    { nomFr: "denree", nomEn: "food_item", obligatoire: true }] };

export const LOT_AVEC_ERREURS: LotReprise = { id: "lot-12", numero: 12, type: "denrees", activer: false, dateOuverture: null, etat: "VALIDE_AVEC_ERREURS",
  lignes: { total: 2, aAppliquer: 1, inchangees: 0, appliquees: 0, rejetees: 1 }, deposeLe: "2026-12-03T15:00:00Z", appliqueLe: null,
  applications: 0, version: 0 };
export const LOT_APPLIQUE: LotReprise = { id: "lot-11", numero: 11, type: "recettes", activer: true, dateOuverture: null, etat: "APPLIQUE",
  lignes: { total: 3, aAppliquer: 0, inchangees: 1, appliquees: 2, rejetees: 0 }, deposeLe: "2026-12-01T15:00:00Z",
  appliqueLe: "2026-12-01T16:00:00Z", applications: 1, version: 1 };

export const LIGNE_A_APPLIQUER: LigneLot = { numero: 2, statut: "A_APPLIQUER", cle: "REP-0001", erreurs: [] };
export const LIGNE_REJETEE: LigneLot = { numero: 3, statut: "REJETEE", cle: "REP-0002",
  erreurs: [{ colonne: "unite_principale", code: "catalogue.denree.unite-inconnue" }, { colonne: null, code: "integration.reprise.doublon" }] };

/** Contenu initial ; `panne` fait échouer la lecture des types et des lots. */
export interface ContenuReprise {
  readonly types?: readonly TypeReprise[];
  readonly lots?: readonly LotReprise[];
  readonly lignes?: Readonly<Record<string, readonly LigneLot[]>>;
  readonly panne?: Error;
}

function page<T>(elements: readonly T[], numero: number): PageListe<T> {
  return { elements: elements.slice((numero - 1) * TAILLE, numero * TAILLE), page: numero,
    totalPages: Math.max(1, Math.ceil(elements.length / TAILLE)), total: elements.length };
}

function fichier(nom: string, texte: string): FichierTelecharge {
  return { nom, contenu: new Blob([texte], { type: "text/csv" }) };
}

/** Doublure en mémoire : mêmes refus que l'API (400 sur le type ou le fichier, 404, 409 de version). */
export class RepriseMemoire implements RepriseGateway {
  private readonly types: readonly TypeReprise[];
  private lots: LotReprise[];
  private readonly lignes: Record<string, readonly LigneLot[]>;
  private readonly panne: Error | undefined;
  /** Simule une application par une autre personne entre la lecture et l'écriture (ADR 0040). */
  conflit = false;
  /** Lot rendu par le prochain dépôt ; un fichier vide est refusé sur « fichier ». */
  prochainDepot: LotReprise = { ...LOT_AVEC_ERREURS, id: "lot-13", numero: 13 };
  readonly depots: NouveauLot[] = [];
  readonly applications: { id: string; version: number }[] = [];

  constructor(contenu: ContenuReprise = {}) {
    this.types = contenu.types ?? [TYPE_DENREES, TYPE_RECETTES];
    this.lots = [...(contenu.lots ?? [LOT_AVEC_ERREURS, LOT_APPLIQUE])];
    this.lignes = { [LOT_AVEC_ERREURS.id]: [LIGNE_A_APPLIQUER, LIGNE_REJETEE], ...contenu.lignes };
    this.panne = contenu.panne;
  }

  listerTypes(): Promise<readonly TypeReprise[]> {
    return this.panne === undefined ? Promise.resolve(this.types) : Promise.reject(this.panne);
  }

  telechargerGabarit(type: string): Promise<FichierTelecharge> {
    return Promise.resolve(fichier(`gabarit-${type}.csv`, "code;nom"));
  }

  listerLots(numero: number): Promise<PageListe<LotReprise>> {
    return this.panne === undefined ? Promise.resolve(page(this.lots, numero)) : Promise.reject(this.panne);
  }

  lireLot(id: string): Promise<LotReprise> {
    const lot = this.lots.find((candidat) => candidat.id === id);
    return lot === undefined ? Promise.reject(new ErreurApi(404, "integration.reprise.lot-introuvable")) : Promise.resolve(lot);
  }

  listerLignes(id: string, statut: StatutLigne | "", numero: number): Promise<PageListe<LigneLot>> {
    const lignes = (this.lignes[id] ?? []).filter((ligne) => statut === "" || ligne.statut === statut);
    return Promise.resolve(page(lignes, numero));
  }

  async deposerLot(nouveau: NouveauLot): Promise<LotReprise> {
    if ((await nouveau.fichier.text()) === "") {
      throw new ErreurApi(400, "commun.validation.invalide", [{ champ: "fichier", code: "integration.fichier.vide" }]);
    }
    this.depots.push(nouveau);
    const lot = { ...this.prochainDepot, type: nouveau.type, activer: nouveau.activer,
      dateOuverture: nouveau.dateOuverture === "" ? null : nouveau.dateOuverture };
    this.lots = [lot, ...this.lots];
    return lot;
  }

  appliquerLot(id: string, version: number): Promise<LotReprise> {
    if (this.conflit) {
      return Promise.reject(new ErreurApi(409, "commun.conflit.modification-concurrente", [], { auteur: "Paul Tremblay", modifieLe: "2026-12-03T16:00:00Z" }));
    }
    this.applications.push({ id, version });
    const lot = this.lots.find((candidat) => candidat.id === id);
    if (lot === undefined) return Promise.reject(new ErreurApi(404, "integration.reprise.lot-introuvable"));
    const applique: LotReprise = { ...lot, etat: "APPLIQUE", applications: lot.applications + 1, version: lot.version + 1,
      appliqueLe: "2026-12-04T10:00:00Z", lignes: { ...lot.lignes, aAppliquer: 0, appliquees: lot.lignes.appliquees + lot.lignes.aAppliquer } };
    this.lots = this.lots.map((candidat) => (candidat.id === id ? applique : candidat));
    return Promise.resolve(applique);
  }

  telechargerRapport(id: string): Promise<FichierTelecharge> {
    const lot = this.lots.find((candidat) => candidat.id === id);
    return Promise.resolve(fichier(`rapport-L-${String(lot?.numero ?? 0).padStart(4, "0")}.csv`, "Ligne;Statut"));
  }
}
