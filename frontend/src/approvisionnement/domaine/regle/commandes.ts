import {
  ETATS_COMMANDE, STATUTS_COMMANDE, type CanalEnvoi, type Commande, type EtatCommande, type LigneCommande, type SaisieAvenant,
  type StatutCommande,
} from "../modele/Commande";

/** Plafond d'avenants d'une commande (ADR 0206). */
export const AVENANTS_MAX = 99;

/** État reçu du serveur ; un code inconnu devient « INCONNU » (jamais modifiable). */
export function etatCommande(code: string | null | undefined): EtatCommande {
  return ETATS_COMMANDE.find((etat) => etat === code) ?? "INCONNU";
}

/** Statut affiché reçu du serveur (VF-92) ; un code inconnu devient « INCONNU ». */
export function statutCommande(code: string | null | undefined): StatutCommande {
  return STATUTS_COMMANDE.find((statut) => statut === code) ?? "INCONNU";
}

/** Canal d'envoi reçu du serveur ; un code inconnu devient « INCONNU ». */
export function canalEnvoi(code: string | null | undefined): CanalEnvoi {
  return code === "COURRIEL" || code === "API" ? code : "INCONNU";
}

/** Le bon a été émis et vaut encore (envoyée ou confirmée) : il se télécharge, se confirme ou s'amende. */
export function estEmise(etat: EtatCommande): boolean {
  return etat === "ENVOYEE" || etat === "CONFIRMEE";
}

/** Une réception attestée a eu lieu : la commande ne s'annule ni ne s'amende plus (le reliquat se solde à la réception). */
function estRecue(statut: StatutCommande): boolean {
  return statut === "RECUE" || statut === "RECUE_PARTIELLEMENT";
}

/** « Confirmer la réception du bon » : commande envoyée, pas encore reçue (VF-92). */
export function seConfirme(commande: Commande): boolean {
  return commande.etat === "ENVOYEE" && !estRecue(commande.statut);
}

/** « Établir un avenant » : bon émis, pas encore reçu, sous le plafond d'avenants (VF-92). */
export function sAmende(commande: Commande): boolean {
  return estEmise(commande.etat) && !estRecue(commande.statut) && commande.avenant < AVENANTS_MAX;
}

/** « Annuler la commande » : ni annulée, ni reçue, état connu (VF-92). */
export function sAnnule(commande: Commande): boolean {
  return commande.etat !== "ANNULEE" && commande.etat !== "INCONNU" && !estRecue(commande.statut);
}

/** « Renvoyer » : l'envoi a échoué sur au moins un canal (VF-92). */
export function seRenvoie(commande: Commande): boolean {
  return estEmise(commande.etat) && commande.echecsEnvoi.length > 0;
}

/** Motif d'une annulation ou d'un avenant : 1 à 500 caractères significatifs ; `null` hors de ces règles. */
export function motifCycle(texte: string): string | null {
  const motif = texte.trim();
  return motif.length >= 1 && motif.length <= 500 ? motif : null;
}

/**
 * Lignes d'un avenant à partir des saisies (texte par denrée ; absente : inchangée) : seules les quantités changées sont gardées ;
 * `null` si une saisie n'est pas une quantité valide.
 */
export function lignesAvenant(lignes: readonly LigneCommande[], saisies: Readonly<Record<string, string>>): SaisieAvenant["lignes"] | null {
  const changees: { denreeId: string; quantite: number }[] = [];
  for (const ligne of lignes) {
    const texte = saisies[ligne.denreeId];
    if (texte === undefined) continue;
    const quantite = quantiteSaisie(texte);
    if (quantite === null) return null;
    if (quantite !== ligne.quantite) changees.push({ denreeId: ligne.denreeId, quantite });
  }
  return changees;
}

/** Instant ISO lisible selon la langue (date longue et heure). */
export function instantLisible(iso: string, langue: string): string {
  const instant = new Date(iso);
  return Number.isNaN(instant.getTime()) ? iso
    : new Intl.DateTimeFormat(langue, { dateStyle: "long", timeStyle: "short" }).format(instant);
}

/** Seul le brouillon se modifie et se soumet (ADR 0122). */
export function estModifiable(etat: EtatCommande): boolean {
  return etat === "BROUILLON";
}

/**
 * Quantité saisie en unités de commande : virgule ou point décimal, 0 à 99 999, au plus 3 décimales ; `null` si la saisie ne
 * respecte pas ces règles (le serveur les applique de toute façon).
 */
export function quantiteSaisie(texte: string): number | null {
  const normalise = texte.trim().replace(",", ".");
  if (!/^\d{1,5}(\.\d{1,3})?$/.test(normalise)) return null;
  return Number(normalise);
}

/** Montant d'une ligne pour une quantité donnée, au cent. */
export function montantLigne(ligne: LigneCommande, quantite: number): number {
  return Math.round(quantite * ligne.prix * 100) / 100;
}

/** La quantité commandée diffère-t-elle de la proposition calculée ? */
export function estAjustee(ligne: LigneCommande): boolean {
  return ligne.quantite !== ligne.proposee;
}
