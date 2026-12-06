import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { EchangesGateway } from "../integration/application/port/EchangesGateway";
import type {
  AvisDetail, AvisLivraison, ConnecteurFournisseur, Echange, EnvoiBon, EtatEnvoi, FournisseurConnectable, HotesAutorises, PageListe,
  ReglageConnecteur, ResultatTirage,
} from "../integration/domaine/modele/Echanges";

const TAILLE = 10;

export const FOURNISSEUR_NORD: FournisseurConnectable = { id: "frn-nord", code: "DENREES-NORD", nom: "Denrées du nord" };
export const FOURNISSEUR_SUD: FournisseurConnectable = { id: "frn-sud", code: "DIST-SUD", nom: "Distribution du sud" };

export const CONNECTEUR_NORD: ConnecteurFournisseur = { fournisseur: FOURNISSEUR_NORD.id, fournisseurCode: FOURNISSEUR_NORD.code,
  fournisseurNom: FOURNISSEUR_NORD.nom, version: 2,
  reglage: { protocole: "rest-json", adresse: "https://api.fournisseur-fictif.example/v1", secret: "fournisseur-nord",
    capacites: ["PRIX", "BONS", "AVIS"], frequenceHeures: 24, actif: true },
  sante: { dernierSucces: "2026-12-05T13:00:00Z", dernierEchec: "2026-12-06T13:00:00Z", dernierCode: "integration.echanges.reseau",
    echecsConsecutifs: 1, ouvertJusqua: null, prochainTirage: "2026-12-07T13:00:00Z", quarantaine: 3 } };

export const ECHANGE_PRIX: Echange = { id: "ech-1", fournisseur: FOURNISSEUR_NORD.id, type: "PRIX", resultat: "SUCCES",
  le: "2026-12-05T13:00:00Z", dureeMillisecondes: 420, volume: 120, quarantaine: 3, code: null, reference: "L-0042" };
export const ECHANGE_ECHEC: Echange = { id: "ech-2", fournisseur: FOURNISSEUR_NORD.id, type: "BON", resultat: "ECHEC",
  le: "2026-12-06T13:00:00Z", dureeMillisecondes: 5000, volume: 0, quarantaine: 0, code: "integration.echanges.reseau",
  reference: "C-2026-0042" };

export const ENVOI_ABANDONNE: EnvoiBon = { id: "env-1", fournisseur: FOURNISSEUR_NORD.id, numeroCommande: "C-2026-0042",
  etat: "ABANDONNE", essais: 6, prochainEssai: null, dernierCode: "integration.echanges.reseau", envoyeLe: null };
export const ENVOI_ENVOYE: EnvoiBon = { id: "env-2", fournisseur: FOURNISSEUR_NORD.id, numeroCommande: "C-2026-0041",
  etat: "ENVOYE", essais: 1, prochainEssai: null, dernierCode: null, envoyeLe: "2026-12-04T10:00:00Z" };

export const AVIS_NORD: AvisLivraison = { id: "avis-1", numero: "ASN-0001", fournisseur: FOURNISSEUR_NORD.id,
  numeroCommande: "C-2026-0041", recuLe: "2026-12-05T08:00:00Z", lignes: 2 };
export const DETAIL_NORD: AvisDetail = { avis: AVIS_NORD, livraisonPrevue: "2026-12-08", conforme: false, ecarts: [
  { type: "QUANTITE", commandee: { code: "DN-44120", denree: "Poitrine de poulet", quantite: 3 }, annoncee: { code: "DN-44120",
    quantite: 2 }, difference: -1 },
  { type: "SUBSTITUTION", commandee: { code: "DN-20410", denree: "Riz", quantite: 1 }, annoncee: { code: "DN-90000", quantite: 1 },
    difference: 0 },
  { type: "MANQUANT", commandee: { code: "DN-30000", denree: "Lentilles", quantite: 2 }, annoncee: null, difference: null },
  { type: "NON_COMMANDE", commandee: null, annoncee: { code: "DN-77000", quantite: 1 }, difference: null }] };
export const AVIS_CONFORME: AvisLivraison = { ...AVIS_NORD, id: "avis-2", numero: "ASN-0002", numeroCommande: "C-2026-0040" };
export const DETAIL_CONFORME: AvisDetail = { avis: AVIS_CONFORME, livraisonPrevue: null, conforme: true, ecarts: [
  { type: "CONFORME", commandee: { code: "DN-44120", denree: "Poitrine de poulet", quantite: 1 }, annoncee: { code: "DN-44120",
    quantite: 1 }, difference: 0 }] };

function page<T>(elements: readonly T[], numero: number): PageListe<T> {
  return { elements: elements.slice((numero - 1) * TAILLE, numero * TAILLE), page: numero,
    totalPages: Math.max(1, Math.ceil(elements.length / TAILLE)), total: elements.length };
}

/** Contenu initial ; `panne` fait échouer les lectures. */
export interface ContenuEchanges {
  readonly connecteurs?: readonly ConnecteurFournisseur[];
  readonly hotes?: readonly string[];
  readonly panne?: Error;
}

