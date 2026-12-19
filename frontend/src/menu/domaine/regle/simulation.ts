import { formaterDateCivile, formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import type { Cycle } from "../modele/Cycle";
import type { FacteurRecommandation } from "../modele/Recommandation";
import type { IndicateurSimule, ModeVariation, NatureVariation, SaisieVariation, Simulation } from "../modele/Simulation";

/** Variations au plus par scénario (ADR 0151). */
export const VARIATIONS_MAXIMUM = 10;
/** Scénarios comparés côte à côte : au moins deux, au plus trois. */
export const COMPARAISON_MINIMUM = 2;
export const COMPARAISON_MAXIMUM = 3;
/** Horizon proposé par défaut, en jours (le serveur en admet de 1 à 28). */
export const HORIZON_SIMULATION_PAR_DEFAUT = "7";

const MONETAIRES: ReadonlySet<string> = new Set(["COUT_TOTAL", "COUT_PAR_COUVERT", "ACHATS_VALEUR", "PERTES_VALEUR"]);
const DECIMALES: Readonly<Record<string, number>> = { COUVERTS: 0, PORTIONS: 1, PERTES_PORTIONS: 1 };

/** Variation vierge de cette nature : présences en absolu, valeurs vides. */
export function variationVierge(cle: string, nature: NatureVariation): SaisieVariation {
  return { cle, nature, mode: "ABSOLU", valeur: "", contingentId: "", remplaceId: "", proposeId: "", denreeId: "", metsId: "" };
}

/** La même variation, d'une autre nature : seules les valeurs saisies communes sont gardées. */
export function changerNature(variation: SaisieVariation, nature: NatureVariation): SaisieVariation {
  return { ...variationVierge(variation.cle, nature), valeur: variation.valeur };
}

export function changerMode(variation: SaisieVariation, mode: ModeVariation): SaisieVariation {
  return { ...variation, mode };
}

/** Un indicateur en dollars (absent de la réponse sans permission de lire les coûts). */
export function estMonetaire(code: string): boolean {
  return MONETAIRES.has(code);
}

/** Décimales affichées d'un indicateur : 0 pour les couverts, 1 pour les portions, 2 pour les montants. */
export function decimalesDe(code: string): number {
  return DECIMALES[code] ?? 2;
}

/** Sens d'un écart, écrit en toutes lettres pour ne pas dépendre de la couleur (WCAG 1.4.1). */
export function sensEcart(ecart: number): "hausse" | "baisse" | "stable" {
  if (ecart > 0) return "hausse";
  if (ecart < 0) return "baisse";
  return "stable";
}

/** Coche ou décoche un scénario à comparer ; au-delà de trois, la sélection ne change pas. */
export function basculerSelection(selection: readonly string[], id: string): readonly string[] {
  if (selection.includes(id)) return selection.filter((choisi) => choisi !== id);
  return selection.length >= COMPARAISON_MAXIMUM ? selection : [...selection, id];
}

export function estComparable(selection: readonly string[]): boolean {
  return selection.length >= COMPARAISON_MINIMUM && selection.length <= COMPARAISON_MAXIMUM;
}

/**
 * Un scénario enregistré peut s'appliquer au cycle s'il remplace au moins un mets et que le cycle est modifiable ; seuls ses
 * remplacements s'appliquent (ADR 0151).
 */
export function estApplicable(simulation: Simulation): boolean {
  return simulation.scenario !== null && simulation.modifiable && simulation.variations.some((variation) => variation.nature === "remplacement");
}

/** Ce qu'il faut pour appliquer un scénario relu : son cycle, son identifiant, son nom et la version lue du cycle. */
export interface ApplicationScenario {
  readonly cycleId: string;
  readonly scenarioId: string;
  readonly nom: string;
  readonly version: number;
}

/** L'application possible du scénario relu, ou `null` s'il ne s'applique pas (voir `estApplicable`). */
export function applicationDe(simulation: Simulation): ApplicationScenario | null {
  if (simulation.scenario === null || !estApplicable(simulation)) return null;
  return { cycleId: simulation.cycleId, scenarioId: simulation.scenario.id, nom: simulation.scenario.nom, version: simulation.version };
}

/**
 * Un indicateur de la simulation ; un indicateur que le serveur n'a pas publié pour ce scénario (impossible dans une comparaison,
 * où tous partagent les mêmes permissions) vaut zéro, sans écart.
 */
export function indicateurDe(simulation: Simulation, code: string): IndicateurSimule {
  return simulation.indicateurs.find((indicateur) => indicateur.code === code) ?? { code, reference: 0, scenario: 0, ecart: 0, effets: [] };
}

/** Nom du scénario relu ; vide pour une simulation libre. */
export function nomDuScenario(simulation: Simulation): string {
  return simulation.scenario?.nom ?? "";
}

/** Mets servis dans le cycle, une fois chacun, par ordre alphabétique. */
export function metsDuCycle(cycle: Cycle | undefined): readonly { readonly id: string; readonly nom: string }[] {
  const mets = new Map<string, string>();
  (cycle?.repas ?? []).forEach((repas) => repas.choix.forEach((choix) => mets.set(choix.id, choix.nom ?? choix.id)));
  return [...mets.entries()].map(([id, nom]) => ({ id, nom })).sort((a, b) => a.nom.localeCompare(b.nom, "fr-CA"));
}

/** Texte d'un facteur de simulation : clé `menu.simulation.facteurs.<code>`, valeur lisible ; un code de valeur se traduit à part. */
export interface TexteFacteurSimulation {
  readonly cle: string;
  readonly valeur: string;
  /** La valeur est un code stable (stratégie, répartition) à traduire par `menu.simulation.valeursFacteur.<valeur>`. */
  readonly estCode: boolean;
}

const FACTEURS_CODE: ReadonlySet<string> = new Set(["repartition", "strategiePrevision"]);

export function texteFacteurSimulation(facteur: FacteurRecommandation, langue: string): TexteFacteurSimulation {
  const cle = `menu.simulation.facteurs.${facteur.code}`;
  if (FACTEURS_CODE.has(facteur.code)) return { cle, valeur: facteur.valeur, estCode: true };
  if (facteur.code === "datePrix") return { cle, valeur: formaterDateCivile(facteur.valeur, langue), estCode: false };
  const nombre = Number(facteur.valeur);
  if (facteur.valeur.trim() === "" || !Number.isFinite(nombre)) return { cle, valeur: facteur.valeur, estCode: false };
  if (facteur.code === "tauxPertesSite") {
    return { cle, valeur: new Intl.NumberFormat(langue, { style: "percent", maximumFractionDigits: 2 }).format(nombre), estCode: false };
  }
  return { cle, valeur: formaterNombre(nombre, langue), estCode: false };
}

/** Valeur d'un indicateur selon la langue : montant en dollars canadiens, sinon nombre à ses décimales. */
export function formaterIndicateur(code: string, valeur: number, langue: string): string {
  const decimales = decimalesDe(code);
  const options: Intl.NumberFormatOptions = estMonetaire(code) ? { style: "currency", currency: "CAD" }
    : { minimumFractionDigits: decimales, maximumFractionDigits: decimales };
  return new Intl.NumberFormat(langue, options).format(valeur);
}

/** Écart signé (« +16,00 $ », « −2 ») ; zéro sans signe. */
export function formaterEcart(code: string, ecart: number, langue: string): string {
  const texte = formaterIndicateur(code, Math.abs(ecart), langue);
  if (ecart > 0) return `+${texte}`;
  return ecart < 0 ? `\u2212${texte}` : texte;
}
