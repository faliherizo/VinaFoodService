import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { CoutGateway } from "../cout/application/port/CoutGateway";
import type {
  Bornes, CoutRecette, FiltresCout, FournisseurSite, PageListe, ReferencesCout, SaisieBornes, Site,
} from "../cout/domaine/modele/Cout";
import { montantSaisi } from "../cout/domaine/regle/montants";

const INVALIDE = "commun.validation.invalide";
const TAILLE = 20;
const MAXIMUM = 10_000;

/**
 * Contenu de la doublure : `couts` répond pour tout site et toute date ; `fournisseurs` vide reproduit un site qu'aucun contrat ne
 * dessert ; `panne` fait échouer la lecture des coûts.
 */
export interface ContenuCout {
  readonly sites?: readonly Site[];
  readonly references?: ReferencesCout;
  readonly fournisseurs?: readonly FournisseurSite[];
  readonly couts?: readonly CoutRecette[];
  readonly bornes?: readonly Bornes[];
  readonly panne?: Error;
}

/** Une borne valide : positive, au plus 10 000, au cent (mêmes règles que le domaine). */
function estBorneValide(valeur: number | null): valeur is number {
  return valeur !== null && valeur > 0 && valeur <= MAXIMUM && Math.round(valeur * 100) === valeur * 100;
}

/** Erreurs par champ, comme le domaine : chaque borne invalide sur son champ, l'ordre sur la borne haute. */
function erreursBornes(basse: number | null, haute: number | null): readonly { champ: string; code: string }[] {
  const invalides = [
    ...(estBorneValide(basse) ? [] : [{ champ: "borneBasse", code: "cout.bornes.borne-invalide" }]),
    ...(estBorneValide(haute) ? [] : [{ champ: "borneHaute", code: "cout.bornes.borne-invalide" }]),
  ];
  return invalides.length > 0 ? invalides : [{ champ: "borneHaute", code: "cout.bornes.ordre" }];
}

/** Doublure en mémoire : mêmes refus que l'API (400 par champ, 409 sur une version dépassée). */
type ContenuComplet = Required<Omit<ContenuCout, "panne">> & Pick<ContenuCout, "panne">;

const VIDE: ContenuComplet = { sites: [], references: { typesPlat: [], unites: [] }, fournisseurs: [], couts: [], bornes: [] };

export class CoutMemoire implements CoutGateway {
  private readonly contenu: ContenuComplet;
  private bornes: Bornes[];
  /** Filtres demandés au calcul, dans l'ordre (« Recalculer » relit). */
  readonly demandes: FiltresCout[] = [];

  constructor(contenu: ContenuCout = {}) {
    this.contenu = { ...VIDE, ...contenu };
    this.bornes = [...this.contenu.bornes];
  }

  listerSites(): Promise<readonly Site[]> {
    return Promise.resolve([...this.contenu.sites]);
  }

  lireReferences(): Promise<ReferencesCout> {
    return Promise.resolve(this.contenu.references);
  }

  listerFournisseurs(): Promise<readonly FournisseurSite[]> {
    return Promise.resolve([...this.contenu.fournisseurs]);
  }

  listerCouts(filtres: FiltresCout, page: number): Promise<PageListe<CoutRecette>> {
    this.demandes.push(filtres);
    if (this.contenu.panne !== undefined) return Promise.reject(this.contenu.panne);
    const retenus = this.contenu.couts.filter((cout) => filtres.typePlatId === "" || cout.typePlatId === filtres.typePlatId);
    return Promise.resolve({ elements: retenus.slice((page - 1) * TAILLE, page * TAILLE), page,
      totalPages: Math.max(1, Math.ceil(retenus.length / TAILLE)) });
  }

  listerBornes(): Promise<readonly Bornes[]> {
    return Promise.resolve([...this.bornes]);
  }

  remplacerBornes(typePlatId: string, saisie: SaisieBornes, version: number): Promise<void> {
    const courante = this.bornes.find((borne) => borne.typePlatId === typePlatId);
    if ((courante?.version ?? 0) !== version) {
      return Promise.reject(new ErreurApi(409, "commun.conflit.modification-concurrente", [], { auteur: "Autre personne", modifieLe: "2026-12-04T15:00:00Z" }));
    }
    const basse = montantSaisi(saisie.borneBasse);
    const haute = montantSaisi(saisie.borneHaute);
    if (!estBorneValide(basse) || !estBorneValide(haute) || basse >= haute) {
      return Promise.reject(new ErreurApi(400, INVALIDE, erreursBornes(basse, haute)));
    }
    this.bornes = [...this.bornes.filter((borne) => borne.typePlatId !== typePlatId),
      { typePlatId, borneBasse: basse, borneHaute: haute, devise: courante?.devise ?? "CAD", version: version + 1 }];
    return Promise.resolve();
  }
}
