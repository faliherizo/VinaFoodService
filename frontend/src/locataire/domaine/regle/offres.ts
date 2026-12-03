import type { Abonnement, Offre, PlaceModule } from "../modele/Locataire";

/** Nombre saisi : vide → `null` ; entier → sa valeur ; autre → -1, que le serveur refuse sur le champ (MT-10 b, règle 2). */
export function entierSaisi(texte: string): number | null {
  const valeur = texte.trim();
  if (valeur === "") return null;
  const nombre = Number(valeur);
  return Number.isInteger(nombre) ? nombre : -1;
}

/** Licences actives au-delà du quota de l'offre : facturées en sus (MT-10 c) ; 0 sans offre. */
export function licencesEnSus(abonnement: Abonnement): number {
  return abonnement.offre === null ? 0 : Math.max(0, abonnement.licencesActives - abonnement.offre.licencesIncluses);
}

/** Place d'un module dans une offre existante ; aucune offre : non compris. */
export function placeDansOffre(offre: Offre | null, module: string): PlaceModule {
  if (offre?.modulesInclus.includes(module) === true) return "inclus";
  if (offre?.modulesOptionnels.includes(module) === true) return "optionnel";
  return "aucune";
}

/** Modules d'une place donnée, d'après les choix saisis (module → place). */
export function modulesPlaces(choix: ReadonlyMap<string, string>, place: PlaceModule): readonly string[] {
  return [...choix].filter(([, valeur]) => valeur === place).map(([module]) => module);
}

/** Montant saisi : vide → `null` ; nombre → sa valeur ; autre → -1, que le serveur refuse sur le champ (MT-10 c). */
export function montantSaisi(texte: string): number | null {
  const valeur = texte.trim().replace(",", ".");
  if (valeur === "") return null;
  const nombre = Number(valeur);
  return Number.isFinite(nombre) ? nombre : -1;
}

/** Période proposée par défaut : le mois qui précède la date donnée, `AAAA-MM` (on préfacture un mois écoulé). */
export function moisPrecedent(date: Date): string {
  const mois = new Date(date.getFullYear(), date.getMonth() - 1, 1);
  return `${String(mois.getFullYear())}-${String(mois.getMonth() + 1).padStart(2, "0")}`;
}
