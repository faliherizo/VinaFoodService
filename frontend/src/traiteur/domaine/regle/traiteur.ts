import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { Decision, EtatDemande, LignePropositionSaisie, Reference } from "../modele/Traiteur";

/** Onglets de l'examen, dans l'ordre de la maquette 20. */
export const ONGLETS = ["aExaminer", "acceptees", "refusees"] as const;
export type Onglet = (typeof ONGLETS)[number];

/** États regroupés sous chaque onglet : une demande servie reste « acceptée », une demande annulée rejoint les refus. */
export const ETATS_PAR_ONGLET: Readonly<Record<Onglet, readonly EtatDemande[]>> = {
  aExaminer: ["SOUMISE", "PRECISION_DEMANDEE"],
  acceptees: ["ACCEPTEE", "SERVIE"],
  refusees: ["REFUSEE", "ANNULEE"],
};

/** Lignes d'une proposition au plus (contrat du serveur). */
export const LIGNES_MAXIMALES = 30;

/** Onglet demandé dans l'adresse ; « À examiner » par défaut. */
export function ongletDemande(valeur: string | null): Onglet {
  return ONGLETS.find((onglet) => onglet === valeur) ?? "aExaminer";
}

/** Le résident modifie sa demande tant qu'elle n'est pas décidée (ou qu'une précision lui est demandée). */
export function peutModifier(etat: EtatDemande): boolean {
  return etat === "SOUMISE" || etat === "PRECISION_DEMANDEE";
}

/** Le résident annule sa demande tant qu'elle n'est ni refusée, ni servie, ni déjà annulée. */
export function peutAnnuler(etat: EtatDemande): boolean {
  return peutModifier(etat) || etat === "ACCEPTEE";
}

/** Le résident retire l'adresse où il est avisé tant que la demande n'est pas finale (ADR 0171). */
export function peutRetirerAvis(etat: EtatDemande, courrielAvis: string | null): boolean {
  return courrielAvis !== null && peutAnnuler(etat);
}

/** Décisions permises au chef dans cet état (machine à états du serveur). */
export function decisionsPermises(etat: EtatDemande): readonly Decision[] {
  if (etat === "SOUMISE") return ["ACCEPTER", "DEMANDER_PRECISION", "REFUSER"];
  return etat === "PRECISION_DEMANDEE" ? ["REFUSER"] : [];
}

/** Seule une demande acceptée se marque servie. */
export function peutServir(etat: EtatDemande): boolean {
  return etat === "ACCEPTEE";
}

/** Valeurs proposées à la saisie : seules celles en vigueur. */
export function enVigueur(references: readonly Reference[]): readonly Reference[] {
  return references.filter((reference) => reference.estEnVigueur);
}

/** Libellé traduit d'une valeur, à défaut son identifiant (valeur absente des catalogues désignés). */
export function libelleReference(references: readonly Reference[], id: string | null, langue: string): string {
  if (id === null) return "";
  const reference = references.find((candidate) => candidate.id === id);
  return reference === undefined ? id : libelleTraduit(reference.libelles, langue, reference.code);
}

/** Nombre de pages d'une liste de `total` éléments par pages de `taille` (au moins une). */
export function nombrePages(total: number, taille: number): number {
  return Math.max(1, Math.ceil(total / taille));
}

/** Ajoute un article à la proposition ; un article déjà proposé ou une proposition pleine la laisse inchangée. */
export function ajouterLigne(lignes: readonly LignePropositionSaisie[], ligne: LignePropositionSaisie): readonly LignePropositionSaisie[] {
  const dejaProposee = lignes.some((existante) => existante.nature === ligne.nature && existante.objetId === ligne.objetId);
  return dejaProposee || lignes.length >= LIGNES_MAXIMALES ? lignes : [...lignes, ligne];
}

/** Retire la ligne de ce rang. */
export function retirerLigne(lignes: readonly LignePropositionSaisie[], rang: number): readonly LignePropositionSaisie[] {
  return lignes.filter((_ligne, position) => position !== rang);
}

/** Remplace la quantité saisie de la ligne de ce rang. */
export function changerQuantite(lignes: readonly LignePropositionSaisie[], rang: number, quantite: string):
readonly LignePropositionSaisie[] {
  return lignes.map((ligne, position) => (position === rang ? { ...ligne, quantite } : ligne));
}

/** Date et heure de la demande en date et heure locales (« 10 décembre 2026 à 10:00 ») selon la langue, sans fuseau appliqué. */
export function momentLisible(date: string, heure: string, langue: string): string {
  const instant = new Date(`${date}T${heure.slice(0, 5)}:00Z`);
  return Number.isNaN(instant.getTime()) ? `${date} ${heure}`
    : new Intl.DateTimeFormat(langue, { dateStyle: "long", timeStyle: "short", timeZone: "UTC" }).format(instant);
}

/** Instant ISO lisible selon la langue (date longue et heure). */
export function instantLisible(iso: string, langue: string): string {
  const instant = new Date(iso);
  return Number.isNaN(instant.getTime()) ? iso
    : new Intl.DateTimeFormat(langue, { dateStyle: "long", timeStyle: "short" }).format(instant);
}

/** Montant en dollars canadiens selon la langue. */
export function montantLisible(montant: number, langue: string): string {
  return new Intl.NumberFormat(langue, { style: "currency", currency: "CAD" }).format(montant);
}
