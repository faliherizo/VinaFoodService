import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { NutritionGateway } from "../recette/application/port/NutritionGateway";
import type { NutritionVersion, ParametresNutrition } from "../recette/domaine/modele/Nutrition";
import type { Substitutions } from "../recette/domaine/modele/Recette";
import { G, TOFU } from "./RecetteMemoire";

const NORMES = { arrondi: "SANTE_CANADA", valeursQuotidiennes: "SANTE_CANADA" } as const;

/** Poulet à la crème, 10 portions : énergie complète, protéines partielles (lait sans protéines déclarées), farine sans valeurs. */
export const NUTRITION_POULET: NutritionVersion = { uniteMasseDesignee: true, portionsBase: 10, ...NORMES,
  nutriments: [
    { nutriment: "ENERGIE", unite: "KCAL", parPortion: 206, arrondie: 210, pourcentageValeurQuotidienne: null, estComplet: true,
      denreesManquantes: [] },
    { nutriment: "PROTEINES", unite: "G", parPortion: 33.75, arrondie: 34, pourcentageValeurQuotidienne: null, estComplet: false,
      denreesManquantes: ["Lait 2 %", "Farine tout usage"] },
    { nutriment: "CALCIUM", unite: "MG", parPortion: 60, arrondie: 60, pourcentageValeurQuotidienne: 5, estComplet: false,
      denreesManquantes: ["Poitrine de poulet désossée"] }],
  exclus: [{ rang: 3, nom: "Farine tout usage", cause: "VALEURS_ABSENTES" }] };

/** Variante au tofu : l'énergie suit la protéine choisie. */
export const NUTRITION_TOFU: NutritionVersion = { ...NUTRITION_POULET,
  nutriments: [{ nutriment: "ENERGIE", unite: "KCAL", parPortion: 198.8, arrondie: 200, pourcentageValeurQuotidienne: null,
    estComplet: true, denreesManquantes: [] }],
  exclus: [{ rang: 2, nom: "Lait 2 %", cause: "MASSE_INCONNUE" }] };

/** Unité désignée, mais aucun ingrédient pesable ne déclare de valeurs. */
export const NUTRITION_VIDE: NutritionVersion = { ...NUTRITION_POULET, nutriments: [], exclus: [] };

interface Contenu {
  /** Unité « gramme » désignée au départ ; absente : aucune. */
  readonly uniteMasseId?: string;
  readonly nutrition?: NutritionVersion;
  readonly panne?: Error;
  /** Panne de la seule lecture des paramètres (modale de désignation). */
  readonly panneParametres?: Error;
}

/** Doublure en mémoire : mêmes refus que l'API (409 sur une version dépassée, 400 sur une unité inconnue). */
export class NutritionMemoire implements NutritionGateway {
  private parametres: ParametresNutrition;
  /** Simule une désignation d'une autre personne entre la lecture et l'écriture (ADR 0040). */
  conflit = false;
  readonly lectures: { readonly id: string; readonly numero: number; readonly substitutions: Substitutions }[] = [];
  readonly designations: { readonly uniteMasseId: string; readonly version: number }[] = [];

  constructor(private readonly contenu: Contenu = { uniteMasseId: G.id }) {
    this.parametres = contenu.uniteMasseId === undefined ? { uniteMasseId: null, version: 0 } : { uniteMasseId: contenu.uniteMasseId, version: 1 };
  }

  lireParametres(): Promise<ParametresNutrition> {
    const panne = this.contenu.panneParametres ?? this.contenu.panne;
    return panne === undefined ? Promise.resolve(this.parametres) : Promise.reject(panne);
  }

  designerUniteMasse(uniteMasseId: string, version: number): Promise<void> {
    this.designations.push({ uniteMasseId, version });
    if (this.conflit || version !== this.parametres.version) {
      this.conflit = false;
      return Promise.reject(new ErreurApi(409, "commun.conflit.modification-concurrente", [], { auteur: "Julie Gagnon", modifieLe: "2026-12-04T15:00:00Z" }));
    }
    this.parametres = { uniteMasseId, version: version + 1 };
    return Promise.resolve();
  }

  lireNutrition(id: string, numero: number, substitutions: Substitutions): Promise<NutritionVersion> {
    this.lectures.push({ id, numero, substitutions });
    if (this.contenu.panne !== undefined) return Promise.reject(this.contenu.panne);
    if (this.parametres.uniteMasseId === null) return Promise.resolve({ ...NUTRITION_POULET, uniteMasseDesignee: false, nutriments: [], exclus: [] });
    if (Object.values(substitutions).includes(TOFU.id)) return Promise.resolve(NUTRITION_TOFU);
    return Promise.resolve(this.contenu.nutrition ?? NUTRITION_POULET);
  }
}
