import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { CoutRecetteGateway } from "../recette/application/port/CoutRecetteGateway";
import type { CoutRecette, CoutVersion, DemandeCoutVersion, LigneCoutRecette, SiteCout } from "../recette/domaine/modele/Cout";
import { DINDE, POUDING, POULET_A_LA_CREME, SAUTE, TOFU } from "./RecetteMemoire";

export const CAMP_NORD: SiteCout = { id: "s-nord", code: "NORD", nom: "Camp Nord" };
export const CAMP_SUD: SiteCout = { id: "s-sud", code: "SUD", nom: "Camp Sud" };

function ligne(rang: number, denree: string, cout: number | null, fournisseur: string | null = null): LigneCoutRecette {
  return { rang, denree, cout, cause: cout === null ? "SANS_PRIX" : null, fournisseur: cout === null ? null : fournisseur ?? "Distribution Nord" };
}

/** Poulet à la crème au Camp Nord, 10 portions : complet, neutre. */
export const COUT_POULET: CoutRecette = { recetteId: POULET_A_LA_CREME.id, portions: 10, cout: 7.87, coutParPortion: 0.79, estPartiel: false,
  devise: "CAD", intervalle: "NEUTRE", lignes: [ligne(1, "Poitrine de poulet désossée", 5.4), ligne(2, "Lait 2 %", 1.25, "Laiterie Boréale"),
    ligne(3, "Farine tout usage", 1.22)] };

/** Pouding : les biscuits n'ont aucune offre au site, le coût est partiel. */
export const COUT_POUDING: CoutRecette = { recetteId: POUDING.id, portions: 12, cout: 0, coutParPortion: 0, estPartiel: true, devise: "CAD",
  intervalle: null, lignes: [ligne(1, "Biscuits à l'avoine", null)] };

/** Gabarit du sauté tel que prévu (poulet). */
export const COUT_SAUTE: CoutRecette = { recetteId: SAUTE.id, portions: 10, cout: 6.15, coutParPortion: 0.62, estPartiel: false, devise: "CAD",
  intervalle: "NEUTRE", lignes: [ligne(1, "Poitrine de poulet désossée", 5.4), ligne(2, "Lait 2 %", 0.75, "Laiterie Boréale")] };

/** Variante au tofu : moins chère. */
export const COUT_SAUTE_TOFU: CoutRecette = { ...COUT_SAUTE, cout: 4.95, coutParPortion: 0.5, intervalle: "MOINS_CHER",
  lignes: [ligne(1, "Tofu ferme", 4.2), ligne(2, "Lait 2 %", 0.75, "Laiterie Boréale")] };

/** Variante à la dinde : aucune offre de dinde, le coût est un minimum. */
export const COUT_SAUTE_DINDE: CoutRecette = { ...COUT_SAUTE, cout: 0.75, coutParPortion: 0.08, estPartiel: true, intervalle: null,
  lignes: [ligne(1, "Dinde hachée", null), ligne(2, "Lait 2 %", 0.75, "Laiterie Boréale")] };

/** Poulet au site d'un type de plat sans bornes : complet, sans intervalle ; denrée et fournisseur inconnus du bottin. */
export const COUT_POULET_SANS_BORNES: CoutRecette = { ...COUT_POULET, intervalle: null,
  lignes: [{ rang: 1, denree: null, cout: 7.87, cause: null, fournisseur: null }] };

/** Pouding dont la seule ligne, d'une denrée inconnue, n'est pas chiffrée sans cause publiée. */
export const COUT_POUDING_SANS_CAUSE: CoutRecette = { ...COUT_POUDING,
  lignes: [{ rang: 1, denree: null, cout: null, cause: null, fournisseur: null }] };

interface Contenu {
  readonly sites?: readonly SiteCout[];
  /** Coûts connus au Camp Nord, à la place du poulet et du pouding de référence. */
  readonly couts?: readonly CoutRecette[];
  /** Devise de tenue du tenant (VF-44). */
  readonly devise?: string;
  /** Panne de la lecture des sites : sans site, aucun coût n'est demandé. */
  readonly panne?: Error;
}

function variante(demande: DemandeCoutVersion): CoutRecette {
  const choix = demande.substitutions[1];
  if (choix === TOFU.id) return COUT_SAUTE_TOFU;
  return choix === DINDE.id ? COUT_SAUTE_DINDE : COUT_SAUTE;
}

/** Doublure en mémoire du coût vu du bottin : coûts connus au Camp Nord seulement ; mêmes refus que l'API (404 hors site). */
export class CoutRecetteMemoire implements CoutRecetteGateway {
  readonly lecturesBottin: { readonly siteId: string; readonly recetteIds: readonly string[] }[] = [];
  readonly lecturesVersion: { readonly id: string; readonly numero: number; readonly demande: DemandeCoutVersion }[] = [];

  constructor(private readonly contenu: Contenu = {}) {}

  listerSites(): Promise<readonly SiteCout[]> {
    return this.contenu.panne === undefined ? Promise.resolve(this.contenu.sites ?? [CAMP_NORD, CAMP_SUD]) : Promise.reject(this.contenu.panne);
  }

  lireCoutsBottin(siteId: string, recetteIds: readonly string[]): Promise<readonly CoutRecette[]> {
    this.lecturesBottin.push({ siteId, recetteIds });
    if (siteId !== CAMP_NORD.id) return Promise.reject(new ErreurApi(404, "cout.site.introuvable"));
    return Promise.resolve([...this.connus(), COUT_SAUTE].filter((cout) => recetteIds.includes(cout.recetteId)).map((cout) => this.enDevise(cout)));
  }

  lireCoutVersion(id: string, numero: number, demande: DemandeCoutVersion): Promise<CoutVersion> {
    this.lecturesVersion.push({ id, numero, demande });
    if (demande.siteId !== CAMP_NORD.id) return Promise.reject(new ErreurApi(404, "cout.site.introuvable"));
    const cout = id === SAUTE.id ? variante(demande) : this.connus().find((candidat) => candidat.recetteId === id);
    if (cout === undefined) return Promise.reject(new ErreurApi(404, "cout.recette.introuvable"));
    const portions = demande.portions ?? cout.portions;
    return Promise.resolve({ cout: this.enDevise(cout), lotPortions: portions, lotCout: Math.round(cout.cout * portions / cout.portions * 100) / 100 });
  }

  private connus(): readonly CoutRecette[] {
    return this.contenu.couts ?? [COUT_POULET, COUT_POUDING];
  }

  private enDevise(cout: CoutRecette): CoutRecette {
    return { ...cout, devise: this.contenu.devise ?? cout.devise };
  }
}
