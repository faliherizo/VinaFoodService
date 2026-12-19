import { formaterDateCivile, formaterListe } from "../../../commun/domaine/regle/formatsLocaux";
import type {
  FacteurPopularite, PopulariteRepas, PopularitesCycle, ReferenceMenu, SourcePopularite,
} from "../modele/Composition";
import { libelleDe } from "./composition";

/** Texte d'un facteur : clé de traduction partagée avec l'écran des recommandations, et ses valeurs formatées selon la langue. */
export interface TexteFacteurPopularite {
  readonly cle: string;
  readonly valeurs: Readonly<Record<string, string>>;
}

/** Pourcentage à une décimale au plus, selon la langue (« 30,9 % », « 30.9% »). */
export function formaterPopularite(valeur: number, langue: string): string {
  return new Intl.NumberFormat(langue, { style: "percent", maximumFractionDigits: 1 }).format(valeur / 100);
}

/** Popularité prévue d'un repas du cycle, s'il en a une (un repas sans mets typé n'en a pas). */
export function populariteDuRepas(popularites: PopularitesCycle | undefined, jour: number, typeRepasId: string): PopulariteRepas | undefined {
  return popularites?.repas.find((repas) => repas.jour === jour && repas.typeRepasId === typeRepasId);
}

/** Popularité prévue d'un mets du repas, si elle est estimée. */
export function populariteDuMets(repas: PopulariteRepas | undefined, recetteId: string): number | null {
  return repas?.mets.find((mets) => mets.recetteId === recetteId)?.popularite ?? null;
}

function jourDeLAnnee(moisJour: string, langue: string): string {
  return new Intl.DateTimeFormat(langue, { month: "long", day: "numeric", timeZone: "UTC" }).format(new Date(`2000-${moisJour}T00:00:00Z`));
}

function periode(facteur: FacteurPopularite, formater: (valeur: string) => string): Readonly<Record<string, string>> {
  const formate = (valeur: string | undefined) => (valeur === undefined || valeur === "" ? "" : formater(valeur));
  return { debut: formate(facteur.valeurs[0]), fin: formate(facteur.valeurs[1]) };
}

type Valeurs = (facteur: FacteurPopularite, typesPlat: readonly ReferenceMenu[], langue: string) => Readonly<Record<string, string>>;

const enumeration: Valeurs = (facteur, _types, langue) => ({ valeur: formaterListe(facteur.valeurs, langue) });
const premiere: Valeurs = (facteur) => ({ valeur: facteur.valeurs[0] ?? "" });

/** Valeurs de chaque source : types de plat nommés, jours de l'année et dates selon la langue, listes énumérées. */
const VALEURS: Readonly<Record<SourcePopularite, Valeurs>> = {
  AUTRES_CHOIX: (facteur, typesPlat, langue) => ({ valeur: formaterListe(facteur.valeurs.map((id) => libelleDe(typesPlat, id, langue)),
    langue) }),
  SAISON: (facteur, _types, langue) => periode(facteur, (valeur) => jourDeLAnnee(valeur, langue)),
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
 * Texte d'un facteur de popularité (ADR 0104), mêmes clés `popularite.facteur.<source>.<retenu|relache|aucun>` que l'écran des
 * recommandations.
 */
export function texteFacteurPopularite(facteur: FacteurPopularite, typesPlat: readonly ReferenceMenu[],
  langue: string): TexteFacteurPopularite {
  const aucun = facteur.retenu && facteur.valeurs.length === 0 && LISTES.has(facteur.source);
  const suffixe = aucun ? "aucun" : facteur.retenu ? "retenu" : "relache";
  return { cle: `popularite.facteur.${facteur.source}.${suffixe}`, valeurs: VALEURS[facteur.source](facteur, typesPlat, langue) };
}