/** Doublure en mémoire : mêmes refus que l'API (hôte non autorisé sur « adresse », 409 de version, envoi non relançable). */
export class EchangesMemoire implements EchangesGateway {
  private connecteurs: ConnecteurFournisseur[];
  private hotes: HotesAutorises;
  private envois: EnvoiBon[] = [ENVOI_ABANDONNE, ENVOI_ENVOYE];
  private readonly panne: Error | undefined;
  readonly reglages: { fournisseur: string; reglage: ReglageConnecteur; version: number }[] = [];
  readonly tirages: string[] = [];
  /** Résultat du prochain tirage ou essai. */
  prochainResultat: ResultatTirage = { type: "PRIX", resultat: "SUCCES", code: null, lignes: 120, enQuarantaine: 3 };

  constructor(contenu: ContenuEchanges = {}) {
    this.connecteurs = [...(contenu.connecteurs ?? [CONNECTEUR_NORD])];
    this.hotes = { hotes: contenu.hotes ?? ["api.fournisseur-fictif.example"], version: 1 };
    this.panne = contenu.panne;
  }

  private verifier(): void {
    if (this.panne !== undefined) throw this.panne;
  }

  listerProtocoles(): Promise<readonly string[]> {
    return Promise.resolve(["demonstration", "rest-json"]);
  }

  listerFournisseurs(): Promise<readonly FournisseurConnectable[]> {
    return Promise.resolve([FOURNISSEUR_NORD, FOURNISSEUR_SUD]);
  }

  lireHotes(): Promise<HotesAutorises> {
    this.verifier();
    return Promise.resolve(this.hotes);
  }

  definirHotes(hotes: readonly string[], version: number): Promise<HotesAutorises> {
    if (hotes.length > 20) {
      return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ: "hotes", code: "integration.echanges.hotes-trop-nombreux" }]));
    }
    if (version !== this.hotes.version) {
      return Promise.reject(new ErreurApi(409, "commun.conflit.modification-concurrente", [], { auteur: "Paul Tremblay",
        modifieLe: "2026-12-06T12:00:00Z" }));
    }
    this.hotes = { hotes, version: version + 1 };
    return Promise.resolve(this.hotes);
  }

  listerConnecteurs(numero: number): Promise<PageListe<ConnecteurFournisseur>> {
    this.verifier();
    return Promise.resolve(page(this.connecteurs, numero));
  }

  reglerConnecteur(fournisseur: string, reglage: ReglageConnecteur, version: number): Promise<ConnecteurFournisseur> {
    const hote = reglage.adresse === null ? null : new URL(reglage.adresse).hostname;
    if (hote !== null && !this.hotes.hotes.includes(hote)) {
      return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ: "adresse", code: "integration.echanges.hote-non-autorise" }]));
    }
    this.reglages.push({ fournisseur, reglage, version });
    const existant = this.connecteurs.find((connecteur) => connecteur.fournisseur === fournisseur);
    const nom = [FOURNISSEUR_NORD, FOURNISSEUR_SUD].find((candidat) => candidat.id === fournisseur);
    const regle: ConnecteurFournisseur = { ...(existant ?? CONNECTEUR_NORD), fournisseur, fournisseurNom: nom?.nom ?? fournisseur,
      fournisseurCode: nom?.code ?? fournisseur, reglage, version: version + 1 };
    this.connecteurs = [...this.connecteurs.filter((connecteur) => connecteur.fournisseur !== fournisseur), regle];
    return Promise.resolve(regle);
  }

  tirerPrix(fournisseur: string): Promise<ResultatTirage> {
    this.tirages.push(fournisseur);
    return Promise.resolve(this.prochainResultat);
  }

  tester(fournisseur: string): Promise<ResultatTirage> {
    this.tirages.push(`test:${fournisseur}`);
    return Promise.resolve({ ...this.prochainResultat, type: "TEST", lignes: null, enQuarantaine: null });
  }

  listerEchanges(fournisseur: string, numero: number): Promise<PageListe<Echange>> {
    this.verifier();
    return Promise.resolve(page([ECHANGE_ECHEC, ECHANGE_PRIX].filter((echange) => fournisseur === "" || echange.fournisseur === fournisseur), numero));
  }

  listerEnvois(etat: EtatEnvoi | "", numero: number): Promise<PageListe<EnvoiBon>> {
    this.verifier();
    return Promise.resolve(page(this.envois.filter((envoi) => etat === "" || envoi.etat === etat), numero));
  }

  relancerEnvoi(id: string): Promise<void> {
    const envoi = this.envois.find((candidat) => candidat.id === id);
    if (envoi?.etat !== "ABANDONNE") return Promise.reject(new ErreurApi(409, "integration.echanges.envoi-non-relancable"));
    this.envois = this.envois.map((candidat) => candidat.id === id
      ? { ...candidat, etat: "EN_ATTENTE", essais: 0, prochainEssai: "2026-12-06T14:00:00Z" } : candidat);
    return Promise.resolve();
  }

  listerAvis(numeroCommande: string, numero: number): Promise<PageListe<AvisLivraison>> {
    this.verifier();
    return Promise.resolve(page([AVIS_NORD, AVIS_CONFORME].filter((avis) => numeroCommande === "" || avis.numeroCommande === numeroCommande), numero));
  }

  lireAvis(id: string): Promise<AvisDetail> {
    const detail = [DETAIL_NORD, DETAIL_CONFORME].find((candidat) => candidat.avis.id === id);
    return detail === undefined ? Promise.reject(new ErreurApi(404, "integration.echanges.avis-introuvable")) : Promise.resolve(detail);
  }
}
