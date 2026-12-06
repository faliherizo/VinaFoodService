import { formaterDateCivile, formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import type { Cycle } from "../modele/Cycle";
import type {
  DecisionEnregistree, DemandeRecommandations, FacteurRecommandation, Proposition, Recommandations,
} from "../modele/Recommandation";

/**
 * Stratégie proposée à l'ouverture de l'écran : une stratégie est du code (registre côté serveur, ADR 0005), pas une donnée du
 * tenant ; la liste offerte vient ensuite de la réponse.
 */
export const STRATEGIE_PAR_DEFAUT = "ingredients-communs";

/** Horizon par défaut du serveur (jours), proposé dans le champ. */
export const HORIZON_PAR_DEFAUT = "14";

/** Longueur maximale du motif d'un refus (le serveur refuse au-delà). */
export const MOTIF_MAXIMUM = 500;

/** Texte d'un facteur : clé de traduction et valeur formatée selon la langue. */
export interface TexteFacteur {
  readonly cle: string;
  readonly valeurs: { readonly valeur: string };
}

/** Facteurs dont la valeur est une date civile. */
const FACTEURS_DATE: ReadonlySet<string> = new Set(["utiliserAuPlusTard"]);
/** Facteurs dont la valeur est un coût par portion publié avec un point (« 4.25 »). */
const FACTEURS_COUT: ReadonlySet<string> = new Set(["coutRemplace", "coutPropose"]);

function valeurLisible(facteur: FacteurRecommandation, langue: string): string {
  if (FACTEURS_DATE.has(facteur.code)) return formaterDateCivile(facteur.valeur, langue);
  const nombre = Number(facteur.valeur);
  if (facteur.valeur.trim() === "" || !Number.isFinite(nombre)) return facteur.valeur;
  if (FACTEURS_COUT.has(facteur.code)) return new Intl.NumberFormat(langue, { style: "currency", currency: "CAD" }).format(nombre);
  return formaterNombre(nombre, langue);
}

/** Texte d'un facteur de recommandation (ADR 0104) : `menu.recommandation.facteurs.<code>`, valeur selon la langue. */
export function texteFacteur(facteur: FacteurRecommandation, langue: string): TexteFacteur {
  return { cle: `menu.recommandation.facteurs.${facteur.code}`, valeurs: { valeur: valeurLisible(facteur, langue) } };
}

/** Une proposition datée (réemploi) s'accepte toujours ; une autre seulement si le cycle se modifie encore. */
export function estAcceptable(proposition: Proposition, recommandations: Pick<Recommandations, "modifiable">): boolean {
  return proposition.datee || recommandations.modifiable;
}

/** Nature du libellé d'une proposition : remplacement ou ajout, réemploi d'un surplus ou changement du cycle. */
export function natureProposition(proposition: Proposition): "remplacement" | "ajout" | "reemploi" | "reemploiAjout" {
  if (proposition.surplusId !== null) return proposition.remplace === null ? "reemploiAjout" : "reemploi";
  return proposition.remplace === null ? "ajout" : "remplacement";
}

/** Noms connus des mets : ceux servis dans le cycle, puis ceux des propositions lues (un mets retiré n'a plus de nom). */
export function nomsConnus(cycle: Pick<Cycle, "repas"> | undefined, recommandations: Recommandations | undefined): ReadonlyMap<string, string> {
  const duCycle = (cycle?.repas ?? []).flatMap((repas) => repas.choix)
    .flatMap((mets) => (mets.nom === null ? [] : [[mets.id, mets.nom] as const]));
  const proposes = (recommandations?.propositions ?? []).flatMap((proposition) => [proposition.propose, proposition.remplace])
    .flatMap((mets) => (mets === null ? [] : [[mets.recetteId, mets.nom] as const]));
  const surplus = (recommandations?.introuvables ?? []).map((introuvable) => [introuvable.recetteId, introuvable.nom] as const);
  return new Map([...duCycle, ...proposes, ...surplus]);
}

/** Nature du changement tracé : remplacement, ajout ou réemploi d'un surplus. */
export function natureDecision(decision: Pick<DecisionEnregistree, "remplaceId" | "surplusId">): "remplacement" | "ajout" | "reemploi" {
  if (decision.surplusId !== null) return "reemploi";
  return decision.remplaceId === null ? "ajout" : "remplacement";
}

/** Demande lue de l'adresse : cycle, stratégie (par défaut la première), date et horizon tels que saisis. */
export function demandeDepuis(parametres: { get(nom: string): string | null }): DemandeRecommandations {
  return { cycleId: parametres.get("cycle") ?? "", strategie: parametres.get("strategie") ?? STRATEGIE_PAR_DEFAUT,
    date: parametres.get("date") ?? "", horizonJours: parametres.get("horizon") ?? "" };
}

/** Paramètres d'adresse d'une demande ; les valeurs vides sont omises. */
export function parametresDe(demande: DemandeRecommandations): Readonly<Record<string, string>> {
  const tous: Readonly<Record<string, string>> = { cycle: demande.cycleId, strategie: demande.strategie, date: demande.date,
    horizon: demande.horizonJours };
  return Object.fromEntries(Object.entries(tous).filter(([, valeur]) => valeur !== ""));
}
