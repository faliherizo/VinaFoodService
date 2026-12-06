import type { Axe, LigneRapport, ParametresRapport, Periode, Periodicite, RapportCouts, TypeRapport } from "../modele/Rapport";

export const RAPPORTS: readonly TypeRapport[] = ["SERVI", "PERTES"];
export const PERIODICITES: readonly Periodicite[] = ["QUOTIDIENNE", "HEBDOMADAIRE", "MENSUELLE", "TRIMESTRIELLE", "ANNUELLE"];
export const AXES: readonly Axe[] = ["RECETTE", "MENU", "SITE", "PRESTATAIRE", "ORGANISATION"];
const MOIS_PAR_TRIMESTRE = 3;
const POURCENT = 100;

function parmi<T extends string>(valeurs: readonly T[], demandee: string | null, defaut: T): T {
  return valeurs.find((valeur) => valeur === demandee) ?? defaut;
}

/** Jour civil local au format ISO (AAAA-MM-JJ), sans passer par UTC. */
export function jourIso(date: Date): string {
  const mois = String(date.getMonth() + 1).padStart(2, "0");
  const jour = String(date.getDate()).padStart(2, "0");
  return `${String(date.getFullYear())}-${mois}-${jour}`;
}

/** Paramètres proposés à l'ouverture : comparaison mensuelle des deux mois révolus les plus récents, par site. */
export function parametresParDefaut(aujourdhui: Date): ParametresRapport {
  const premier = (decalage: number) => jourIso(new Date(aujourdhui.getFullYear(), aujourdhui.getMonth() - decalage, 1));
  return { rapport: "SERVI", periodicite: "MENSUELLE", periodeA: premier(2), periodeB: premier(1), axe: "SITE", siteId: "" };
}

/** Paramètres lus dans l'adresse ; aucun rapport n'est demandé sans période A. Une valeur inconnue reprend celle par défaut. */
export function parametresDemandes(lire: (nom: string) => string | null): ParametresRapport | null {
  const periodeA = lire("periodeA") ?? "";
  if (periodeA === "") return null;
  return {
    rapport: parmi(RAPPORTS, lire("rapport"), "SERVI"),
    periodicite: parmi(PERIODICITES, lire("periodicite"), "MENSUELLE"),
    periodeA,
    periodeB: lire("periodeB") ?? "",
    axe: parmi(AXES, lire("axe"), "SITE"),
    siteId: lire("siteId") ?? "",
  };
}

/** Paramètres écrits dans l'adresse ou la requête : les champs vides sont omis. */
export function versRecherche(parametres: ParametresRapport): Record<string, string> {
  return Object.fromEntries(Object.entries(parametres).filter(([, valeur]) => valeur !== ""));
}

/** Le rapport a-t-il au moins une ligne (sinon : « Aucune donnée pour … ») ? */
export function aDesDonnees(rapport: RapportCouts): boolean {
  return rapport.lignes.elements.length > 0;
}

/** Sens d'un montant signé, écrit en toutes lettres dans le nom accessible. */
export function signe(valeur: number): "plus" | "moins" | "nul" {
  if (valeur > 0) return "plus";
  return valeur < 0 ? "moins" : "nul";
}

/** Valeur comparée entre les lignes : coût par portion des portions servies, valeur des pertes ; période B si comparée. */
export function valeurComparee(rapport: TypeRapport, ligne: LigneRapport): number | null {
  const comparee = ligne.montantB !== null;
  if (rapport === "PERTES") return comparee ? ligne.montantB : ligne.montantA;
  return comparee ? ligne.coutUnitaireB : ligne.coutUnitaireA;
}

/** Longueur relative d'une barre, en pour cent de la plus grande valeur (0 si rien à comparer). */
export function largeurBarre(valeur: number | null, maximum: number): number {
  if (valeur === null || maximum <= 0 || valeur <= 0) return 0;
  return Math.min(POURCENT, Math.round((valeur / maximum) * POURCENT));
}

/** Désignation d'une période selon sa périodicité, à mettre en mots par l'interface. */
export type DescripteurPeriode =
  | { readonly cle: "jour" | "semaine" | "mois"; readonly date: string }
  | { readonly cle: "trimestre"; readonly numero: number; readonly annee: string }
  | { readonly cle: "annee"; readonly annee: string };

export function descripteurPeriode(periodicite: Periodicite, periode: Periode): DescripteurPeriode {
  const annee = periode.debut.slice(0, 4);
  switch (periodicite) {
    case "QUOTIDIENNE":
      return { cle: "jour", date: periode.debut };
    case "HEBDOMADAIRE":
      return { cle: "semaine", date: periode.debut };
    case "MENSUELLE":
      return { cle: "mois", date: periode.debut };
    case "TRIMESTRIELLE":
      return { cle: "trimestre", numero: Math.floor((Number(periode.debut.slice(5, 7)) - 1) / MOIS_PAR_TRIMESTRE) + 1, annee };
    case "ANNUELLE":
      return { cle: "annee", annee };
  }
}
