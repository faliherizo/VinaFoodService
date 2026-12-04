import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { NatureFacteur, TypePrevision, TypesPrevision } from "../modele/Prevision";

const MS_PAR_JOUR = 86_400_000;

/** Stratégies offertes par le logiciel (ADR 0104) : des codes de stratégie, jamais des données du tenant. */
export const STRATEGIES: readonly string[] = ["correction-ecarts", "contingents"];

export const NATURES: readonly NatureFacteur[] = ["TRAVAUX", "EVENEMENT"];

/** Jours affichés par défaut : une semaine à partir d'aujourd'hui. */
export const JOURS_PAR_DEFAUT = 7;

/** Date ISO (`AAAA-MM-JJ`) décalée de `jours`, calculée en UTC (aucun effet d'heure avancée). */
export function decalerJour(date: string, jours: number): string {
  return new Date(Date.parse(`${date}T00:00:00Z`) + jours * MS_PAR_JOUR).toISOString().slice(0, 10);
}

/** Jour civil local d'un instant, au format ISO. */
export function jourCivil(instant: Date): string {
  const mois = String(instant.getMonth() + 1).padStart(2, "0");
  const jour = String(instant.getDate()).padStart(2, "0");
  return `${String(instant.getFullYear())}-${mois}-${jour}`;
}

/** Libellé traduit d'un type, à défaut son identifiant (valeur absente des catalogues désignés). */
export function libelleType(types: readonly TypePrevision[], id: string | null, langue: string): string {
  if (id === null) return "";
  const type = types.find((candidat) => candidat.id === id);
  return type === undefined ? id : libelleTraduit(type.libelles, langue, type.code);
}

/** Types en vigueur que l'on peut choisir pour une nature de facteur. */
export function typesDeLaNature(types: TypesPrevision, nature: string): readonly TypePrevision[] {
  const candidats = nature === "TRAVAUX" ? types.travaux : nature === "EVENEMENT" ? types.evenements : [];
  return candidats.filter((type) => type.estEnVigueur);
}

/** Tous les types connus, pour libeller un facteur quelle que soit sa source. */
export function tousLesTypes(types: TypesPrevision): readonly TypePrevision[] {
  return [...types.repas, ...types.travaux, ...types.evenements];
}

/** Écart signé lisible : « +4 », « −10 », « 0 ». */
export function ecartSigne(ecart: number, formater: (valeur: number) => string): string {
  if (ecart > 0) return `+${formater(ecart)}`;
  if (ecart < 0) return `−${formater(-ecart)}`;
  return formater(0);
}

/** Pourcentage entier signé lisible, avec le même signe moins que les écarts : « +10 % », « −40 % ». */
export function pourcentageSigne(pourcentage: number, langue: string): string {
  const format = new Intl.NumberFormat(langue, { style: "percent", maximumFractionDigits: 0 });
  return ecartSigne(pourcentage, (valeur) => format.format(valeur / 100));
}
