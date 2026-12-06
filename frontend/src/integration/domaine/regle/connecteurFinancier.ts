import {
  CAPACITES_COMPTABLES, TYPES_CHARGEMENT, type CapaciteComptable, type ConnecteurFinancier, type ReglageFinancier, type TypeChargement,
} from "../modele/ConnecteurFinancier";

/** État affiché du connecteur financier : inactif, suspendu (disjoncteur), en erreur (dernier échange échoué), en service, jamais servi. */
export type EtatConnecteurFinancier = "INACTIF" | "SUSPENDU" | "EN_ERREUR" | "EN_SERVICE" | "JAMAIS";

export function etatConnecteurFinancier(connecteur: ConnecteurFinancier, maintenant: Date): EtatConnecteurFinancier {
  const { reglage, sante } = connecteur;
  if (!reglage.actif) return "INACTIF";
  if (sante.ouvertJusqua !== null && new Date(sante.ouvertJusqua) > maintenant) return "SUSPENDU";
  if (sante.dernierEchec !== null && (sante.dernierSucces === null || sante.dernierEchec > sante.dernierSucces)) return "EN_ERREUR";
  return sante.dernierSucces === null ? "JAMAIS" : "EN_SERVICE";
}

/** Réglage proposé pour un premier réglage : la démonstration, sans réseau, tous échanges, budgets quotidiens, factures hebdomadaires. */
export const REGLAGE_INITIAL: ReglageFinancier = { protocole: "demonstration", adresse: null, jeton: null, secret: null,
  capacites: ["BUDGETS", "FACTURES", "PAIEMENTS", "ENGAGEMENTS", "DEMANDES"], frequenceBudgetsHeures: 24, frequenceFacturesHeures: 168,
  actif: true };

/** Texte saisi → valeur : vide devient `null` (le serveur juge le reste). */
export function texteOuNul(saisie: string): string | null {
  const nettoye = saisie.trim();
  return nettoye === "" ? null : nettoye;
}

/** Ajoute ou retire un échange, dans l'ordre canonique des échanges comptables. */
export function basculerCapaciteComptable(capacites: readonly CapaciteComptable[], capacite: CapaciteComptable): readonly CapaciteComptable[] {
  const suivantes = capacites.includes(capacite) ? capacites.filter((presente) => presente !== capacite) : [...capacites, capacite];
  return CAPACITES_COMPTABLES.filter((rang) => suivantes.includes(rang));
}

/** Chargements proposés à la demande : ceux des échanges entrants que le connecteur assure. */
export function chargementsOfferts(reglage: ReglageFinancier): readonly TypeChargement[] {
  return TYPES_CHARGEMENT.filter((type) => reglage.capacites.includes(type));
}
