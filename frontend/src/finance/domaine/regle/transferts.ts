import type { DetailTransfert, SaisieReception, SiteTransfert, Transfert, ValeurReference } from "../modele/Finance";

/** Libellé d'une valeur de référentiel dans la langue demandée, sinon en fr-CA, sinon son code. */
export function libelleReference(valeurs: readonly ValeurReference[], id: string | null, langue: string): string {
  const valeur = valeurs.find((candidate) => candidate.id === id);
  if (valeur === undefined) return "";
  return valeur.libelles[langue] ?? valeur.libelles["fr-CA"] ?? valeur.code;
}

/** Nom affichable d'un site du tenant ; un site inconnu (retiré du référentiel) garde son identifiant. */
export function nomSite(sites: readonly SiteTransfert[], id: string): string {
  const site = sites.find((candidat) => candidat.id === id);
  return site === undefined ? id : `${site.code} — ${site.nom}`;
}

/** L'autre site d'un transfert, vu du site de travail. */
export function autreSite(transfert: Transfert, siteId: string): string {
  return transfert.siteEmetteurId === siteId ? transfert.siteBeneficiaireId : transfert.siteEmetteurId;
}

/** Le site bénéficiaire reçoit un transfert en transit. */
export function estARecevoir(transfert: Transfert, siteId: string): boolean {
  return transfert.etat === "EN_TRANSIT" && transfert.siteBeneficiaireId === siteId;
}

/** Une décision ne porte que sur un transfert du site émetteur qui attend l'approbation. */
export function estADecider(transfert: Transfert, siteId: string): boolean {
  return transfert.etat === "A_APPROUVER" && transfert.siteEmetteurId === siteId;
}

/** Un transfert en transit s'annule depuis l'un ou l'autre de ses sites : l'émetteur l'annule, le bénéficiaire le refuse à l'arrivée. */
export function estAAnnuler(transfert: Transfert, siteId: string): boolean {
  return transfert.etat === "EN_TRANSIT" && (transfert.siteEmetteurId === siteId || transfert.siteBeneficiaireId === siteId);
}

/** Une quantité reçue lisible diffère de la quantité envoyée : le motif devient requis. */
export function aUnEcart(detail: DetailTransfert, saisie: SaisieReception): boolean {
  return detail.lignes.some((ligne, rang) => {
    const recue = Number((saisie.quantitesRecues[rang] ?? "").replace(",", "."));
    return Number.isFinite(recue) && recue !== ligne.quantite;
  });
}
