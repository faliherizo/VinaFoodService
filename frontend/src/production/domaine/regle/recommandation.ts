import type { SaisieLigneProduction } from "../modele/Production";
import type { FacteurRecommandation, MetsRecommande, QuantiteRecommandee, RecommandationRepas } from "../modele/Recommandation";

/** Plafond de mets d'une demande de recommandation (au-delà, l'API refuse). */
export const METS_MAX_RECOMMANDATION = 30;

/** Mets dont la prévision a pu recommander une quantité. */
export type MetsQuantifie = MetsRecommande & { readonly quantite: QuantiteRecommandee };

function estQuantifie(mets: MetsRecommande): mets is MetsQuantifie {
  return mets.quantite !== null;
}

/** Mets planifiés à joindre à la demande, sans doublon, triés (clé de cache stable) et plafonnés. */
export function recettesDemandees(lignes: readonly Pick<SaisieLigneProduction, "recetteId">[]): readonly string[] {
  return [...new Set(lignes.map((ligne) => ligne.recetteId))].sort().slice(0, METS_MAX_RECOMMANDATION);
}

/** Recommandation d'un mets, s'il en a une. */
export function recommandationDe(recommandation: RecommandationRepas | null, recetteId: string): MetsQuantifie | null {
  return recommandation?.mets.filter(estQuantifie).find((mets) => mets.recetteId === recetteId) ?? null;
}

function versLigne(mets: MetsQuantifie, nom: string): SaisieLigneProduction {
  return { recetteId: mets.recetteId, nomMets: nom, planifiee: String(mets.quantite.portions), produite: "", servie: "", motifEcart: "" };
}

/**
 * Pré-remplit la production avec le recommandé : les mets du menu absents s'ajoutent, une planification vide prend les portions
 * recommandées ; une quantité déjà saisie n'est jamais écrasée (le chef ajuste, ADR 0104).
 */
export function preRemplir(lignes: readonly SaisieLigneProduction[], recommandation: RecommandationRepas): readonly SaisieLigneProduction[] {
  const completees = lignes.map((ligne) => {
    const mets = recommandationDe(recommandation, ligne.recetteId);
    return mets === null || ligne.planifiee.trim() !== "" ? ligne : { ...ligne, planifiee: String(mets.quantite.portions) };
  });
  const presents = new Set(lignes.map((ligne) => ligne.recetteId));
  const ajoutees = recommandation.mets.filter(estQuantifie)
    .filter((mets) => mets.auMenu && !presents.has(mets.recetteId))
    .flatMap((mets) => (mets.nom === null ? [] : [versLigne(mets, mets.nom)]));
  return [...completees, ...ajoutees];
}

/** Le pré-remplissage changerait-il quelque chose ? */
export function preRemplissageUtile(lignes: readonly SaisieLigneProduction[], recommandation: RecommandationRepas): boolean {
  const resultat = preRemplir(lignes, recommandation);
  return resultat.length !== lignes.length || resultat.some((ligne, rang) => ligne !== lignes[rang]);
}

/** Effet signé d'un facteur (« +5 », « −6 », « 0 »), le signe moins typographique. */
export function effetSigne(facteur: FacteurRecommandation, formater: (valeur: number) => string): string {
  if (facteur.effet > 0) return `+${formater(facteur.effet)}`;
  if (facteur.effet < 0) return `−${formater(-facteur.effet)}`;
  return formater(0);
}

/** Valeur lisible d'un facteur : pourcentage (popularité), portions par convive à deux décimales, sinon un nombre. */
export function valeurFacteur(facteur: FacteurRecommandation, langue: string): string {
  if (facteur.source === "POPULARITE") {
    return new Intl.NumberFormat(langue, { style: "percent", maximumFractionDigits: 2 }).format(facteur.valeur / 100);
  }
  const decimales = facteur.source === "CONSOMMATION" ? 2 : 0;
  return new Intl.NumberFormat(langue, { minimumFractionDigits: decimales, maximumFractionDigits: decimales }).format(facteur.valeur);
}
