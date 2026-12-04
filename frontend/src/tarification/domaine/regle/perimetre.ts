import type { Perimetre } from "../modele/Tarification";

/** Permissions détenues par l'utilisateur, lues de ses permissions effectives. */
export interface PermissionsTarification {
  readonly peutCharger: boolean;
  readonly peutEcrire: boolean;
}

/** Ce que l'écran propose, au croisement des permissions et du périmètre (VF-03b, CA-12) ; le serveur refuse de toute façon. */
export interface Capacites {
  readonly peutCharger: boolean;
  readonly peutEcrire: boolean;
  readonly voitContrats: boolean;
}

/**
 * Les écritures de la conseillère (seuil, examen, contrats) exigent tout le tenant ; le chargement est ouvert au fournisseur pour
 * lui seul, jamais aux sites ; les contrats sont fermés au fournisseur (son portail, VF-09).
 */
export function capacites(perimetre: Perimetre, permissions: PermissionsTarification): Capacites {
  return {
    peutCharger: permissions.peutCharger && perimetre !== "SITES",
    peutEcrire: permissions.peutEcrire && perimetre === "TENANT",
    voitContrats: perimetre !== "FOURNISSEUR",
  };
}
