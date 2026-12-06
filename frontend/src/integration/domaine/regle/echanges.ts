import type { Capacite, ConnecteurFournisseur, EtatEnvoi, ReglageConnecteur } from "../modele/Echanges";

/** État lisible d'un connecteur : coupé, disjoncteur ouvert, en erreur (dernier échange en échec) ou actif. */
export type EtatConnecteur = "INACTIF" | "SUSPENDU" | "EN_ERREUR" | "ACTIF";

export function etatConnecteur(connecteur: ConnecteurFournisseur, maintenant: Date): EtatConnecteur {
  const { reglage, sante } = connecteur;
  if (!reglage.actif) return "INACTIF";
  if (sante.ouvertJusqua !== null && new Date(sante.ouvertJusqua) > maintenant) return "SUSPENDU";
  return sante.echecsConsecutifs > 0 ? "EN_ERREUR" : "ACTIF";
}

/** Hôtes saisis un par ligne (ou séparés par des virgules ou des espaces), en minuscules, sans doublon ni ligne vide. */
export function hotesSaisis(texte: string): readonly string[] {
  return [...new Set(texte.split(/[\s,]+/).map((hote) => hote.trim().toLowerCase()).filter((hote) => hote !== ""))];
}

/** Seul un envoi abandonné se relance ; un envoi en attente repart de lui-même, un envoi envoyé est terminé. */
export function estRelancable(etat: EtatEnvoi): boolean {
  return etat === "ABANDONNE";
}

/** Réglage proposé pour un premier connecteur : la stratégie de démonstration, à la demande, prix seulement. */
export const REGLAGE_INITIAL: ReglageConnecteur = { protocole: "demonstration", adresse: null, secret: null, capacites: ["PRIX"],
  frequenceHeures: 0, actif: true };

/** Ajoute ou retire une capacité, dans l'ordre PRIX, BONS, AVIS. */
export function basculerCapacite(capacites: readonly Capacite[], capacite: Capacite): readonly Capacite[] {
  const ordre: readonly Capacite[] = ["PRIX", "BONS", "AVIS"];
  const suivantes = capacites.includes(capacite) ? capacites.filter((presente) => presente !== capacite) : [...capacites, capacite];
  return ordre.filter((rang) => suivantes.includes(rang));
}

/** Instant lisible (date et heure courtes) dans la langue de l'interface ; absent : tiret. */
export function instantDe(instant: string | null, langue: string): string {
  if (instant === null) return "—";
  const date = new Date(instant);
  return Number.isNaN(date.getTime()) ? instant : new Intl.DateTimeFormat(langue, { dateStyle: "short", timeStyle: "short" }).format(date);
}
