package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.StatutLigneReprise;

/** Lignes d'un lot (paramètres de requête) : statut (REJETEE pour les seules erreurs), page et taille. */
public record LignesLotRepriseDemande(StatutLigneReprise statut, Integer page, Integer taille) {
}
