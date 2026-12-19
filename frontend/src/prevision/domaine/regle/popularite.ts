import { formaterDateCivile, formaterListe } from "../../../commun/domaine/regle/formatsLocaux";
import type { FacteurPopularite, SourcePopularite } from "../modele/Popularite";
import type { TypePrevision } from "../modele/Prevision";
import { libelleType } from "./prevision";

/** Stratégies de popularité offertes par le logiciel (ADR 0104) : des codes, jamais des données du tenant. */
export const STRATEGIES_POPULARITE: readonly string[] = ["parts-observees"];

/** Texte d'un facteur : clé de traduction et ses valeurs déjà formatées selon la langue. */
export interface TexteFacteur {
  readonly cle: string;
  readonly valeurs: Readonly<Record<string, string>>;
}

/** Pourcentage à une décimale au plus, selon la langue (« 61,8 % », « 61.8% »). */
export function formaterPourcentage(valeur: number, langue: string): string {
  return new Intl.NumberFormat(langue, { style: "percent", maximumFractionDigits: 1 }).format(valeur / 100);
}

/** Jour d'une année sans année (« MM-JJ ») selon la langue : « 23 octobre » ; lu sur une année bissextile (29 février admis). */
export function formaterJourDeLAnnee(moisJour: string, langue: string): string {
  return new Intl.DateTimeFormat(langue, { month: "long", day: "numeric", timeZone: "UTC" })
    .format(new Date(`2000-${moisJour}T00:00:00Z`));
}

/** Clé stable d'une configuration de types de plat (ordre indifférent). */
export function cleConfiguration(typesPlat: readonly string[]): string {
  return [...typesPlat].sort().join(",");
}

/** Libellés des types de plat d'une configuration, joints selon la langue. */
export function libelleConfiguration(typesPlat: readonly string[], types: readonly TypePrevision[], langue: string): string {
  return formaterListe(typesPlat.map((id) => libelleType(types, id, langue)), langue);
}

function periode(facteur: FacteurPopularite, formater: (valeur: string) => string): Readonly<Record<string, string>> {
  const formate = (valeur: string | undefined) => (valeur === undefined || valeur === "" ? "" : formater(valeur));
  return { debut: formate(facteur.valeurs[0]), fin: formate(facteur.valeurs[1]) };
}

type Valeurs = (facteur: FacteurPopularite, types: readonly TypePrevision[], langue: string) => Readonly<Record<string, string>>;

const enumeration: Valeurs = (facteur, _types, langue) => ({ valeur: formaterListe(facteur.valeurs, langue) });
const premiere: Valeurs = (facteur) => ({ valeur: facteur.valeurs[0] ?? "" });

/** Valeurs de chaque source : types de plat nommés, jours de l'année et dates selon la langue, listes énumérées. */
const VALEURS: Readonly<Record<SourcePopularite, Valeurs>> = {
  AUTRES_CHOIX: (facteur, types, langue) => ({ valeur: libelleConfiguration(facteur.valeurs, types, langue) }),
  SAISON: (facteur, _types, langue) => periode(facteur, (valeur) => formaterJourDeLAnnee(valeur, langue)),
  HISTORIQUE: (facteur, _types, langue) => periode(facteur, (valeur) => formaterDateCivile(valeur, langue)),
  CONTINGENT: enumeration,
  CEDULE: enumeration,
  SITE: premiere,
  OBSERVATIONS: premiere,
  EXCLUSIONS: premiere,
};

/** Sources dont une liste vide, retenue, se dit « aucun » (aucun contingent présent, aucune cédule en vigueur). */
const LISTES: ReadonlySet<SourcePopularite> = new Set(["CONTINGENT", "CEDULE"]);

/**
 * Texte d'un facteur de popularité (ADR 0104) : la clé `popularite.facteur.<source>.<retenu|relache|aucun>` et ses valeurs. Le site
 * n'est pas nommé : il est celui que l'écran affiche.
 */
export function texteFacteur(facteur: FacteurPopularite, types: readonly TypePrevision[], langue: string): TexteFacteur {
  const aucun = facteur.retenu && facteur.valeurs.length === 0 && LISTES.has(facteur.source);
  const suffixe = aucun ? "aucun" : facteur.retenu ? "retenu" : "relache";
  return { cle: `popularite.facteur.${facteur.source}.${suffixe}`, valeurs: VALEURS[facteur.source](facteur, types, langue) };
}
